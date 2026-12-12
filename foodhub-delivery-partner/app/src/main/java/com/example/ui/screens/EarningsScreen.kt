package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BentoBgDark
import com.example.ui.theme.BentoBorder
import com.example.ui.theme.BentoCardDark
import com.example.ui.theme.BentoGreen
import com.example.ui.theme.BentoPurpleAccent
import com.example.ui.theme.BentoPurpleDark
import com.example.ui.theme.BentoTextMuted
import com.example.ui.theme.BentoTextWhite
import com.example.ui.theme.FoodHubGreen
import com.example.ui.theme.FoodHubOrange
import com.example.ui.viewmodel.PartnerViewModel

@Composable
fun EarningsScreen(
    viewModel: PartnerViewModel
) {
    val profile by viewModel.partnerProfile.collectAsState()
    val earningsRecords by viewModel.earningsRecords.collectAsState()

    var showWithdrawDialog by remember { mutableStateOf(false) }
    var withdrawAmount by remember { mutableStateOf("500") }
    var selectedPayoutMethod by remember { mutableStateOf("UPI") } // "UPI" or "BANK"
    var customUpiId by remember { mutableStateOf(profile.kycDetails.upiId) }
    var bankAccountNumber by remember { mutableStateOf(profile.kycDetails.bankAccount) }
    var ifscCode by remember { mutableStateOf(profile.kycDetails.ifscCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BentoBgDark)
            .padding(16.dp)
    ) {
        Text("Online Earnings & Wallet Payouts", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)

        Spacer(modifier = Modifier.height(16.dp))

        // Wallet Balance Bento Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BentoBorder, RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoCardDark),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AVAILABLE WALLET BALANCE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BentoPurpleAccent, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${String.format("%.2f", profile.walletBalance)}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BentoGreen
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { showWithdrawDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("withdraw_upi_button")
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = BentoPurpleDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Instant Payout", fontWeight = FontWeight.Bold, color = BentoPurpleDark)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = BentoBorder)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("TODAY'S EARNINGS", fontSize = 10.sp, color = BentoTextMuted, letterSpacing = 0.5.sp)
                        Text("₹${profile.todayEarnings.toInt()}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                    }
                    Column {
                        Text("WEEKLY TOTAL", fontSize = 10.sp, color = BentoTextMuted, letterSpacing = 0.5.sp)
                        Text("₹${profile.weeklyEarnings.toInt()}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BentoPurpleAccent)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACTIVE PAYOUT VPA", fontSize = 10.sp, color = BentoTextMuted, letterSpacing = 0.5.sp)
                        Text(
                            text = profile.kycDetails.upiId.ifBlank { "rahul@okicici" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BentoGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("Earnings & Delivery Ledger", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(earningsRecords) { record ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Order ${record.orderId}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BentoTextWhite)
                            Text("₹${record.total.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = BentoGreen)
                        }
                        Text("${record.dateStr} • ${record.timeStr}", fontSize = 12.sp, color = BentoTextMuted)

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Base: ₹${record.baseFee.toInt()} | Dist: ₹${record.distanceBonus.toInt()} | Peak: ₹${record.peakIncentive.toInt()} | Tip: ₹${record.tip.toInt()}", fontSize = 12.sp, color = BentoTextMuted)
                        }
                    }
                }
            }
        }
    }

    // Withdrawal Modal Dialog with Real UPI & Bank Options
    if (showWithdrawDialog) {
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            containerColor = BentoCardDark,
            title = { Text("Instant Wallet Withdrawal", fontWeight = FontWeight.Bold, color = BentoTextWhite) },
            text = {
                Column {
                    Text("Select payment receiving method and amount:", fontSize = 14.sp, color = BentoTextMuted)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { selectedPayoutMethod = "UPI" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedPayoutMethod == "UPI") BentoPurpleAccent else BentoBgDark
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Instant UPI", fontWeight = FontWeight.Bold, color = if (selectedPayoutMethod == "UPI") BentoPurpleDark else BentoTextWhite)
                        }

                        Button(
                            onClick = { selectedPayoutMethod = "BANK" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedPayoutMethod == "BANK") BentoPurpleAccent else BentoBgDark
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bank NEFT/IMPS", fontWeight = FontWeight.Bold, color = if (selectedPayoutMethod == "BANK") BentoPurpleDark else BentoTextWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = withdrawAmount,
                        onValueChange = { withdrawAmount = it },
                        label = { Text("Payout Amount (₹)") },
                        leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null, tint = BentoGreen) },
                        prefix = { Text("₹ ", color = BentoGreen) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoPurpleAccent,
                            unfocusedBorderColor = BentoBorder,
                            focusedLabelColor = BentoPurpleAccent,
                            unfocusedLabelColor = BentoTextMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_amount_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedPayoutMethod == "UPI") {
                        OutlinedTextField(
                            value = customUpiId,
                            onValueChange = { customUpiId = it },
                            label = { Text("Target UPI VPA ID (Google Pay / PhonePe)") },
                            leadingIcon = { Icon(Icons.Default.QrCode, contentDescription = null, tint = BentoPurpleAccent) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BentoPurpleAccent,
                                unfocusedBorderColor = BentoBorder,
                                focusedLabelColor = BentoPurpleAccent,
                                unfocusedLabelColor = BentoTextMuted
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = bankAccountNumber,
                            onValueChange = { bankAccountNumber = it },
                            label = { Text("Bank Account Number") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BentoPurpleAccent,
                                unfocusedBorderColor = BentoBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = ifscCode,
                            onValueChange = { ifscCode = it },
                            label = { Text("IFSC Code (e.g. SBIN0001234)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BentoPurpleAccent,
                                unfocusedBorderColor = BentoBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = withdrawAmount.toDoubleOrNull() ?: 0.0
                        if (viewModel.requestInstantWithdrawal(amt)) {
                            showWithdrawDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BentoGreen)
                ) {
                    Text("Transfer ₹$withdrawAmount Now", color = BentoBgDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawDialog = false }) {
                    Text("Cancel", color = BentoTextMuted)
                }
            }
        )
    }
}
