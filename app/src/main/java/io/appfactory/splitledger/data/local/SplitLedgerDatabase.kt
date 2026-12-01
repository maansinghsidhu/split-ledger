package io.appfactory.splitledger.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GroupEntity::class,
        MemberEntity::class,
        ExpenseEntity::class,
        ExpenseShareEntity::class,
        ReceiptLineItemEntity::class,
        SettlementEntity::class,
        BudgetEntity::class,
        CustomCurrencyRateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SplitLedgerDatabase : RoomDatabase() {
    abstract fun dao(): SplitLedgerDao

    companion object {
        @Volatile
        private var instance: SplitLedgerDatabase? = null

        fun getInstance(context: Context): SplitLedgerDatabase = instance ?: synchronized(this) {
            instance ?: Room
                .databaseBuilder(
                    context.applicationContext,
                    SplitLedgerDatabase::class.java,
                    "split_ledger.db",
                )
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
                .also { db -> instance = db }
        }

        fun createInMemory(context: Context): SplitLedgerDatabase = Room
            .inMemoryDatabaseBuilder(
                context.applicationContext,
                SplitLedgerDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    }
}
