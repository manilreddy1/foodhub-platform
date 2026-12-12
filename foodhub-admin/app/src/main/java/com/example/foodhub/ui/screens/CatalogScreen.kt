package com.example.foodhub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
fun CatalogScreen(viewModel: AdminViewModel) {
    val categories by viewModel.categories.collectAsState()
    val cityZones by viewModel.cityZones.collectAsState()

    var showAddCatDialog by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }

    var showAddZoneDialog by remember { mutableStateOf(false) }
    var newCity by remember { mutableStateOf("Bangalore") }
    var newZone by remember { mutableStateOf("Koragala Sector 4") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Food Categories Catalogue",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { showAddCatDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Category", fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        items(categories) { cat ->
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
                    Column {
                        Text(cat.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        Text("${cat.itemCount} Items associated", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                    Text("Active", color = StatusGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cities & Operating Zones",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { showAddZoneDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusBlue),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Zone", fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        items(cityZones) { zone ->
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
                    Column {
                        Text("${zone.cityName} • ${zone.zoneName}", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        Text("${zone.activeRestaurantsCount} Restaurants | ${zone.activePartnersCount} Drivers", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    }
                    Text("Operational", color = StatusGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddCatDialog) {
        AlertDialog(
            onDismissRequest = { showAddCatDialog = false },
            title = { Text("Add Food Category", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text("Category Name (e.g. Desserts)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            viewModel.addCategory(newCatName, "fastfood")
                            newCatName = ""
                        }
                        showAddCatDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCatDialog = false }) { Text("Cancel", color = Color.Gray) }
            },
            containerColor = Color(0xFF282C37)
        )
    }

    if (showAddZoneDialog) {
        AlertDialog(
            onDismissRequest = { showAddZoneDialog = false },
            title = { Text("Add Operating Zone", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newCity, onValueChange = { newCity = it }, label = { Text("City Name") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = StatusBlue, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    OutlinedTextField(value = newZone, onValueChange = { newZone = it }, label = { Text("Zone Name") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = StatusBlue, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addCityZone(newCity, newZone)
                        showAddZoneDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusBlue)
                ) {
                    Text("Save Zone")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddZoneDialog = false }) { Text("Cancel", color = Color.Gray) }
            },
            containerColor = Color(0xFF282C37)
        )
    }
}
