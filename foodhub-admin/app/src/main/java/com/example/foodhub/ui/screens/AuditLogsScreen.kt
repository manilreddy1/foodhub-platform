package com.example.foodhub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@Composable
fun AuditLogsScreen(viewModel: AdminViewModel) {
    val auditLogs by viewModel.auditLogs.collectAsState()
    val systemHealth by viewModel.systemHealth.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "System Health & Security Audit Logs",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        // System Monitoring Gauges
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Cloud Function & Database Telemetry",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TelemetryMetric("Functions Latency", "${systemHealth.cloudFunctionsLatencyMs} ms", Icons.Default.Speed)
                            }
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TelemetryMetric("Reads/sec", "${systemHealth.firestoreReadsPerSec}", Icons.Default.Storage)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TelemetryMetric("Live Sockets", "${systemHealth.activeConnections}", Icons.Default.Cloud)
                            }
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                TelemetryMetric("Uptime", "${systemHealth.uptimePercent}%", Icons.Default.Storage)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Admin Action Audit Trail",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        items(auditLogs) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = AdminSurfaceDark),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.action, fontWeight = FontWeight.Bold, color = FoodHubOrange, fontSize = 13.sp)
                        Text(log.target, fontSize = 12.sp, color = Color.White)
                        Text("By: ${log.adminEmail} • IP: ${log.ipAddress}", fontSize = 10.sp, color = Color(0xFF94A3B8))
                    }
                    Text(log.timestamp, fontSize = 11.sp, color = Color(0xFF64748B))
                }
            }
        }
    }
}
