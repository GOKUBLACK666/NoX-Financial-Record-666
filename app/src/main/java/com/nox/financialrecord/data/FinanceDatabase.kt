package com.nox.financialrecord.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionRecord>>

    @Query("SELECT * FROM transactions WHERE wallet = :wallet ORDER BY timestampMillis DESC, id DESC")
    fun observeTransactionsByWallet(wallet: String): Flow<List<TransactionRecord>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(record: TransactionRecord): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(records: List<TransactionRecord>)

    @Update
    suspend fun updateTransaction(record: TransactionRecord)

    @Delete
    suspend fun deleteTransaction(record: TransactionRecord)

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Transaction
    suspend fun replaceAllTransactions(records: List<TransactionRecord>) {
        clearAllTransactions()
        if (records.isNotEmpty()) {
            insertAll(records)
        }
    }
}

@Database(
    entities = [TransactionRecord::class],
    version = 1,
    exportSchema = false
)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: FinanceDatabase? = null

        fun getInstance(context: Context): FinanceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FinanceDatabase::class.java,
                    "nox_financial_record.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

fun calculateWalletSummary(records: List<TransactionRecord>): WalletSummary {
    var current = 0.0
    var my = 0.0

    for (tx in records) {
        when (tx.wallet) {
            WalletType.CURRENT.name -> {
                when (tx.type) {
                    TransactionType.ADD.name -> current += tx.amount
                    TransactionType.SPEND.name, TransactionType.TRANSFER.name -> current -= tx.amount
                }
            }
            WalletType.MY.name -> {
                when (tx.type) {
                    TransactionType.ADD.name -> my += tx.amount
                    TransactionType.SPEND.name, TransactionType.TRANSFER.name -> my -= tx.amount
                }
            }
        }
    }

    return WalletSummary(
        currentBalance = current,
        myBalance = my,
        totalBalance = current + my
    )
}
