package io.appfactory.splitledger.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val baseCurrency: String,
    val createdAtMs: Long,
    val isArchived: Boolean = false,
)

@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["groupId"]),
    ],
)
data class MemberEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val groupId: Long,
    val name: String,
    val colorHex: Long,
    val isSelf: Boolean = false,
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["paidByMemberId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["paidByMemberId"]),
        Index(value = ["occurredAtMs"]),
    ],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val groupId: Long?,
    val title: String,
    val merchantRaw: String,
    val merchantNormalized: String,
    val categoryName: String,
    val currencyCode: String,
    val subtotalMinor: Long,
    val taxMinor: Long,
    val serviceChargeMinor: Long,
    val tipMinor: Long,
    val totalMinor: Long,
    val paidByMemberId: Long?,
    val splitModeName: String,
    val receiptImagePath: String?,
    val ocrEngineName: String?,
    val isTaxDeductible: Boolean,
    val notes: String,
    val occurredAtMs: Long,
    val createdAtMs: Long,
)

@Entity(
    tableName = "expense_shares",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["expenseId"]),
        Index(value = ["memberId"]),
    ],
)
data class ExpenseShareEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val expenseId: Long,
    val memberId: Long,
    val amountMinor: Long,
    val percentageBps: Int,
    val shareWeightTimes100: Int,
)

@Entity(
    tableName = "receipt_line_items",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["expenseId"]),
    ],
)
data class ReceiptLineItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val expenseId: Long,
    val name: String,
    val quantity: Int,
    val unitPriceMinor: Long,
    val lineTotalMinor: Long,
    val claimedByMemberIdsCsv: String,
    val leftNorm: Float?,
    val topNorm: Float?,
    val rightNorm: Float?,
    val bottomNorm: Float?,
    val categoryHintName: String?,
)

@Entity(
    tableName = "settlements",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["fromMemberId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["toMemberId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["fromMemberId"]),
        Index(value = ["toMemberId"]),
    ],
)
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val groupId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val currencyCode: String,
    val note: String,
    val settledAtMs: Long,
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey
    val categoryName: String,
    val monthlyLimitMinor: Long,
    val currencyCode: String,
)

@Entity(tableName = "custom_currency_rates")
data class CustomCurrencyRateEntity(
    @PrimaryKey
    val currencyCode: String,
    val ratePerUsd: Double,
    val updatedAtMs: Long,
)

data class ExpenseWithRelations(
    @Embedded
    val expense: ExpenseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId",
    )
    val shares: List<ExpenseShareEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId",
    )
    val lineItems: List<ReceiptLineItemEntity>,
)
