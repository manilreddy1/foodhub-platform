package com.example.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FoodHubRed

@Composable
fun EmergencySosDialog(
    onDismiss: () -> Unit,
    onTriggerSos: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = FoodHubRed
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("EMERGENCY SOS ALERT", color = FoodHubRed, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "Pressing 'DISPATCH SOS' will send your current GPS coordinates, profile ID, and live trip status to the FoodHub Safety Operations Team and local authorities immediately.",
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("Helplines:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("• National Emergency Hotline: 112", fontSize = 13.sp)
                Text("• FoodHub 24/7 Fleet Safety: 1800-420-9900", fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = onTriggerSos,
                colors = ButtonDefaults.buttonColors(containerColor = FoodHubRed),
                modifier = Modifier.testTag("confirm_sos_button")
            ) {
                Text("DISPATCH SOS ALERT NOW", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
