package io.appfactory.splitledger.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
// Unified Room DAO spanning 8 ledger tables for atomic transactions and widget queries
@Suppress("TooManyFunctions")
interface SplitLedgerDao {
    @Query("SELECT * FROM groups ORDER BY isArchived ASC, createdAtMs DESC")
    fun observeGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM members ORDER BY isSelf DESC, id ASC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY occurredAtMs DESC, id DESC")
    fun observeExpensesWithRelations(): Flow<List<ExpenseWithRelations>>

    @Query("SELECT * FROM settlements ORDER BY settledAtMs DESC, id DESC")
    fun observeSettlements(): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM budgets ORDER BY categoryName ASC")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM custom_currency_rates ORDER BY currencyCode ASC")
    fun observeCustomRates(): Flow<List<CustomCurrencyRateEntity>>

    @Query("SELECT * FROM groups ORDER BY isArchived ASC, createdAtMs DESC")
    suspend fun getGroupsSync(): List<GroupEntity>

    @Query("SELECT * FROM members ORDER BY isSelf DESC, id ASC")
    suspend fun getMembersSync(): List<MemberEntity>

    @Query("SELECT * FROM expenses ORDER BY occurredAtMs DESC, id DESC")
    suspend fun getExpensesSync(): List<ExpenseEntity>

    @Query("SELECT * FROM settlements ORDER BY settledAtMs DESC, id DESC")
    suspend fun getSettlementsSync(): List<SettlementEntity>

    @Query("SELECT * FROM budgets ORDER BY categoryName ASC")
    suspend fun getBudgetsSync(): List<BudgetEntity>

    @Upsert
    suspend fun upsertGroup(group: GroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<GroupEntity>)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Upsert
    suspend fun upsertMember(member: MemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<MemberEntity>)

    @Query("SELECT COUNT(*) FROM expenses WHERE paidByMemberId = :memberId")
    suspend fun countExpensesPaidByMember(memberId: Long): Int

    @Query("SELECT COUNT(*) FROM expense_shares WHERE memberId = :memberId")
    suspend fun countSharesForMember(memberId: Long): Int

    @Query("SELECT COUNT(*) FROM settlements WHERE fromMemberId = :memberId OR toMemberId = :memberId")
    suspend fun countSettlementsForMember(memberId: Long): Int

    @Query("SELECT * FROM receipt_line_items")
    suspend fun getAllLineItemsSync(): List<ReceiptLineItemEntity>

    @Query("DELETE FROM members WHERE id = :memberId")
    suspend fun deleteMemberRaw(memberId: Long)

    @Transaction
    suspend fun deleteMemberSafely(memberId: Long): Boolean {
        val hasFinancialLinks =
            countExpensesPaidByMember(memberId) > 0 ||
                countSharesForMember(memberId) > 0 ||
                countSettlementsForMember(memberId) > 0
        if (hasFinancialLinks) return false

        val updatedItems =
            getAllLineItemsSync().mapNotNull { item ->
                val ids = item.claimedByMemberIdsCsv.split(",").mapNotNull { it.toLongOrNull() }
                if (memberId !in ids) {
                    null
                } else {
                    item.copy(claimedByMemberIdsCsv = ids.filterNot { it == memberId }.joinToString(","))
                }
            }
        if (updatedItems.isNotEmpty()) insertLineItems(updatedItems)
        deleteMemberRaw(memberId)
        return true
    }

    @Upsert
    suspend fun upsertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShares(shares: List<ExpenseShareEntity>)

    @Query("DELETE FROM expense_shares WHERE expenseId = :expenseId")
    suspend fun deleteSharesForExpense(expenseId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(items: List<ReceiptLineItemEntity>)

    @Query("DELETE FROM receipt_line_items WHERE expenseId = :expenseId")
    suspend fun deleteLineItemsForExpense(expenseId: Long)

    @Upsert
    suspend fun upsertSettlement(settlement: SettlementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettlements(settlements: List<SettlementEntity>)

    @Query("DELETE FROM settlements WHERE id = :settlementId")
    suspend fun deleteSettlementById(settlementId: Long)

    @Upsert
    suspend fun upsertBudget(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgets(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE categoryName = :categoryName")
    suspend fun deleteBudgetByCategory(categoryName: String)

    @Upsert
    suspend fun upsertCustomRate(rate: CustomCurrencyRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomRates(rates: List<CustomCurrencyRateEntity>)

    @Query("DELETE FROM custom_currency_rates WHERE currencyCode = :currencyCode")
    suspend fun deleteCustomRate(currencyCode: String)

    @Query("DELETE FROM receipt_line_items")
    suspend fun deleteAllLineItems()

    @Query("DELETE FROM expense_shares")
    suspend fun deleteAllShares()

    @Query("DELETE FROM settlements")
    suspend fun deleteAllSettlements()

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    @Query("DELETE FROM members")
    suspend fun deleteAllMembers()

    @Query("DELETE FROM groups")
    suspend fun deleteAllGroups()

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("DELETE FROM custom_currency_rates")
    suspend fun deleteAllCustomRates()

    @Transaction
    suspend fun replaceExpenseWithDetails(
        expense: ExpenseEntity,
        shares: List<ExpenseShareEntity>,
        lineItems: List<ReceiptLineItemEntity>,
    ): Long {
        val persistedId =
            if (expense.id == 0L) {
                upsertExpense(expense)
            } else {
                upsertExpense(expense)
                expense.id
            }
        deleteSharesForExpense(persistedId)
        deleteLineItemsForExpense(persistedId)
        if (shares.isNotEmpty()) {
            insertShares(shares.map { it.copy(id = 0L, expenseId = persistedId) })
        }
        if (lineItems.isNotEmpty()) {
            insertLineItems(lineItems.map { it.copy(id = 0L, expenseId = persistedId) })
        }
        return persistedId
    }

    // Atomic full-ledger restore requires all 8 Room entity tables in a single transaction
    @Suppress("LongParameterList")
    @Transaction
    suspend fun clearAllAndRestore(
        groups: List<GroupEntity>,
        members: List<MemberEntity>,
        expenses: List<ExpenseEntity>,
        shares: List<ExpenseShareEntity>,
        lineItems: List<ReceiptLineItemEntity>,
        settlements: List<SettlementEntity>,
        budgets: List<BudgetEntity>,
        customRates: List<CustomCurrencyRateEntity>,
    ) {
        deleteAllLineItems()
        deleteAllShares()
        deleteAllSettlements()
        deleteAllExpenses()
        deleteAllMembers()
        deleteAllGroups()
        deleteAllBudgets()
        deleteAllCustomRates()

        if (groups.isNotEmpty()) insertGroups(groups)
        if (members.isNotEmpty()) insertMembers(members)
        if (expenses.isNotEmpty()) insertExpenses(expenses)
        if (shares.isNotEmpty()) insertShares(shares)
        if (lineItems.isNotEmpty()) insertLineItems(lineItems)
        if (settlements.isNotEmpty()) insertSettlements(settlements)
        if (budgets.isNotEmpty()) insertBudgets(budgets)
        if (customRates.isNotEmpty()) insertCustomRates(customRates)
    }
}
