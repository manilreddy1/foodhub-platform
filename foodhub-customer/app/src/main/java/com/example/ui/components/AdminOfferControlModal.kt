package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.OfferBanner
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.VegGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOfferControlModal(
    allBanners: List<OfferBanner>,
    onSaveBanner: (OfferBanner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showCreateForm by remember { mutableStateOf(false) }
    var editingBannerId by remember { mutableStateOf<String?>(null) }

    var titleInput by remember { mutableStateOf("") }
    var subtitleInput by remember { mutableStateOf("") }
    var couponCodeInput by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf("#FF6D00") }
    var isActiveInput by remember { mutableStateOf(true) }

    val colorOptions = listOf(
        "#FF6D00" to "Orange",
        "#2E7D32" to "Green",
        "#1565C0" to "Blue",
        "#6A1B9A" to "Purple",
        "#C62828" to "Red"
    )

    fun resetForm() {
        editingBannerId = null
        titleInput = ""
        subtitleInput = ""
        couponCodeInput = ""
        selectedColorHex = "#FF6D00"
        isActiveInput = true
        showCreateForm = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = FoodHubPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Admin Offer Zone Manager",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "Control & Publish Offer Zone Banners",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 12.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "💡 Note: If all offer banners are deleted or deactivated, the Offer Zone section is automatically hidden from the app.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    if (!showCreateForm) {
                        item {
                            Button(
                                onClick = {
                                    resetForm()
                                    showCreateForm = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create New Offer Banner", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = if (editingBannerId != null) "Edit Offer Banner" else "New Offer Banner",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = titleInput,
                                        onValueChange = { titleInput = it },
                                        label = { Text("Banner Title (e.g., 50% OFF)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = subtitleInput,
                                        onValueChange = { subtitleInput = it },
                                        label = { Text("Subtitle / Description") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = couponCodeInput,
                                        onValueChange = { couponCodeInput = it },
                                        label = { Text("Coupon Code (Optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(text = "Banner Theme Color:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(colorOptions) { (hex, label) ->
                                            val color = try {
                                                Color(android.graphics.Color.parseColor(hex))
                                            } catch (e: Exception) {
                                                FoodHubPrimary
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                                    .border(
                                                        width = if (selectedColorHex == hex) 3.dp else 0.dp,
                                                        color = if (selectedColorHex == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { selectedColorHex = hex }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "Active & Visible to Users:", fontWeight = FontWeight.SemiBold)
                                        Switch(
                                            checked = isActiveInput,
                                            onCheckedChange = { isActiveInput = it }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { resetForm() }) {
                                            Text("Cancel")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                if (titleInput.isNotBlank()) {
                                                    val banner = OfferBanner(
                                                        id = editingBannerId ?: java.util.UUID.randomUUID().toString(),
                                                        title = titleInput,
                                                        subtitle = subtitleInput,
                                                        couponCode = couponCodeInput,
                                                        colorHex = selectedColorHex,
                                                        isActive = isActiveInput
                                                    )
                                                    onSaveBanner(banner)
                                                    resetForm()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                            enabled = titleInput.isNotBlank()
                                        ) {
                                            Text(if (editingBannerId != null) "Update Banner" else "Publish Banner")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "EXISTING OFFER BANNERS (${allBanners.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (allBanners.isEmpty()) {
                        item {
                            Text(
                                text = "No offer banners published yet. The offer zone is currently hidden.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(allBanners) { banner ->
                            val bannerColor = try {
                                Color(android.graphics.Color.parseColor(banner.colorHex))
                            } catch (e: Exception) {
                                FoodHubPrimary
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(bannerColor)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = banner.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                color = if (banner.isActive) VegGreen.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = if (banner.isActive) "ACTIVE" else "INACTIVE",
                                                    color = if (banner.isActive) VegGreen else Color.Gray,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (banner.subtitle.isNotBlank()) {
                                            Text(
                                                text = banner.subtitle,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (banner.couponCode.isNotBlank()) {
                                            Text(
                                                text = "Code: ${banner.couponCode}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FoodHubPrimary
                                            )
                                        }
                                    }

                                    // Active Switch Quick Toggle
                                    Switch(
                                        checked = banner.isActive,
                                        onCheckedChange = { newActive ->
                                            onSaveBanner(banner.copy(isActive = newActive))
                                        }
                                    )

                                    IconButton(
                                        onClick = {
                                            editingBannerId = banner.id
                                            titleInput = banner.title
                                            subtitleInput = banner.subtitle
                                            couponCodeInput = banner.couponCode
                                            selectedColorHex = banner.colorHex
                                            isActiveInput = banner.isActive
                                            showCreateForm = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    IconButton(
                                        onClick = { onDeleteBanner(banner.id) }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
