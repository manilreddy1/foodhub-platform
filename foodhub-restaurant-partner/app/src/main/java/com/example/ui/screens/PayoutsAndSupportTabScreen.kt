package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessage
import com.example.data.model.Payout
import com.example.data.repository.FirestoreRepository
import com.example.ui.theme.FoodHubGold
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.FoodHubSecondary

@Composable
fun PayoutsAndSupportTabScreen(
    repository: FirestoreRepository
) {
    val payouts by repository.payouts.collectAsState()
    val chatMessages by repository.chatMessages.collectAsState()
    val restaurant by repository.currentRestaurant.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var chatText by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = FoodHubPrimary
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Payouts & Invoices", fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.HeadsetMic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Live Chat Support", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            if (selectedTabIndex == 0) {
                // Payouts & Invoices Tab
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        // Bank Account Configuration Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = FoodHubPrimary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Settlement Bank & UPI Account", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val bankAcc = restaurant?.bankAccount.orEmpty()
                                Column {
                                    val maskedBank = if (bankAcc.length >= 4) "•••• " + bankAcc.takeLast(4) else bankAcc
                                    val upi = restaurant?.upiId.orEmpty()
                                    val bankText = if (maskedBank.isEmpty()) "Not Provided" else "Bank A/C $maskedBank"
                                    Text(text = bankText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = "UPI ID: ${upi.ifEmpty { "Not Provided" }}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(FoodHubSecondary.copy(alpha = 0.15f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(text = if (bankAcc.isNotEmpty()) "Verified" else "Pending", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FoodHubSecondary)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Payout Settlement History",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    items(payouts, key = { it.id }) { payout ->
                        PayoutRowCard(payout = payout)
                    }

                    item {
                        // Invoice Generator Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = FoodHubPrimary.copy(alpha = 0.08f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = FoodHubPrimary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(text = "Download Tax Invoice", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(text = "Monthly GST & Commission summary report", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Button(
                                    onClick = { /* Export invoice action */ },
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                // Live Chat Support Tab
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(chatMessages, key = { it.id }) { msg ->
                            ChatMessageBubble(msg = msg)
                        }
                    }

                    // Input Bar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shadowElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = chatText,
                                onValueChange = { chatText = it },
                                placeholder = { Text("Ask FoodHub Executive Support...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("support_chat_input"),
                                shape = RoundedCornerShape(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (chatText.isNotBlank()) {
                                        repository.sendSupportMessage(chatText)
                                        chatText = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(FoodHubPrimary)
                                    .testTag("send_chat_button")
                            ) {
                                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutRowCard(payout: Payout) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = payout.id, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(text = "${payout.dateFormatted} • ${payout.ordersCount} Orders", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(text = "₹${payout.amount.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = FoodHubSecondary)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(FoodHubSecondary.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(text = payout.status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = FoodHubSecondary)
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(msg: ChatMessage) {
    val isPartner = msg.sender == "PARTNER"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isPartner) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isPartner) 16.dp else 4.dp,
                        bottomEnd = if (isPartner) 4.dp else 16.dp
                    )
                )
                .background(if (isPartner) FoodHubPrimary else MaterialTheme.colorScheme.surfaceVariant)
                .padding(12.dp)
                .fillMaxWidth(0.8f)
        ) {
            Column {
                Text(
                    text = if (isPartner) "You (Partner)" else "FoodHub Support",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPartner) Color.White.copy(alpha = 0.8f) else FoodHubPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg.text,
                    fontSize = 13.sp,
                    color = if (isPartner) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
