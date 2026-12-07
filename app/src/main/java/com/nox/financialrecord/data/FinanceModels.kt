package com.nox.financialrecord.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WalletType(val label: String) {
    CURRENT("Current Balance"),
    MY("My Balance")
}

enum class TransactionType(val label: String) {
    ADD("ADD"),
    SPEND("SPEND"),
    TRANSFER("TRANSFER")
}

@Entity(tableName = "transactions")
data class TransactionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val wallet: String, // CURRENT or MY
    val type: String, // ADD, SPEND, TRANSFER
    val amount: Double,
    val description: String,
    val timestampMillis: Long,
    val relatedWallet: String? = null
)

data class WalletSummary(
    val currentBalance: Double = 0.0,
    val myBalance: Double = 0.0,
    val totalBalance: Double = 0.0
)

data class MonthlySummary(
    val monthKey: String, // e.g., "2026-12"
    val added: Double = 0.0,
    val spent: Double = 0.0
)
