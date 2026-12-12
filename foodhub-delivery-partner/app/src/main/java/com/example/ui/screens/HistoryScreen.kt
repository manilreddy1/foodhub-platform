package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BentoBorder
import com.example.ui.theme.BentoCardDark
import com.example.ui.theme.BentoGreen
import com.example.ui.theme.BentoPurpleAccent
import com.example.ui.theme.BentoTextMuted
import com.example.ui.theme.BentoTextWhite
import com.example.ui.viewmodel.PartnerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: PartnerViewModel
) {
    val deliveryHistory by viewModel.deliveryHistory.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.History, contentDescription = null, tint = BentoPurpleAccent)
            Spacer(modifier = Modifier.padding(start = 8.dp))
            Text("Delivery History", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (deliveryHistory.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BentoBorder, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BentoGreen, modifier = Modifier.height(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No completed deliveries yet today", fontWeight = FontWeight.SemiBold, color = BentoTextWhite)
                    Text("Complete delivery requests from the dashboard to log trip records.", fontSize = 12.sp, color = BentoTextMuted)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(deliveryHistory) { item ->
                    val dateFormatted = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(item.completedAtTimestamp))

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
                                Text("Order ${item.orderNumber}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BentoTextWhite)
                                Text("₹${(item.deliveryFee + item.tip).toInt()}", fontWeight = FontWeight.ExtraBold, color = BentoGreen, fontSize = 16.sp)
                            }

                            Text(dateFormatted, fontSize = 12.sp, color = BentoTextMuted)

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Restaurant, contentDescription = null, tint = BentoPurpleAccent, modifier = Modifier.height(16.dp))
                                Spacer(modifier = Modifier.padding(start = 6.dp))
                                Text("Pickup: ${item.restaurantName}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = BentoTextWhite)
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = BentoGreen, modifier = Modifier.height(16.dp))
                                Spacer(modifier = Modifier.padding(start = 6.dp))
                                Text("Drop: ${item.customerName} (${item.customerAddress})", fontSize = 13.sp, color = BentoTextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
