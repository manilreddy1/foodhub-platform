package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Address
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.VegGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerModal(
    currentAddress: Address,
    onFetchGpsLocation: () -> Unit,
    onConfirmAddress: (Address) -> Unit,
    onDismiss: () -> Unit
) {
    var labelInput by remember { mutableStateOf(currentAddress.label.ifBlank { "Home" }) }
    var fullAddressInput by remember { mutableStateOf(currentAddress.fullAddress) }
    var landmarkInput by remember { mutableStateOf(currentAddress.landmark) }
    var selectedTag by remember { mutableStateOf("Home") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Delivery Location",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live GPS Detection Button
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onFetchGpsLocation()
                        fullAddressInput = currentAddress.fullAddress
                    },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = FoodHubPrimary.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = "GPS",
                        tint = FoodHubPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Use Current GPS Location",
                            fontWeight = FontWeight.Bold,
                            color = FoodHubPrimary,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Using high-accuracy device location",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = FoodHubPrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            // Map
            Text(
                text = "PICK LOCATION ON MAP",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
            ) {
                OSMDroidMap(
                    modifier = Modifier.fillMaxSize(),
                    initialLat = currentAddress.latitude,
                    initialLng = currentAddress.longitude,
                    onLocationSelected = { lat, lng ->
                        // Usually we'd geocode here, but for now just store coordinates
                        // The user can type the road name in the box below
                    }
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "ADDRESS DETAILS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // House/Flat & Complete Address
            OutlinedTextField(
                value = fullAddressInput,
                onValueChange = { fullAddressInput = it },
                label = { Text("House / Flat / Road Name") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Nearby Landmark
            OutlinedTextField(
                value = landmarkInput,
                onValueChange = { landmarkInput = it },
                label = { Text("Landmark (Optional)") },
                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "SAVE AS TAG",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Home", "Work", "Hotel", "Other").forEach { tag ->
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = {
                            selectedTag = tag
                            labelInput = tag
                        },
                        label = { Text(tag) },
                        leadingIcon = {
                            val icon = when (tag) {
                                "Home" -> Icons.Default.Home
                                "Work" -> Icons.Default.Work
                                "Hotel" -> Icons.Default.Hotel
                                else -> Icons.Default.Place
                            }
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val updated = Address(
                        label = labelInput.ifBlank { "Home" },
                        fullAddress = fullAddressInput,
                        landmark = landmarkInput,
                        latitude = currentAddress.latitude,
                        longitude = currentAddress.longitude,
                        isDefault = true
                    )
                    onConfirmAddress(updated)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
            ) {
                Text(
                    text = "Save Location & Proceed",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
