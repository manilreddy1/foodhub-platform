package com.example.foodhub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.data.model.SupportTicket
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@Composable
fun SupportTicketsScreen(viewModel: AdminViewModel) {
    val tickets by viewModel.supportTickets.collectAsState()
    var selectedTicketForResolve by remember { mutableStateOf<SupportTicket?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Customer & Partner Support Helpdesk",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        items(tickets) { ticket ->
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${ticket.ticketNo} • ${ticket.userRole}", fontSize = 12.sp, color = FoodHubOrange, fontWeight = FontWeight.Bold)
                        Surface(
                            color = if (ticket.status == "RESOLVED") StatusGreenBg else StatusRedBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(ticket.status, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (ticket.status == "RESOLVED") StatusGreen else StatusRed, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(ticket.issueSubject, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(ticket.description, fontSize = 12.sp, color = Color(0xFFCBD5E1))

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "From: ${ticket.userName} (${ticket.userPhone})",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )

                        if (ticket.status != "RESOLVED") {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { selectedTicketForResolve = ticket },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Resolve Ticket", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedTicketForResolve != null) {
        val t = selectedTicketForResolve!!
        var notes by remember { mutableStateOf("Contacted user and resolved issue.") }

        AlertDialog(
            onDismissRequest = { selectedTicketForResolve = null },
            title = { Text("Resolve Ticket #${t.ticketNo}", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Admin Resolution Notes") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resolveTicket(t.id, notes)
                        selectedTicketForResolve = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                ) {
                    Text("Save & Resolve")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTicketForResolve = null }) { Text("Cancel", color = Color.Gray) }
            },
            containerColor = Color(0xFF282C37)
        )
    }
}
