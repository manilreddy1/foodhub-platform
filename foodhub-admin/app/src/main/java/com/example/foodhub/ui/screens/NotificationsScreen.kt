package com.example.foodhub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(viewModel: AdminViewModel) {
    var targetAudience by remember { mutableStateOf("ALL_USERS") }
    var title by remember { mutableStateOf("🔥 Weekend Special - 50% OFF!") }
    var body by remember { mutableStateOf("Order your favorite biryani & burgers with code FOODHUB50. Valid today only!") }
    var lastSentStatus by remember { mutableStateOf<String?>(null) }

    val audiences = listOf(
        "ALL_USERS" to "All App Users",
        "CUSTOMERS" to "Customers Only",
        "DELIVERY_PARTNERS" to "Delivery Partners",
        "RESTAURANTS" to "Restaurant Partners"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Firebase Cloud Messaging (FCM) Broadcast Center",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Select Target Audience:", fontSize = 13.sp, color = Color(0xFF94A3B8))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(audiences) { (key, label) ->
                            FilterChip(
                                selected = targetAudience == key,
                                onClick = { targetAudience = key },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FoodHubOrange,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFF1E222D),
                                    labelColor = Color(0xFF94A3B8)
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Notification Title") },
                        modifier = Modifier.fillMaxWidth().testTag("fcm_title_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Push Notification Message Body") },
                        modifier = Modifier.fillMaxWidth().height(100.dp).testTag("fcm_body_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    Button(
                        onClick = {
                            viewModel.sendBroadcast(targetAudience, title, body)
                            lastSentStatus = "Broadcast successfully dispatched to $targetAudience via FCM!"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("send_broadcast_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Realtime Push Notification", fontWeight = FontWeight.Bold)
                    }

                    if (lastSentStatus != null) {
                        Surface(
                            color = StatusGreenBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lastSentStatus!!,
                                color = StatusGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
