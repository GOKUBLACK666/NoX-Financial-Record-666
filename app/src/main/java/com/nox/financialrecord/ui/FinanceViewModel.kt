package com.nox.financialrecord.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nox.financialrecord.data.FinanceBackupManager
import com.nox.financialrecord.data.FinanceDatabase
import com.nox.financialrecord.data.MonthlySummary
import com.nox.financialrecord.data.TransactionRecord
import com.nox.financialrecord.data.TransactionType
import com.nox.financialrecord.data.WalletSummary
import com.nox.financialrecord.data.WalletType
import com.nox.financialrecord.data.calculateWalletSummary
import com.nox.financialrecord.security.PinSecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppTab(val title: String) {
    HOME("Home"),
    TRANSFER("Transfer"),
    HISTORY("History"),
    SETTINGS("Settings")
}

data class FinanceUiState(
    val currentTab: AppTab = AppTab.HOME,
    val walletSummary: WalletSummary = WalletSummary(),
    val isCurrentUnlocked: Boolean = false,
    val isPinConfigured: Boolean = false,
    val showPinSetupDialog: Boolean = false,
    val showUnlockPinDialog: Boolean = false,
    val showChangePinDialog: Boolean = false,
    val showRecoveryPinDialog: Boolean = false,
    val transactions: List<TransactionRecord> = emptyList(),
    val searchQuery: String = "",
    val selectedTypeFilter: String = "ALL", // ALL, ADD, SPEND, TRANSFER
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val monthlySummaries: List<MonthlySummary> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastExportedText: String? = null,
    val lastExportedTitle: String? = null
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = FinanceDatabase.getInstance(application).transactionDao()
    private val pinManager = PinSecurityManager(application)

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    private val _isCurrentUnlocked = MutableStateFlow(false)
    private val _isPinConfigured = MutableStateFlow(pinManager.isPinConfigured())
    private val _showPinSetupDialog = MutableStateFlow(false)
    private val _showUnlockPinDialog = MutableStateFlow(false)
    private val _showChangePinDialog = MutableStateFlow(false)
    private val _showRecoveryPinDialog = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedTypeFilter = MutableStateFlow("ALL")
    private val _startDateMillis = MutableStateFlow<Long?>(null)
    private val _endDateMillis = MutableStateFlow<Long?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _lastExportedText = MutableStateFlow<String?>(null)
    private val _lastExportedTitle = MutableStateFlow<String?>(null)

    private val allTransactionsFlow = dao.observeAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<FinanceUiState> = combine(
        allTransactionsFlow,
        _currentTab,
        _isCurrentUnlocked,
        _isPinConfigured,
        combine(
            _showPinSetupDialog,
            _showUnlockPinDialog,
            _showChangePinDialog,
            _showRecoveryPinDialog
        ) { s1, s2, s3, s4 -> Quad(s1, s2, s3, s4) },
        combine(
            _searchQuery,
            _selectedTypeFilter,
            _startDateMillis,
            _endDateMillis
        ) { q, t, sd, ed -> Quad(q, t, sd, ed) },
        combine(
            _statusMessage,
            _errorMessage,
            _lastExportedText,
            _lastExportedTitle
        ) { st, er, exText, exTitle -> Quad(st, er, exText, exTitle) }
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val txList = values[0] as List<TransactionRecord>
        val tab = values[1] as AppTab
        val unlocked = values[2] as Boolean
        val pinConfigured = values[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val dialogs = values[4] as Quad<Boolean, Boolean, Boolean, Boolean>
        @Suppress("UNCHECKED_CAST")
        val filters = values[5] as Quad<String, String, Long?, Long?>
        @Suppress("UNCHECKED_CAST")
        val notices = values[6] as Quad<String?, String?, String?, String?>

        val summary = calculateWalletSummary(txList)
        val monthly = computeMonthlySummaries(txList)

        FinanceUiState(
            currentTab = tab,
            walletSummary = summary,
            isCurrentUnlocked = unlocked && pinConfigured,
            isPinConfigured = pinConfigured,
            showPinSetupDialog = dialogs.first,
            showUnlockPinDialog = dialogs.second,
            showChangePinDialog = dialogs.third,
            showRecoveryPinDialog = dialogs.fourth,
            transactions = txList,
            searchQuery = filters.first,
            selectedTypeFilter = filters.second,
            startDateMillis = filters.third,
            endDateMillis = filters.fourth,
            monthlySummaries = monthly,
            statusMessage = notices.first,
            errorMessage = notices.second,
            lastExportedText = notices.third,
            lastExportedTitle = notices.fourth
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinanceUiState(isPinConfigured = pinManager.isPinConfigured()))

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun clearNotices() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun clearExportPreview() {
        _lastExportedText.value = null
        _lastExportedTitle.value = null
    }

    fun lockCurrentBalanceOnBackground() {
        _isCurrentUnlocked.value = false
        _showUnlockPinDialog.value = false
    }

    fun onEyeButtonTapped() {
        if (!_isPinConfigured.value) {
            _showPinSetupDialog.value = true
            return
        }
        if (_isCurrentUnlocked.value) {
            _isCurrentUnlocked.value = false
        } else {
            _showUnlockPinDialog.value = true
        }
    }

    fun openPinSetupDialog() {
        _showPinSetupDialog.value = true
    }

    fun dismissPinSetupDialog() {
        _showPinSetupDialog.value = false
    }

    fun dismissUnlockPinDialog() {
        _showUnlockPinDialog.value = false
    }

    fun openChangePinDialog() {
        if (!_isPinConfigured.value) {
            _showPinSetupDialog.value = true
        } else {
            _showChangePinDialog.value = true
        }
    }

    fun dismissChangePinDialog() {
        _showChangePinDialog.value = false
    }

    fun openRecoveryPinDialog() {
        if (!_isPinConfigured.value) {
            _showPinSetupDialog.value = true
        } else {
            _showRecoveryPinDialog.value = true
        }
    }

    fun dismissRecoveryPinDialog() {
        _showRecoveryPinDialog.value = false
    }

    fun setupPin(pin: String, confirmPin: String, recoveryAnswer: String) {
        if (pin.trim() != confirmPin.trim()) {
            _errorMessage.value = "PIN aur Confirm PIN match nahi kar rahe."
            return
        }
        val result = pinManager.setupPin(pin, recoveryAnswer)
        result.onSuccess {
            _isPinConfigured.value = true
            _isCurrentUnlocked.value = true
            _showPinSetupDialog.value = false
            _statusMessage.value = "PIN set ho gaya aur Current Balance unlock hai."
        }.onFailure { err ->
            _errorMessage.value = err.message ?: "PIN setup fail ho gaya."
        }
    }

    fun verifyUnlockPin(pin: String) {
        if (pinManager.verifyPin(pin)) {
            _isCurrentUnlocked.value = true
            _showUnlockPinDialog.value = false
            _statusMessage.value = "Current Balance unlocked."
        } else {
            _errorMessage.value = "Galat PIN! Dobara try karo."
        }
    }

    fun changePin(currentPin: String, newPin: String, confirmNewPin: String) {
        if (newPin.trim() != confirmNewPin.trim()) {
            _errorMessage.value = "Naya PIN aur Confirm PIN match nahi kar rahe."
            return
        }
        pinManager.changePin(currentPin, newPin).onSuccess {
            _showChangePinDialog.value = false
            _statusMessage.value = "PIN successfully change ho gaya."
        }.onFailure { err ->
            _errorMessage.value = err.message ?: "PIN change nahi ho saka."
        }
    }

    fun recoverPin(recoveryAnswer: String, newPin: String, confirmNewPin: String) {
        if (newPin.trim() != confirmNewPin.trim()) {
            _errorMessage.value = "Naya PIN aur Confirm PIN match nahi kar rahe."
            return
        }
        pinManager.resetPinWithRecovery(recoveryAnswer, newPin).onSuccess {
            _showRecoveryPinDialog.value = false
            _isCurrentUnlocked.value = true
            _statusMessage.value = "Recovery successful! Naya PIN set ho gaya."
        }.onFailure { err ->
            _errorMessage.value = err.message ?: "Recovery answer galat hai."
        }
    }

    fun addOrSpendTransaction(
        wallet: WalletType,
        type: TransactionType,
        amountText: String,
        description: String,
        timestampMillis: Long
    ) {
        if (type == TransactionType.TRANSFER) {
            _errorMessage.value = "Transfer ke liye Self Transfer section use karo."
            return
        }

        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount <= 0.0 || amount.isNaN() || amount.isInfinite()) {
            _errorMessage.value = "Sahi aur 0 se bada amount enter karo."
            return
        }

        val cleanDesc = description.trim().ifEmpty {
            if (type == TransactionType.ADD) "Added Funds" else "Expense"
        }

        val currentSummary = calculateWalletSummary(allTransactionsFlow.value)
        val available = if (wallet == WalletType.CURRENT) currentSummary.currentBalance else currentSummary.myBalance

        if (type == TransactionType.SPEND && amount > available) {
            _errorMessage.value = "${wallet.label} mein itna balance available nahi hai."
            return
        }

        viewModelScope.launch {
            try {
                dao.insertTransaction(
                    TransactionRecord(
                        wallet = wallet.name,
                        type = type.name,
                        amount = amount,
                        description = cleanDesc,
                        timestampMillis = timestampMillis,
                        relatedWallet = null
                    )
                )
                _statusMessage.value = "${type.label} record save ho gaya (${wallet.label})."
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Transaction save nahi ho saka."
            }
        }
    }

    fun selfTransfer(
        fromWallet: WalletType,
        toWallet: WalletType,
        amountText: String,
        note: String
    ) {
        if (fromWallet == toWallet) {
            _errorMessage.value = "Source aur destination wallet alag hone chahiye."
            return
        }
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount <= 0.0 || amount.isNaN() || amount.isInfinite()) {
            _errorMessage.value = "Sahi transfer amount enter karo."
            return
        }

        val summary = calculateWalletSummary(allTransactionsFlow.value)
        val sourceBalance = if (fromWallet == WalletType.CURRENT) summary.currentBalance else summary.myBalance
        if (amount > sourceBalance) {
            _errorMessage.value = "${fromWallet.label} mein transfer ke liye kaafi balance nahi hai."
            return
        }

        val now = System.currentTimeMillis()
        val detail = note.trim().ifEmpty { "Self Transfer: ${fromWallet.label} -> ${toWallet.label}" }

        viewModelScope.launch {
            try {
                dao.insertTransaction(
                    TransactionRecord(
                        wallet = fromWallet.name,
                        type = TransactionType.TRANSFER.name,
                        amount = amount,
                        description = detail,
                        timestampMillis = now,
                        relatedWallet = toWallet.name
                    )
                )
                dao.insertTransaction(
                    TransactionRecord(
                        wallet = toWallet.name,
                        type = TransactionType.ADD.name,
                        amount = amount,
                        description = "Transfer received from ${fromWallet.label} ($detail)",
                        timestampMillis = now,
                        relatedWallet = fromWallet.name
                    )
                )
                _statusMessage.value = "Transfer complete: ${fromWallet.label} → ${toWallet.label}."
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Self transfer fail ho gaya."
            }
        }
    }

    fun updateTransaction(record: TransactionRecord, newAmountText: String, newDescription: String) {
        val parsed = newAmountText.trim().toDoubleOrNull()
        if (parsed == null || parsed <= 0.0 || parsed.isNaN() || parsed.isInfinite()) {
            _errorMessage.value = "Valid amount enter karo."
            return
        }
        val cleanDesc = newDescription.trim().ifEmpty { record.description }
        viewModelScope.launch {
            try {
                dao.updateTransaction(record.copy(amount = parsed, description = cleanDesc))
                _statusMessage.value = "Transaction update ho gaya."
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Update fail ho gaya."
            }
        }
    }

    fun deleteTransaction(record: TransactionRecord) {
        viewModelScope.launch {
            try {
                dao.deleteTransaction(record)
                _statusMessage.value = "Transaction delete ho gaya."
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Delete fail ho gaya."
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateTypeFilter(type: String) {
        _selectedTypeFilter.value = type
    }

    fun updateDateRange(startMillis: Long?, endMillis: Long?) {
        _startDateMillis.value = startMillis
        _endDateMillis.value = endMillis
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedTypeFilter.value = "ALL"
        _startDateMillis.value = null
        _endDateMillis.value = null
    }

    fun exportCsv() {
        val context = getApplication<Application>()
        val csvContent = FinanceBackupManager.buildCsv(allTransactionsFlow.value)
        val fileName = "nox_financial_records_${System.currentTimeMillis()}.csv"
        FinanceBackupManager.writeExportFile(context, fileName, csvContent)
            .onSuccess { file ->
                _lastExportedTitle.value = "CSV Exported: ${file.name}"
                _lastExportedText.value = csvContent
                _statusMessage.value = "CSV file save ho gayi: ${file.absolutePath}"
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "CSV export fail ho gaya."
            }
    }

    fun exportBackupJson() {
        val context = getApplication<Application>()
        val jsonContent = FinanceBackupManager.buildBackupJson(allTransactionsFlow.value)
        val fileName = "nox_backup_${System.currentTimeMillis()}.json"
        FinanceBackupManager.writeExportFile(context, fileName, jsonContent)
            .onSuccess { file ->
                _lastExportedTitle.value = "Backup JSON Created: ${file.name}"
                _lastExportedText.value = jsonContent
                _statusMessage.value = "Backup file save ho gayi: ${file.absolutePath}"
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Backup fail ho gaya."
            }
    }

    fun restoreBackupJson(jsonText: String) {
        val parsed = FinanceBackupManager.parseBackupJson(jsonText)
        parsed.onSuccess { records ->
            viewModelScope.launch {
                try {
                    dao.replaceAllTransactions(records)
                    _statusMessage.value = "Backup restore ho gaya (${records.size} records)."
                } catch (e: Exception) {
                    _errorMessage.value = e.message ?: "Restore fail ho gaya."
                }
            }
        }.onFailure { err ->
            _errorMessage.value = err.message ?: "Invalid backup JSON."
        }
    }

    private fun computeMonthlySummaries(records: List<TransactionRecord>): List<MonthlySummary> {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val map = linkedMapOf<String, Pair<Double, Double>>()
        for (r in records) {
            val key = sdf.format(Date(r.timestampMillis))
            val currentPair = map[key] ?: (0.0 to 0.0)
            val updatedPair = when (r.type) {
                TransactionType.ADD.name -> currentPair.copy(first = currentPair.first + r.amount)
                TransactionType.SPEND.name -> currentPair.copy(second = currentPair.second + r.amount)
                else -> currentPair
            }
            map[key] = updatedPair
        }
        return map.map { (month, pair) ->
            MonthlySummary(monthKey = month, added = pair.first, spent = pair.second)
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FinanceViewModel(application) as T
                }
            }
        }
    }
}
