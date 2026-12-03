package io.appfactory.splitledger.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.splitledger.MainActivity
import io.appfactory.splitledger.R
import io.appfactory.splitledger.data.local.ExpenseWithRelations
import io.appfactory.splitledger.data.local.GroupEntity
import io.appfactory.splitledger.data.local.MemberEntity
import io.appfactory.splitledger.data.local.SettlementEntity
import io.appfactory.splitledger.data.local.SplitLedgerDatabase
import io.appfactory.splitledger.data.preferences.UserPreferencesRepository
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.DebtSimplifier
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.SettlementRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import androidx.glance.color.ColorProvider as DayNightColorProvider

data class SplitWidgetState(
    val groupName: String,
    val netLabel: String,
    val netFormatted: String,
    val isPositive: Boolean,
    val monthTransfersLabel: String,
    val scanReceiptLabel: String,
    val addExpenseLabel: String,
)

/**
 * Resizable Jetpack Glance Home Screen Widget displaying the active group/trip net balance,
 * monthly spend pace, pending settlements, and 1-tap Scan Receipt & + Expense launchers.
 */
class SplitLedgerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val state = withContext(Dispatchers.IO) { loadWidgetState(context) }
        val scanIntent = buildLaunchIntent(context, MainActivity.MODE_SCAN_RECEIPT)
        val addIntent = buildLaunchIntent(context, MainActivity.MODE_ADD_EXPENSE)

        provideContent {
            GlanceTheme {
                WidgetCard(state = state, scanIntent = scanIntent, addIntent = addIntent)
            }
        }
    }

    private fun buildLaunchIntent(
        context: Context,
        mode: String,
    ): Intent = Intent(context, MainActivity::class.java).apply {
        action = "io.appfactory.splitledger.ACTION_${mode.uppercase()}"
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MainActivity.EXTRA_LAUNCH_MODE, mode)
    }

    private suspend fun loadWidgetState(context: Context): SplitWidgetState {
        val dao = SplitLedgerDatabase.getInstance(context).dao()
        val settings = UserPreferencesRepository(context).getSettingsSync()
        val groups = dao.getGroupsSync()
        val activeGroup = groups.firstOrNull { it.id == settings.activeGroupId } ?: groups.firstOrNull()
        val expensesWithRel = dao.observeExpensesWithRelations().first()
        val customRates = dao.observeCustomRates().first().associate { it.currencyCode to it.ratePerUsd }
        val baseCurrency = activeGroup?.baseCurrency ?: settings.defaultCurrency
        val monthSpend = computeMonthSpend(expensesWithRel, baseCurrency, customRates)

        return if (activeGroup == null) {
            val monthSpendFormatted = MoneyFormatter.formatMinor(monthSpend, baseCurrency)
            SplitWidgetState(
                groupName = context.getString(R.string.app_name),
                netLabel = context.getString(R.string.widget_ready_offline),
                netFormatted = MoneyFormatter.formatMinor(0L, baseCurrency),
                isPositive = true,
                monthTransfersLabel = context.getString(R.string.widget_month_transfers, monthSpendFormatted, 0),
                scanReceiptLabel = context.getString(R.string.widget_scan_receipt),
                addExpenseLabel = context.getString(R.string.widget_add_expense),
            )
        } else {
            summarizeGroupWidgetState(
                context = context,
                activeGroup = activeGroup,
                members = dao.getMembersSync(),
                expensesWithRel = expensesWithRel,
                settlements = dao.getSettlementsSync(),
                customRates = customRates,
                monthSpend = monthSpend,
            )
        }
    }

    private fun computeMonthSpend(
        expensesWithRel: List<ExpenseWithRelations>,
        baseCurrency: String,
        customRates: Map<String, Double>,
    ): Long {
        val monthStart = LedgerRepository.monthStartMillis()
        return expensesWithRel
            .filter { it.expense.occurredAtMs >= monthStart }
            .sumOf { rel ->
                CurrencyCatalog.convertMinor(
                    rel.expense.totalMinor,
                    rel.expense.currencyCode,
                    baseCurrency,
                    customRates,
                )
            }
    }

    @Suppress("LongParameterList")
    private fun summarizeGroupWidgetState(
        context: Context,
        activeGroup: GroupEntity,
        members: List<MemberEntity>,
        expensesWithRel: List<ExpenseWithRelations>,
        settlements: List<SettlementEntity>,
        customRates: Map<String, Double>,
        monthSpend: Long,
    ): SplitWidgetState {
        val groupMembers =
            members.filter { it.groupId == activeGroup.id }.map {
                LedgerMember(it.id, it.groupId, it.name, it.colorHex, it.isSelf)
            }
        val groupExpenses =
            expensesWithRel.filter { it.expense.groupId == activeGroup.id }.map { rel ->
                ExpenseRecord(
                    id = rel.expense.id,
                    groupId = rel.expense.groupId,
                    title = rel.expense.title,
                    currencyCode = rel.expense.currencyCode,
                    subtotalMinor = rel.expense.subtotalMinor,
                    totalMinor = rel.expense.totalMinor,
                    paidByMemberId = rel.expense.paidByMemberId,
                    shares = rel.shares.map { s -> ExpenseShare(s.memberId, s.amountMinor) },
                    occurredAtMs = rel.expense.occurredAtMs,
                )
            }
        val groupSettlements =
            settlements.filter { it.groupId == activeGroup.id }.map { s ->
                SettlementRecord(
                    s.id,
                    s.groupId,
                    s.fromMemberId,
                    s.toMemberId,
                    s.amountMinor,
                    s.currencyCode,
                    s.note,
                    s.settledAtMs,
                )
            }
        val summary =
            DebtSimplifier.summarizeGroup(
                groupMembers,
                groupExpenses,
                groupSettlements,
                activeGroup.baseCurrency,
                customRates,
            )
        val selfId = groupMembers.firstOrNull { it.isSelf }?.id ?: groupMembers.firstOrNull()?.id
        val selfNet = summary.balances.firstOrNull { it.memberId == selfId }?.netMinor ?: 0L
        val netLabel =
            when {
                selfNet > 0L -> context.getString(R.string.widget_owed_to_you)
                selfNet < 0L -> context.getString(R.string.widget_you_owe)
                else -> context.getString(R.string.widget_all_settled)
            }
        val monthSpendFormatted = MoneyFormatter.formatMinor(monthSpend, activeGroup.baseCurrency)
        val pendingCount = summary.simplifiedTransfers.size
        return SplitWidgetState(
            groupName = activeGroup.name,
            netLabel = netLabel,
            netFormatted = MoneyFormatter.formatMinor(selfNet, activeGroup.baseCurrency, showPlusSign = true),
            isPositive = selfNet >= 0L,
            monthTransfersLabel = context.getString(R.string.widget_month_transfers, monthSpendFormatted, pendingCount),
            scanReceiptLabel = context.getString(R.string.widget_scan_receipt),
            addExpenseLabel = context.getString(R.string.widget_add_expense),
        )
    }
}

@Composable
private fun WidgetCard(
    state: SplitWidgetState,
    scanIntent: Intent,
    addIntent: Intent,
) {
    val bg = DayNightColorProvider(day = Color(0xFFFAF9F5), night = Color(0xFF121417))
    val tray = DayNightColorProvider(day = Color(0xFFF2F0E8), night = Color(0xFF21252D))
    val ink = DayNightColorProvider(day = Color(0xFF121417), night = Color(0xFFF5F4EE))
    val muted = DayNightColorProvider(day = Color(0xFF4E5560), night = Color(0xFFAEB6C2))
    val balanceColor =
        if (state.isPositive) {
            DayNightColorProvider(day = Color(0xFF0E7C5B), night = Color(0xFF34D399))
        } else {
            DayNightColorProvider(day = Color(0xFFC83226), night = Color(0xFFF87171))
        }

    Column(
        modifier = GlanceModifier.fillMaxSize().background(bg).cornerRadius(12.dp).padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                state.groupName,
                style = TextStyle(color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                state.netLabel,
                style = TextStyle(color = muted, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            state.netFormatted,
            style = TextStyle(color = balanceColor, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Box(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(tray)
                .cornerRadius(8.dp)
                .padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            Text(
                text = state.monthTransfersLabel,
                style = TextStyle(color = muted, fontSize = 11.sp),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        WidgetActionsRow(
            tray = tray,
            ink = ink,
            scanReceiptLabel = state.scanReceiptLabel,
            addExpenseLabel = state.addExpenseLabel,
            scanIntent = scanIntent,
            addIntent = addIntent,
        )
    }
}

@Composable
private fun WidgetActionsRow(
    tray: ColorProvider,
    ink: ColorProvider,
    scanReceiptLabel: String,
    addExpenseLabel: String,
    scanIntent: Intent,
    addIntent: Intent,
) {
    val cobalt = DayNightColorProvider(day = Color(0xFF0052FF), night = Color(0xFF6B9EFF))
    val onCobalt = DayNightColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF001C55))
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(
            modifier =
            GlanceModifier
                .defaultWeight()
                .height(48.dp)
                .background(cobalt)
                .cornerRadius(8.dp)
                .padding(horizontal = 8.dp)
                .clickable(actionStartActivity(scanIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                scanReceiptLabel,
                style = TextStyle(color = onCobalt, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Box(
            modifier =
            GlanceModifier
                .height(48.dp)
                .background(tray)
                .cornerRadius(8.dp)
                .padding(horizontal = 10.dp)
                .clickable(actionStartActivity(addIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                addExpenseLabel,
                style = TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

class SplitLedgerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SplitLedgerWidget()
}

object SplitLedgerWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        runCatching {
            SplitLedgerWidget().updateAll(context.applicationContext)
        }
    }
}
