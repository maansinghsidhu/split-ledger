package io.appfactory.splitledger.data.repository

import android.content.Context
import io.appfactory.splitledger.data.local.BudgetEntity
import io.appfactory.splitledger.data.local.CustomCurrencyRateEntity
import io.appfactory.splitledger.data.local.ExpenseEntity
import io.appfactory.splitledger.data.local.ExpenseShareEntity
import io.appfactory.splitledger.data.local.ExpenseWithRelations
import io.appfactory.splitledger.data.local.GroupEntity
import io.appfactory.splitledger.data.local.MemberEntity
import io.appfactory.splitledger.data.local.ReceiptLineItemEntity
import io.appfactory.splitledger.data.local.SettlementEntity
import io.appfactory.splitledger.data.local.SplitLedgerDao
import io.appfactory.splitledger.data.preferences.UserPreferencesRepository
import io.appfactory.splitledger.data.preferences.UserSettings
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.export.LedgerBackupPayload
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.domain.math.LargestRemainderAllocator
import io.appfactory.splitledger.domain.model.CategoryBudget
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.ReceiptBoundingBox
import io.appfactory.splitledger.domain.model.ReceiptLineItem
import io.appfactory.splitledger.domain.model.SettlementRecord
import io.appfactory.splitledger.domain.model.SplitMode
import io.appfactory.splitledger.platform.ReceiptBitmapUtils
import io.appfactory.splitledger.platform.SplitLedgerWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

data class LedgerSnapshot(
    val groups: List<LedgerGroup> = emptyList(),
    val members: List<LedgerMember> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val settlements: List<SettlementRecord> = emptyList(),
    val budgets: List<CategoryBudget> = emptyList(),
    val customRates: Map<String, Double> = emptyMap(),
    val settings: UserSettings = UserSettings(),
)

data class SettlementInput(
    val groupId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val currencyCode: String,
    val note: String = "Settled in SplitLedger",
)

data class CacheClearSummary(
    val deletedFiles: Int,
    val freedBytes: Long,
)

/**
 * Offline-first repository orchestrating local Room ledger state, category budgets,
 * custom currency overrides, JSON backup/restore, and Glance widget refreshes.
 */
class LedgerRepository(
    internal val context: Context,
    internal val dao: SplitLedgerDao,
    val preferences: UserPreferencesRepository,
) {
    val snapshotFlow: Flow<LedgerSnapshot> =
        combine(
            dao.observeGroups(),
            dao.observeMembers(),
            dao.observeExpensesWithRelations(),
            dao.observeSettlements(),
            dao.observeBudgets(),
        ) { groups, members, expenses, settlements, budgets ->
            PartialSnapshot(
                groups = groups.map { it.toDomain() },
                members = members.map { it.toDomain() },
                expenses = expenses.map { it.toDomain() },
                settlements = settlements.map { it.toDomain() },
                budgets = budgets.map { it.toDomain() },
            )
        }.combine(
            combine(
                dao.observeCustomRates().map { list -> list.associate { it.currencyCode to it.ratePerUsd } },
                preferences.settingsFlow,
            ) { rates, settings -> rates to settings },
        ) { partial, (rates, settings) ->
            LedgerSnapshot(
                groups = partial.groups,
                members = partial.members,
                expenses = partial.expenses,
                settlements = partial.settlements,
                budgets = partial.budgets,
                customRates = rates,
                settings = settings,
            )
        }

    private val seedMutex = Mutex()

    suspend fun ensureDefaultSpace() = seedMutex.withLock {
        if (dao.getGroupsSync().isNotEmpty()) return@withLock
        val now = System.currentTimeMillis()
        val settings = preferences.getSettingsSync()
        val groupId =
            dao.upsertGroup(
                GroupEntity(name = "Weekend Crew", baseCurrency = settings.defaultCurrency, createdAtMs = now),
            )
        val selfName = settings.localProfileName.ifBlank { "You" }
        dao.insertMembers(
            listOf(
                MemberEntity(groupId = groupId, name = selfName, colorHex = 0xFF0052FF, isSelf = true),
                MemberEntity(groupId = groupId, name = "Maya", colorHex = 0xFF0E7C5B),
                MemberEntity(groupId = groupId, name = "Sam", colorHex = 0xFFD97706),
            ),
        )
        SampleLedgerSeeder.seedDefaultBudgets(dao, settings.defaultCurrency)
        preferences.setActiveGroupId(groupId)
        SplitLedgerWidgetUpdater.refreshAll(context)
    }

    internal suspend fun seedSampleTripInternal() {
        val groupId = SampleLedgerSeeder.insertTokyoTrip(dao, preferences)
        preferences.setActiveGroupId(groupId)
        SplitLedgerWidgetUpdater.refreshAll(context)
    }

    suspend fun createGroup(
        name: String,
        baseCurrency: String,
        memberNames: List<String>,
    ): Long {
        val groupId =
            dao.upsertGroup(
                GroupEntity(
                    name = name.trim().ifBlank { "Shared Ledger" },
                    baseCurrency = baseCurrency.uppercase(),
                    createdAtMs = System.currentTimeMillis(),
                ),
            )
        val cleaned = memberNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val finalNames = if (cleaned.isEmpty()) listOf("You") else cleaned
        val entities =
            finalNames.mapIndexed { idx, memberName ->
                MemberEntity(
                    groupId = groupId,
                    name = memberName,
                    colorHex = MEMBER_PALETTE[idx % MEMBER_PALETTE.size],
                    isSelf = idx == 0,
                )
            }
        dao.insertMembers(entities)
        preferences.setActiveGroupId(groupId)
        SplitLedgerWidgetUpdater.refreshAll(context)
        return groupId
    }

    suspend fun addMember(
        groupId: Long,
        name: String,
    ): Long {
        val count = dao.getMembersSync().count { it.groupId == groupId }
        val id =
            dao.upsertMember(
                MemberEntity(
                    groupId = groupId,
                    name = name.trim(),
                    colorHex = MEMBER_PALETTE[count % MEMBER_PALETTE.size],
                    isSelf = false,
                ),
            )
        SplitLedgerWidgetUpdater.refreshAll(context)
        return id
    }

    suspend fun saveExpense(record: ExpenseRecord): Long {
        val savedId =
            dao.replaceExpenseWithDetails(
                expense = record.toEntity(),
                shares = record.shares.map { it.toEntity(expenseId = record.id) },
                lineItems = record.lineItems.map { it.toEntity(expenseId = record.id) },
            )
        SplitLedgerWidgetUpdater.refreshAll(context)
        return savedId
    }

    suspend fun deleteExpense(expenseId: Long): ExpenseRecord? {
        val existingExpenses = dao.observeExpensesWithRelations().first()
        val target = existingExpenses.firstOrNull { it.expense.id == expenseId }?.toDomain()
        dao.deleteExpenseById(expenseId)
        val orphanPath = target?.receiptImagePath
        if (!orphanPath.isNullOrBlank()) {
            val stillReferenced = existingExpenses.any {
                it.expense.id != expenseId && it.expense.receiptImagePath == orphanPath
            }
            if (!stillReferenced) {
                ReceiptBitmapUtils.deleteReceiptFileIfSafe(context, orphanPath)
            }
        }
        SplitLedgerWidgetUpdater.refreshAll(context)
        return target
    }

    suspend fun clearTransientCaches(): CacheClearSummary = withContext(Dispatchers.IO) {
        var count = 0
        var bytes = 0L
        listOf(File(context.cacheDir, "exports"), File(context.cacheDir, "shared")).forEach { dir ->
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        val size = file.length()
                        if (file.delete()) {
                            count++
                            bytes += size
                        }
                    }
                }
            }
        }
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("cam-")) {
                val size = file.length()
                if (file.delete()) {
                    count++
                    bytes += size
                }
            }
        }
        CacheClearSummary(deletedFiles = count, freedBytes = bytes)
    }

    suspend fun recordSettlement(input: SettlementInput) {
        dao.upsertSettlement(
            SettlementEntity(
                groupId = input.groupId,
                fromMemberId = input.fromMemberId,
                toMemberId = input.toMemberId,
                amountMinor = input.amountMinor,
                currencyCode = input.currencyCode,
                note = input.note,
                settledAtMs = System.currentTimeMillis(),
            ),
        )
        SplitLedgerWidgetUpdater.refreshAll(context)
    }

    suspend fun upsertBudget(
        category: ExpenseCategory,
        monthlyLimitMinor: Long,
        currencyCode: String,
    ) {
        dao.upsertBudget(
            BudgetEntity(
                categoryName = category.name,
                monthlyLimitMinor = monthlyLimitMinor.coerceAtLeast(0L),
                currencyCode = currencyCode.uppercase(),
            ),
        )
        SplitLedgerWidgetUpdater.refreshAll(context)
    }

    suspend fun updateCurrencyRate(
        currencyCode: String,
        ratePerUsd: Double?,
    ) {
        val code = currencyCode.uppercase()
        if (ratePerUsd == null) {
            dao.deleteCustomRate(code)
        } else if (ratePerUsd.isFinite() && ratePerUsd > 0.0) {
            dao.upsertCustomRate(CustomCurrencyRateEntity(code, ratePerUsd, System.currentTimeMillis()))
        }
        SplitLedgerWidgetUpdater.refreshAll(context)
    }

    suspend fun buildBackupJson(): String = LedgerExportEngine.encodeBackupJson(buildBackupPayload())

    suspend fun buildCompactBackupJson(): String = LedgerExportEngine.encodeCompactBackupJson(buildBackupPayload())

    private suspend fun buildBackupPayload(): LedgerBackupPayload {
        val snap = snapshotFlow.first()
        return LedgerBackupPayload(
            exportedAtMs = System.currentTimeMillis(),
            defaultCurrency = snap.settings.defaultCurrency,
            groups = snap.groups,
            members = snap.members,
            expenses = snap.expenses,
            settlements = snap.settlements,
            budgets = snap.budgets,
            customRates = snap.customRates,
        )
    }

    private data class PartialSnapshot(
        val groups: List<LedgerGroup>,
        val members: List<LedgerMember>,
        val expenses: List<ExpenseRecord>,
        val settlements: List<SettlementRecord>,
        val budgets: List<CategoryBudget>,
    )

    companion object {
        private val MEMBER_PALETTE =
            listOf(0xFF0052FFL, 0xFF0E7C5BL, 0xFFD97706L, 0xFF9333EAL, 0xFFE11D48L, 0xFF0284C7L)

        fun monthStartMillis(nowMs: Long = System.currentTimeMillis()): Long {
            val cal =
                Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            return cal.timeInMillis
        }
    }
}

suspend fun LedgerRepository.loadSampleTripDemo() {
    seedSampleTripInternal()
}

suspend fun LedgerRepository.restoreFromBackupJson(rawJson: String): Result<Int> =
    BackupRestoreRunner.restore(context, dao, preferences, rawJson)

private object BackupRestoreRunner {
    suspend fun restore(
        context: Context,
        dao: SplitLedgerDao,
        preferences: UserPreferencesRepository,
        rawJson: String,
    ): Result<Int> = runCatching {
        val payload = LedgerExportEngine.decodeBackupJson(rawJson).getOrThrow()
        val sanitizedExpenses =
            payload.expenses.map { exp ->
                val safePath = ReceiptBitmapUtils.sanitizeReceiptPath(context, exp.receiptImagePath)
                exp.copy(receiptImagePath = safePath)
            }
        dao.clearAllAndRestore(
            groups = payload.groups.map { it.toEntity() },
            members = payload.members.map { it.toEntity() },
            expenses = sanitizedExpenses.map { it.toEntity() },
            shares = sanitizedExpenses.flatMap { exp -> exp.shares.map { it.toEntity(exp.id) } },
            lineItems = sanitizedExpenses.flatMap { exp -> exp.lineItems.map { it.toEntity(exp.id) } },
            settlements = payload.settlements.map { it.toEntity() },
            budgets = payload.budgets.map { it.toEntity() },
            customRates =
            payload.customRates.map { (code, rate) ->
                CustomCurrencyRateEntity(code, rate, payload.exportedAtMs)
            },
        )
        preferences.setDefaultCurrency(payload.defaultCurrency)
        payload.groups.firstOrNull()?.let { preferences.setActiveGroupId(it.id) }
        SplitLedgerWidgetUpdater.refreshAll(context)
        sanitizedExpenses.size
    }
}

private object SampleLedgerSeeder {
    suspend fun insertTokyoTrip(
        dao: SplitLedgerDao,
        preferences: UserPreferencesRepository,
    ): Long {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val groupId =
            dao.upsertGroup(
                GroupEntity(name = "Tokyo Autumn Trip", baseCurrency = "USD", createdAtMs = now - 3 * dayMs),
            )
        val youId =
            dao.upsertMember(MemberEntity(groupId = groupId, name = "You", colorHex = 0xFF0052FF, isSelf = true))
        val mayaId = dao.upsertMember(MemberEntity(groupId = groupId, name = "Maya", colorHex = 0xFF0E7C5B))
        val samId = dao.upsertMember(MemberEntity(groupId = groupId, name = "Sam", colorHex = 0xFFD97706))
        val kenId = dao.upsertMember(MemberEntity(groupId = groupId, name = "Ken", colorHex = 0xFF9333EA))
        val allIds = listOf(youId, mayaId, samId, kenId)

        val ramenShares = LargestRemainderAllocator.allocateEqual(12564L, allIds)
        val ramenExpense =
            buildRamenSampleExpense(groupId, youId, mayaId, samId, kenId, ramenShares, now - dayMs)
        dao.replaceExpenseWithDetails(
            expense = ramenExpense.toEntity(),
            shares = ramenExpense.shares.map { it.toEntity(0L) },
            lineItems = ramenExpense.lineItems.map { it.toEntity(0L) },
        )

        val jrShares = LargestRemainderAllocator.allocateEqual(14800L, allIds)
        val jrExpense =
            ExpenseRecord(
                groupId = groupId,
                title = "JR East Airport Express",
                merchantRaw = "JR EAST TICKETING",
                merchantNormalized = "JR East",
                category = ExpenseCategory.TRANSIT,
                currencyCode = "JPY",
                subtotalMinor = 14800L,
                totalMinor = 14800L,
                paidByMemberId = mayaId,
                splitMode = SplitMode.EQUAL,
                shares = jrShares.map { (id, amt) -> ExpenseShare(memberId = id, amountMinor = amt) },
                isTaxDeductible = true,
                occurredAtMs = now - 2 * dayMs,
            )
        dao.replaceExpenseWithDetails(
            expense = jrExpense.toEntity(),
            shares = jrExpense.shares.map { it.toEntity(0L) },
            lineItems = emptyList(),
        )

        seedDefaultBudgets(dao, preferences.getSettingsSync().defaultCurrency)
        return groupId
    }

    @Suppress("LongParameterList")
    private fun buildRamenSampleExpense(
        groupId: Long,
        youId: Long,
        mayaId: Long,
        samId: Long,
        kenId: Long,
        sharesMap: Map<Long, Long>,
        occurredAtMs: Long,
    ): ExpenseRecord {
        val allSet = setOf(youId, mayaId, samId, kenId)
        val items =
            listOf(
                ReceiptLineItem(
                    name = "Tonkotsu Ramen",
                    quantity = 2,
                    unitPriceMinor = 1700L,
                    lineTotalMinor = 3400L,
                    claimedByMemberIds = setOf(youId, mayaId),
                ),
                ReceiptLineItem(
                    name = "Spicy Miso Ramen",
                    quantity = 1,
                    unitPriceMinor = 1750L,
                    lineTotalMinor = 1750L,
                    claimedByMemberIds = setOf(samId),
                ),
                ReceiptLineItem(
                    name = "Crispy Pork Gyoza",
                    quantity = 1,
                    unitPriceMinor = 1100L,
                    lineTotalMinor = 1100L,
                    claimedByMemberIds = allSet,
                ),
                ReceiptLineItem(
                    name = "Matcha Highball",
                    quantity = 1,
                    unitPriceMinor = 1400L,
                    lineTotalMinor = 1400L,
                    claimedByMemberIds = setOf(kenId),
                ),
                ReceiptLineItem(
                    name = "Karaage & Yuzu Soda",
                    quantity = 1,
                    unitPriceMinor = 1850L,
                    lineTotalMinor = 1850L,
                    claimedByMemberIds = setOf(youId, kenId),
                ),
            )
        return ExpenseRecord(
            groupId = groupId,
            title = "Yokocho Ramen House",
            merchantRaw = "YOKOCHO RAMEN HOUSE",
            merchantNormalized = "Yokocho Ramen House",
            category = ExpenseCategory.DINING,
            currencyCode = "USD",
            subtotalMinor = 9500L,
            taxMinor = 974L,
            serviceChargeMinor = 380L,
            tipMinor = 1710L,
            totalMinor = 12564L,
            paidByMemberId = youId,
            splitMode = SplitMode.ITEMIZED,
            shares = sharesMap.map { (id, amt) -> ExpenseShare(memberId = id, amountMinor = amt) },
            lineItems = items,
            occurredAtMs = occurredAtMs,
        )
    }

    suspend fun seedDefaultBudgets(
        dao: SplitLedgerDao,
        currency: String,
    ) {
        if (dao.getBudgetsSync().isNotEmpty()) return
        val factor = if (CurrencyCatalog.findByCode(currency).minorUnits == 0) 150L else 100L
        val defaults =
            listOf(
                BudgetEntity(ExpenseCategory.DINING.name, 450L * factor, currency),
                BudgetEntity(ExpenseCategory.GROCERIES.name, 600L * factor, currency),
                BudgetEntity(ExpenseCategory.TRANSIT.name, 220L * factor, currency),
                BudgetEntity(ExpenseCategory.TRAVEL_LODGING.name, 900L * factor, currency),
                BudgetEntity(ExpenseCategory.BUSINESS_TAX.name, 400L * factor, currency),
            )
        dao.insertBudgets(defaults)
    }
}

private fun GroupEntity.toDomain(): LedgerGroup = LedgerGroup(
    id = id,
    name = name,
    baseCurrency = baseCurrency,
    createdAtMs = createdAtMs,
    isArchived = isArchived,
)

private fun LedgerGroup.toEntity(): GroupEntity = GroupEntity(
    id = id,
    name = name,
    baseCurrency = baseCurrency,
    createdAtMs = createdAtMs,
    isArchived = isArchived,
)

private fun MemberEntity.toDomain(): LedgerMember = LedgerMember(
    id = id,
    groupId = groupId,
    name = name,
    colorHex = colorHex,
    isSelf = isSelf,
)

private fun LedgerMember.toEntity(): MemberEntity = MemberEntity(
    id = id,
    groupId = groupId,
    name = name,
    colorHex = colorHex,
    isSelf = isSelf,
)

private fun ExpenseShareEntity.toDomain() = ExpenseShare(
    memberId = memberId,
    amountMinor = amountMinor,
    percentageBps = percentageBps,
    shareWeightTimes100 = shareWeightTimes100,
)

private fun ExpenseShare.toEntity(expenseId: Long) = ExpenseShareEntity(
    expenseId = expenseId,
    memberId = memberId,
    amountMinor = amountMinor,
    percentageBps = percentageBps,
    shareWeightTimes100 = shareWeightTimes100,
)

private fun ReceiptLineItemEntity.toDomain(): ReceiptLineItem {
    val claimed = claimedByMemberIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
    val hasBox = leftNorm != null && topNorm != null
    val hasRightBottom = rightNorm != null && bottomNorm != null
    val box =
        if (hasBox && hasRightBottom) {
            ReceiptBoundingBox(leftNorm!!, topNorm!!, rightNorm!!, bottomNorm!!)
        } else {
            null
        }
    val hint = categoryHintName?.let { name -> ExpenseCategory.entries.firstOrNull { it.name == name } }
    return ReceiptLineItem(
        id = id,
        expenseId = expenseId,
        name = name,
        quantity = quantity,
        unitPriceMinor = unitPriceMinor,
        lineTotalMinor = lineTotalMinor,
        claimedByMemberIds = claimed,
        box = box,
        categoryHint = hint,
    )
}

private fun ReceiptLineItem.toEntity(expenseId: Long) = ReceiptLineItemEntity(
    expenseId = expenseId,
    name = name,
    quantity = quantity,
    unitPriceMinor = unitPriceMinor,
    lineTotalMinor = lineTotalMinor,
    claimedByMemberIdsCsv = claimedByMemberIds.sorted().joinToString(","),
    leftNorm = box?.leftNorm,
    topNorm = box?.topNorm,
    rightNorm = box?.rightNorm,
    bottomNorm = box?.bottomNorm,
    categoryHintName = categoryHint?.name,
)

private fun ExpenseWithRelations.toDomain(): ExpenseRecord {
    val category = ExpenseCategory.entries.firstOrNull { it.name == expense.categoryName } ?: ExpenseCategory.OTHER
    val splitMode = SplitMode.entries.firstOrNull { it.name == expense.splitModeName } ?: SplitMode.EQUAL
    return ExpenseRecord(
        id = expense.id,
        groupId = expense.groupId,
        title = expense.title,
        merchantRaw = expense.merchantRaw,
        merchantNormalized = expense.merchantNormalized,
        category = category,
        currencyCode = expense.currencyCode,
        subtotalMinor = expense.subtotalMinor,
        taxMinor = expense.taxMinor,
        serviceChargeMinor = expense.serviceChargeMinor,
        tipMinor = expense.tipMinor,
        totalMinor = expense.totalMinor,
        paidByMemberId = expense.paidByMemberId,
        splitMode = splitMode,
        shares = shares.map { it.toDomain() },
        lineItems = lineItems.map { it.toDomain() },
        receiptImagePath = expense.receiptImagePath,
        ocrEngineName = expense.ocrEngineName,
        isTaxDeductible = expense.isTaxDeductible,
        notes = expense.notes,
        occurredAtMs = expense.occurredAtMs,
        createdAtMs = expense.createdAtMs,
    )
}

private fun ExpenseRecord.toEntity() = ExpenseEntity(
    id = id,
    groupId = groupId,
    title = title,
    merchantRaw = merchantRaw,
    merchantNormalized = merchantNormalized,
    categoryName = category.name,
    currencyCode = currencyCode,
    subtotalMinor = subtotalMinor,
    taxMinor = taxMinor,
    serviceChargeMinor = serviceChargeMinor,
    tipMinor = tipMinor,
    totalMinor = totalMinor,
    paidByMemberId = paidByMemberId,
    splitModeName = splitMode.name,
    receiptImagePath = receiptImagePath,
    ocrEngineName = ocrEngineName,
    isTaxDeductible = isTaxDeductible,
    notes = notes,
    occurredAtMs = occurredAtMs,
    createdAtMs = createdAtMs,
)

private fun SettlementEntity.toDomain() = SettlementRecord(
    id = id,
    groupId = groupId,
    fromMemberId = fromMemberId,
    toMemberId = toMemberId,
    amountMinor = amountMinor,
    currencyCode = currencyCode,
    note = note,
    settledAtMs = settledAtMs,
)

private fun SettlementRecord.toEntity() = SettlementEntity(
    id = id,
    groupId = groupId,
    fromMemberId = fromMemberId,
    toMemberId = toMemberId,
    amountMinor = amountMinor,
    currencyCode = currencyCode,
    note = note,
    settledAtMs = settledAtMs,
)

private fun BudgetEntity.toDomain(): CategoryBudget {
    val category = ExpenseCategory.entries.firstOrNull { it.name == categoryName } ?: ExpenseCategory.OTHER
    return CategoryBudget(category = category, monthlyLimitMinor = monthlyLimitMinor, currencyCode = currencyCode)
}

private fun CategoryBudget.toEntity(): BudgetEntity = BudgetEntity(
    categoryName = category.name,
    monthlyLimitMinor = monthlyLimitMinor,
    currencyCode = currencyCode,
)
