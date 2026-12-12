package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Address
import com.example.model.Coupon
import com.example.ui.components.FoodHubTopBar
import com.example.ui.components.VegNonVegBadge
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.VegGreen
import com.example.viewmodel.CartViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    viewModel: CartViewModel,
    currentAddress: Address,
    customerName: String,
    customerPhone: String,
    isGuestUser: Boolean = false,
    onRequireLogin: () -> Unit = {},
    onOrderPlaced: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val cartItems by viewModel.cartManager.cartItems.collectAsState()
    val activeRestaurant by viewModel.cartManager.activeRestaurant.collectAsState()
    val appliedCoupon by viewModel.cartManager.appliedCoupon.collectAsState()
    val paymentMethod by viewModel.paymentMethod.collectAsState()
    val availableCoupons by viewModel.availableCoupons.collectAsState()
    val isPlacingOrder by viewModel.isPlacingOrder.collectAsState()

    var showCouponSheet by remember { mutableStateOf(false) }
    var showPaymentModal by remember { mutableStateOf(false) }
    var showLoginPromptModal by remember { mutableStateOf(false) }

    val subtotal = remember(cartItems) { viewModel.cartManager.getSubtotal() }
    val deliveryFee = remember(activeRestaurant) { viewModel.cartManager.getDeliveryFee() }
    val tax = remember(cartItems) { viewModel.cartManager.getTaxes() }
    val discount = remember(cartItems, appliedCoupon) { viewModel.cartManager.getDiscountAmount() }
    val total = remember(cartItems, activeRestaurant, appliedCoupon) { viewModel.cartManager.getTotalAmount() }

    Scaffold(
        topBar = {
            FoodHubTopBar(
                title = activeRestaurant?.name ?: "Your Food Cart",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 650.dp)
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "₹${total.toInt()}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    color = FoodHubPrimary
                                )
                                Text(
                                    text = "VIEW DETAILED BILL",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    if (isGuestUser) {
                                        showLoginPromptModal = true
                                    } else {
                                        showPaymentModal = true
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                                modifier = Modifier
                                    .height(50.dp)
                                    .width(180.dp),
                                enabled = !isPlacingOrder
                            ) {
                                if (isPlacingOrder) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                                } else {
                                    Text(
                                        text = "Pay & Place Order",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.RemoveShoppingCart,
                        contentDescription = "Empty Cart",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Your Cart is Empty",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Explore restaurants and add delicious dishes!",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onBackClick,
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
                    ) {
                        Text("Browse Restaurants")
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 650.dp)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                // Delivery Address Header Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Address",
                                tint = FoodHubPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Delivering to ${currentAddress.label}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = currentAddress.fullAddress,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Cart Items Section Header
                item {
                    Text(
                        text = "ITEM(S) ADDED",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                // List of Cart Items
                items(cartItems) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VegNonVegBadge(isVeg = item.menuItem.isVeg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = item.menuItem.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    if (item.selectedCustomizations.isNotEmpty()) {
                                        Text(
                                            text = item.selectedCustomizations.joinToString(", ") { it.name },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "₹${item.totalPrice.toInt()}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = FoodHubPrimary
                                    )
                                }
                            }

                            // Quantity Increment / Decrement
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, VegGreen)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.cartManager.updateQuantity(item.id, -1) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Text("-", fontWeight = FontWeight.Bold, color = VegGreen)
                                    }
                                    Text(
                                        text = item.quantity.toString(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                    IconButton(
                                        onClick = { viewModel.cartManager.updateQuantity(item.id, 1) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Text("+", fontWeight = FontWeight.Bold, color = VegGreen)
                                    }
                                }
                            }
                        }
                    }
                }

                // Coupon Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .clickable { showCouponSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ConfirmationNumber,
                                    contentDescription = "Coupon",
                                    tint = FoodHubPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (appliedCoupon != null) "COUPON APPLIED: ${appliedCoupon?.code}" else "Apply Coupon Code",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (appliedCoupon != null) VegGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (appliedCoupon != null) {
                                        Text(
                                            text = "Saved ₹${discount.toInt()} on this order!",
                                            fontSize = 11.sp,
                                            color = VegGreen
                                        )
                                    }
                                }
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null)
                        }
                    }
                }

                // Payment Method Selector Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "SELECT PAYMENT METHOD",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val options = listOf(
                                "Online Payment (UPI/Card)",
                                "Cash on Delivery (COD)"
                            )

                            options.forEach { opt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setPaymentMethod(opt) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = paymentMethod == opt,
                                        onClick = { viewModel.setPaymentMethod(opt) }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = opt, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }

                // Bill Details Breakdown Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "BILL DETAILS",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            BillRow(label = "Item Subtotal", amount = subtotal)
                            BillRow(label = "Delivery Fee", amount = deliveryFee)
                            BillRow(label = "Gourmet GST & Taxes (5%)", amount = tax)

                            if (discount > 0) {
                                BillRow(label = "Coupon Discount", amount = -discount, isDiscount = true)
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "To Pay",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "₹${total.toInt()}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = FoodHubPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        // Coupon Selection BottomSheet
        if (showCouponSheet) {
            ModalBottomSheet(
                onDismissRequest = { showCouponSheet = false }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Available Coupons",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    availableCoupons.forEach { c ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable {
                                    viewModel.cartManager.applyCoupon(c)
                                    showCouponSheet = false
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = c.code,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = FoodHubPrimary
                                    )
                                    Text(
                                        text = "APPLY",
                                        fontWeight = FontWeight.Bold,
                                        color = VegGreen
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = c.description, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (showPaymentModal) {
            com.example.ui.components.PaymentVerificationModal(
                totalAmount = total,
                paymentMethod = paymentMethod,
                onPaymentConfirmed = {
                    showPaymentModal = false
                    viewModel.placeOrder(
                        deliveryAddress = currentAddress,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        onSuccess = onOrderPlaced
                    )
                },
                onDismiss = { showPaymentModal = false }
            )
        }

        if (showLoginPromptModal) {
            AlertDialog(
                onDismissRequest = { showLoginPromptModal = false },
                icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = FoodHubPrimary, modifier = Modifier.size(36.dp)) },
                title = { Text("Account Login Required", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                text = {
                    Text(
                        text = "To place your order, confirm your delivery address, and receive live order updates, please sign in or create a FoodHub account.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showLoginPromptModal = false
                            onRequireLogin()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Sign In / Register", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLoginPromptModal = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun BillRow(label: String, amount: Double, isDiscount: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (isDiscount) "-₹${(-amount).toInt()}" else "₹${amount.toInt()}",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDiscount) VegGreen else MaterialTheme.colorScheme.onSurface
        )
    }
}
