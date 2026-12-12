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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromotionsScreen(viewModel: AdminViewModel) {
    val coupons by viewModel.coupons.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var newCode by remember { mutableStateOf("SWIGGY50") }
    var newDiscountText by remember { mutableStateOf("50") }
    var newMaxDiscountText by remember { mutableStateOf("150") }
    var newMinOrderText by remember { mutableStateOf("399") }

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
                    text = "Promotions & Discounts",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                    modifier = Modifier.testTag("create_coupon_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Create Coupon", maxLines = 1)
                }
            }
        }

        items(coupons) { coupon ->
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
                        Surface(
                            color = FoodHubOrange.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = coupon.code,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = FoodHubOrange,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Switch(
                            checked = coupon.isActive,
                            onCheckedChange = { viewModel.toggleCoupon(coupon.id, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = FoodHubOrange)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "${coupon.discountPercent}% OFF up to ₹${coupon.maxDiscount} on orders above ₹${coupon.minOrderValue}",
                        fontSize = 13.sp,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Used ${coupon.usageCount} times • Valid until ${coupon.validUntil}",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Discount Promo Code", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newCode, onValueChange = { newCode = it }, label = { Text("Coupon Code") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    OutlinedTextField(value = newDiscountText, onValueChange = { newDiscountText = it }, label = { Text("Discount %") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    OutlinedTextField(value = newMaxDiscountText, onValueChange = { newMaxDiscountText = it }, label = { Text("Max Discount Cap (₹)") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    OutlinedTextField(value = newMinOrderText, onValueChange = { newMinOrderText = it }, label = { Text("Min Order Value (₹)") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodHubOrange, focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createCoupon(
                            code = newCode,
                            discount = newDiscountText.toDoubleOrNull() ?: 20.0,
                            maxDiscount = newMaxDiscountText.toDoubleOrNull() ?: 100.0,
                            minOrder = newMinOrderText.toDoubleOrNull() ?: 299.0
                        )
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange)
                ) {
                    Text("Publish Coupon")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = Color(0xFF282C37)
        )
    }
}
