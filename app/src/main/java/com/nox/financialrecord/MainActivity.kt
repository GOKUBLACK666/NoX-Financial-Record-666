package com.nox.financialrecord

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nox.financialrecord.data.TransactionRecord
import com.nox.financialrecord.data.TransactionType
import com.nox.financialrecord.data.WalletType
import com.nox.financialrecord.ui.AppTab
import com.nox.financialrecord.ui.FinanceUiState
import com.nox.financialrecord.ui.FinanceViewModel
import com.nox.financialrecord.ui.theme.AlertCrimson
import com.nox.financialrecord.ui.theme.DeepViolet
import com.nox.financialrecord.ui.theme.ElectricPurple
import com.nox.financialrecord.ui.theme.NeonViolet
import com.nox.financialrecord.ui.theme.NoXFinancialTheme
import com.nox.financialrecord.ui.theme.NoxBorderPurple
import com.nox.financialrecord.ui.theme.NoxCharcoalCard
import com.nox.financialrecord.ui.theme.NoxElevatedSurface
import com.nox.financialrecord.ui.theme.NoxVoidBlack
import com.nox.financialrecord.ui.theme.PositiveEmerald
import com.nox.financialrecord.ui.theme.SoftLavender
import com.nox.financialrecord.ui.theme.TextPrimary
import com.nox.financialrecord.ui.theme.TextSecondary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NoXFinancialTheme {
                val vm: FinanceViewModel = viewModel(
                    factory = FinanceViewModel.factory(application)
                )
                val state by vm.uiState.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) {
                            vm.lockCurrentBalanceOnBackground()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                NoXAppRoot(state = state, vm = vm)
            }
        }
    }
}

private fun formatCurrency(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return nf.format(amount)
}

private fun formatDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}

@Composable
private fun NoXAppRoot(state: FinanceUiState, vm: FinanceViewModel) {
    Scaffold(
        containerColor = NoxVoidBlack,
        bottomBar = {
            NavigationBar(
                containerColor = NoxCharcoalCard,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        AppTab.HOME -> Icons.Default.AccountBalanceWallet
                        AppTab.TRANSFER -> Icons.Default.SwapHoriz
                        AppTab.HISTORY -> Icons.Default.History
                        AppTab.SETTINGS -> Icons.Default.Settings
                    }
                    NavigationBarItem(
                        selected = state.currentTab == tab,
                        onClick = { vm.selectTab(tab) },
                        icon = { Icon(imageVector = icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NeonViolet,
                            selectedTextColor = NeonViolet,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = NoxElevatedSurface
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NoxVoidBlack)
                .padding(innerPadding)
        ) {
            HeaderBanner(state = state)

            if (state.statusMessage != null || state.errorMessage != null) {
                val isError = state.errorMessage != null
                val msg = state.errorMessage ?: state.statusMessage.orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { vm.clearNotices() },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isError) Color(0xFF2B1018) else Color(0xFF122624)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            color = if (isError) AlertCrimson else PositiveEmerald,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Dismiss",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            when (state.currentTab) {
                AppTab.HOME -> HomeDashboardScreen(state = state, vm = vm)
                AppTab.TRANSFER -> SelfTransferScreen(state = state, vm = vm)
                AppTab.HISTORY -> HistoryScreen(state = state, vm = vm)
                AppTab.SETTINGS -> SettingsScreen(state = state, vm = vm)
            }
        }
    }

    PinDialogsHost(state = state, vm = vm)

    if (state.lastExportedText != null && state.lastExportedTitle != null) {
        AlertDialog(
            onDismissRequest = { vm.clearExportPreview() },
            containerColor = NoxCharcoalCard,
            title = { Text(state.lastExportedTitle, color = TextPrimary, fontSize = 16.sp) },
            text = {
                Text(
                    text = state.lastExportedText.take(1200),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { vm.clearExportPreview() },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Close")
                }
            }
        )
    }
}
@Composable
private fun HeaderBanner(state: FinanceUiState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(NoxVoidBlack, DeepViolet.copy(alpha = 0.45f), NoxVoidBlack)
                )
            )
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "NoX FINANCIAL RECORD",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "100% Offline Local Vault",
                    color = SoftLavender,
                    fontSize = 12.sp
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NoxElevatedSurface,
                modifier = Modifier.border(1.dp, NoxBorderPurple, RoundedCornerShape(20.dp))
            ) {
                Text(
                    text = "Total: ${formatCurrency(state.walletSummary.totalBalance)}",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeDashboardScreen(state: FinanceUiState, vm: FinanceViewModel) {
    val context = LocalContext.current
    var selectedWallet by remember { mutableStateOf(WalletType.MY) }
    var txType by remember { mutableStateOf(TransactionType.ADD) }
    var amountInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var selectedDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(ElectricPurple, NeonViolet)),
                        RoundedCornerShape(20.dp)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (state.isCurrentUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = NeonViolet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Current Balance",
                                color = SoftLavender,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(
                            onClick = { vm.onEyeButtonTapped() },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NoxElevatedSurface)
                        ) {
                            Icon(
                                imageVector = if (state.isCurrentUnlocked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle Current Balance",
                                tint = NeonViolet
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (state.isCurrentUnlocked) {
                        Text(
                            text = formatCurrency(state.walletSummary.currentBalance),
                            color = TextPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Unlocked for active session • Auto-locks in background",
                            color = PositiveEmerald,
                            fontSize = 12.sp
                        )
                    } else {
                        Text(
                            text = "•••••• (Hidden)",
                            color = TextPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.isPinConfigured) {
                                "Eye button tap karke PIN enter karein"
                            } else {
                                "Eye button tap karke pehle PIN set karein"
                            },
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NoxBorderPurple, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NoxElevatedSurface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "My Balance",
                        color = NeonViolet,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = formatCurrency(state.walletSummary.myBalance),
                        color = TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Always visible • No PIN required",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NoxBorderPurple, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Quick Transaction",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = txType == TransactionType.ADD,
                            onClick = { txType = TransactionType.ADD },
                            label = { Text("ADD") },
                            leadingIcon = {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepViolet,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = txType == TransactionType.SPEND,
                            onClick = { txType = TransactionType.SPEND },
                            label = { Text("SPEND") },
                            leadingIcon = {
                                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4A1220),
                                selectedLabelColor = AlertCrimson
                            )
                        )
                    }

                    Text("Wallet Choose Karein:", color = TextSecondary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WalletType.entries.forEach { wallet ->
                            FilterChip(
                                selected = selectedWallet == wallet,
                                onClick = { selectedWallet = wallet },
                                label = { Text(wallet.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricPurple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Amount (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it },
                        label = { Text("Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Date: ${formatDateTime(selectedDateMillis)}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        TextButton(onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val picked = Calendar.getInstance().apply {
                                        set(y, m, d, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
                                    }
                                    selectedDateMillis = picked.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) {
                            Text("Change Date", color = NeonViolet)
                        }
                    }

                    Button(
                        onClick = {
                            vm.addOrSpendTransaction(
                                wallet = selectedWallet,
                                type = txType,
                                amountText = amountInput,
                                description = descInput,
                                timestampMillis = selectedDateMillis
                            )
                            amountInput = ""
                            descInput = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (txType == TransactionType.ADD) ElectricPurple else AlertCrimson
                        )
                    ) {
                        Text(
                            text = if (txType == TransactionType.ADD) "Save ADD Entry" else "Save SPEND Entry",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun SelfTransferScreen(state: FinanceUiState, vm: FinanceViewModel) {
    var option by remember { mutableStateOf(1) }
    var transferAmount by remember { mutableStateOf("") }
    var transferNote by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val fromWallet = if (option == 1) WalletType.CURRENT else WalletType.MY
    val toWallet = if (option == 1) WalletType.MY else WalletType.CURRENT

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Self Transfer",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Apne dono wallets ke beech balance shift karein (New income ya expense nahi mana jayega).",
            color = TextSecondary,
            fontSize = 13.sp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = option == 1,
                onClick = { option = 1 },
                label = { Text("Current → My", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricPurple,
                    selectedLabelColor = Color.White
                )
            )
            FilterChip(
                selected = option == 2,
                onClick = { option = 2 },
                label = { Text("My → Current", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricPurple,
                    selectedLabelColor = Color.White
                )
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NoxBorderPurple, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Source Wallet: ${fromWallet.label}", color = NeonViolet, fontWeight = FontWeight.SemiBold)
                Text("Destination Wallet: ${toWallet.label}", color = SoftLavender, fontWeight = FontWeight.SemiBold)
            }
        }

        OutlinedTextField(
            value = transferAmount,
            onValueChange = { transferAmount = it },
            label = { Text("Transfer Amount (₹)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = transferNote,
            onValueChange = { transferNote = it },
            label = { Text("Note (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { showConfirmDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
        ) {
            Text("Review & Transfer", fontWeight = FontWeight.Bold)
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = NoxCharcoalCard,
            title = { Text("Confirm Self Transfer", color = TextPrimary) },
            text = {
                Text(
                    text = "Kya aap ₹${transferAmount.ifBlank { "0" }} ko ${fromWallet.label} se ${toWallet.label} mein transfer karna chahte hain?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.selfTransfer(fromWallet, toWallet, transferAmount, transferNote)
                        transferAmount = ""
                        transferNote = ""
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
@Composable
private fun HistoryScreen(state: FinanceUiState, vm: FinanceViewModel) {
    var activeHistoryWallet by remember { mutableStateOf(WalletType.MY) }
    var editingRecord by remember { mutableStateOf<TransactionRecord?>(null) }
    var editAmount by remember { mutableStateOf("") }
    var editDesc by remember { mutableStateOf("") }
    var deletingRecord by remember { mutableStateOf<TransactionRecord?>(null) }

    val filteredList = remember(
        state.transactions,
        activeHistoryWallet,
        state.searchQuery,
        state.selectedTypeFilter,
        state.startDateMillis,
        state.endDateMillis
    ) {
        state.transactions.filter { tx ->
            val walletMatch = tx.wallet == activeHistoryWallet.name
            val typeMatch = state.selectedTypeFilter == "ALL" || tx.type == state.selectedTypeFilter
            val queryMatch = state.searchQuery.isBlank() ||
                tx.description.contains(state.searchQuery.trim(), ignoreCase = true) ||
                tx.type.contains(state.searchQuery.trim(), ignoreCase = true)
            val afterStart = state.startDateMillis == null || tx.timestampMillis >= state.startDateMillis
            val beforeEnd = state.endDateMillis == null || tx.timestampMillis <= state.endDateMillis
            walletMatch && typeMatch && queryMatch && afterStart && beforeEnd
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = activeHistoryWallet == WalletType.MY,
                    onClick = { activeHistoryWallet = WalletType.MY },
                    label = { Text("My History") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricPurple,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = activeHistoryWallet == WalletType.CURRENT,
                    onClick = { activeHistoryWallet = WalletType.CURRENT },
                    label = { Text("Current History") },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricPurple,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { vm.updateSearchQuery(it) },
                label = { Text("Search description ya type...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "ADD", "SPEND", "TRANSFER").forEach { typeTag ->
                    FilterChip(
                        selected = state.selectedTypeFilter == typeTag,
                        onClick = { vm.updateTypeFilter(typeTag) },
                        label = { Text(typeTag, fontSize = 11.sp) }
                    )
                }
            }
        }

        if (state.monthlySummaries.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NoxBorderPurple, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Monthly Summaries", color = NeonViolet, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        state.monthlySummaries.take(3).forEach { m ->
                            Text(
                                text = "${m.monthKey} • Added: ${formatCurrency(m.added)} | Spent: ${formatCurrency(m.spent)}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        if (activeHistoryWallet == WalletType.CURRENT && !state.isCurrentUnlocked) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NoxBorderPurple, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(32.dp))
                        Text("Current History PIN Protected Hai", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("Current Balance unlock karne ke baad history dekh sakte hain.", color = TextSecondary, fontSize = 13.sp)
                        Button(
                            onClick = { vm.onEyeButtonTapped() },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                        ) {
                            Text("Unlock with PIN")
                        }
                    }
                }
            }
        } else if (filteredList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
                ) {
                    Text(
                        text = "Koi transaction record nahi mila.",
                        color = TextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredList, key = { it.id }) { tx ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NoxBorderPurple.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "[${tx.type}] ${tx.description}",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDateTime(tx.timestampMillis),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            val amtColor = when (tx.type) {
                                TransactionType.ADD.name -> PositiveEmerald
                                TransactionType.SPEND.name -> AlertCrimson
                                else -> NeonViolet
                            }
                            Text(
                                text = formatCurrency(tx.amount),
                                color = amtColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        editingRecord = tx
                                        editAmount = tx.amount.toString()
                                        editDesc = tx.description
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { deletingRecord = tx },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingRecord != null) {
        val target = editingRecord!!
        AlertDialog(
            onDismissRequest = { editingRecord = null },
            containerColor = NoxCharcoalCard,
            title = { Text("Edit Transaction", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editAmount,
                        onValueChange = { editAmount = it },
                        label = { Text("Amount") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("Description") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.updateTransaction(target, editAmount, editDesc)
                        editingRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRecord = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (deletingRecord != null) {
        val target = deletingRecord!!
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            containerColor = NoxCharcoalCard,
            title = { Text("Delete Transaction?", color = TextPrimary) },
            text = { Text("Kya aap is record ko permanently delete karna chahte hain?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteTransaction(target)
                        deletingRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
@Composable
private fun SettingsScreen(state: FinanceUiState, vm: FinanceViewModel) {
    var restoreJsonInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("PIN & Security", color = NeonViolet, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { vm.openPinSetupDialog() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text(if (state.isPinConfigured) "Reset Setup" else "Set PIN")
                }
                OutlinedButton(
                    onClick = { vm.openChangePinDialog() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Change PIN", color = TextPrimary)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { vm.openRecoveryPinDialog() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Forgot PIN / Recovery", color = SoftLavender)
            }
        }

        item {
            Text("Export, Backup & Restore", color = NeonViolet, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { vm.exportCsv() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Export CSV")
                }
                Button(
                    onClick = { vm.exportBackupJson() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepViolet)
                ) {
                    Text("Backup JSON")
                }
            }
        }

        item {
            OutlinedTextField(
                value = restoreJsonInput,
                onValueChange = { restoreJsonInput = it },
                label = { Text("Paste Backup JSON to Restore") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    vm.restoreBackupJson(restoreJsonInput)
                    restoreJsonInput = ""
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Text("Restore Backup")
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NoxBorderPurple, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NoxCharcoalCard)
            ) {
                Text(
                    text = "Storage Note: Saara data aapke phone ke local Room Database mein offline save hota hai. App uninstall karne, app data clear karne, ya phone reset karne par local data delete ho sakta hai—isliye regular Backup JSON save rakhein.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PinDialogsHost(state: FinanceUiState, vm: FinanceViewModel) {
    if (state.showPinSetupDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var recovery by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { vm.dismissPinSetupDialog() },
            containerColor = NoxCharcoalCard,
            title = { Text("Create Security PIN", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it },
                        label = { Text("New PIN (4+ digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it },
                        label = { Text("Confirm PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = recovery,
                        onValueChange = { recovery = it },
                        label = { Text("Recovery Key / Answer") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.setupPin(pin, confirmPin, recovery) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissPinSetupDialog() }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (state.showUnlockPinDialog) {
        var enteredPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.dismissUnlockPinDialog() },
            containerColor = NoxCharcoalCard,
            title = { Text("Unlock Current Balance", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = { enteredPin = it },
                        label = { Text("Enter PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    TextButton(onClick = {
                        vm.dismissUnlockPinDialog()
                        vm.openRecoveryPinDialog()
                    }) {
                        Text("Forgot PIN? Recover", color = NeonViolet)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.verifyUnlockPin(enteredPin)
                        enteredPin = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissUnlockPinDialog() }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (state.showChangePinDialog) {
        var oldPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmNew by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.dismissChangePinDialog() },
            containerColor = NoxCharcoalCard,
            title = { Text("Change PIN", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = oldPin,
                        onValueChange = { oldPin = it },
                        label = { Text("Current PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it },
                        label = { Text("New PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = confirmNew,
                        onValueChange = { confirmNew = it },
                        label = { Text("Confirm New PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.changePin(oldPin, newPin, confirmNew) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Update PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissChangePinDialog() }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (state.showRecoveryPinDialog) {
        var recoveryAnswer by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmNew by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.dismissRecoveryPinDialog() },
            containerColor = NoxCharcoalCard,
            title = { Text("Recover & Reset PIN", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = recoveryAnswer,
                        onValueChange = { recoveryAnswer = it },
                        label = { Text("Saved Recovery Answer") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it },
                        label = { Text("New PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = confirmNew,
                        onValueChange = { confirmNew = it },
                        label = { Text("Confirm New PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.recoverPin(recoveryAnswer, newPin, confirmNew) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                ) {
                    Text("Reset PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissRecoveryPinDialog() }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
