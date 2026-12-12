package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.FirestoreRepository
import com.example.ui.theme.FoodHubError
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.FoodHubSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainPartnerContainerScreen(
    repository: FirestoreRepository
) {
    val restaurant by repository.currentRestaurant.collectAsState()
    val orders by repository.orders.collectAsState()
    val newOrdersCount = remember(orders) { orders.count { it.status == "PLACED" } }

    var selectedTab by remember { mutableIntStateOf(0) }

    if (restaurant == null) {
        // Show Registration
        RegistrationScreen(
            repository = repository,
            onRegistrationSubmitted = {
                // Navigation handles automatically via state flow
            }
        )
    } else if (!restaurant!!.isApproved) {
        // Show Approval Pending
        ApprovalPendingScreen(
            restaurant = restaurant!!,
            repository = repository,
            onApproved = {
                // State updates to APPROVED via repository
            }
        )
    } else {
        // Main Approved Dashboard
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = restaurant?.name ?: "FoodHub Partner",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        val isOnline = restaurant?.isOnline ?: true
                        Box(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) FoodHubSecondary.copy(alpha = 0.2f) else FoodHubError.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isOnline) "ONLINE" else "OFFLINE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOnline) FoodHubSecondary else FoodHubError
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = FoodHubPrimary
                ) {
                    // 0. Orders
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {
                            if (newOrdersCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = FoodHubError, contentColor = Color.White) {
                                            Text("$newOrdersCount")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.ShoppingBag, contentDescription = "Orders")
                                }
                            } else {
                                Icon(Icons.Default.ShoppingBag, contentDescription = "Orders")
                            }
                        },
                        label = { Text("Orders", fontSize = 10.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FoodHubPrimary,
                            selectedTextColor = FoodHubPrimary,
                            indicatorColor = FoodHubPrimary.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_orders")
                    )

                    // 1. Menu
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.RestaurantMenu, contentDescription = "Menu") },
                        label = { Text("Menu", fontSize = 10.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FoodHubPrimary,
                            selectedTextColor = FoodHubPrimary,
                            indicatorColor = FoodHubPrimary.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_menu")
                    )

                    // 2. Analytics
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Analytics, contentDescription = "Analytics") },
                        label = { Text("Analytics", fontSize = 10.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FoodHubPrimary,
                            selectedTextColor = FoodHubPrimary,
                            indicatorColor = FoodHubPrimary.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_analytics")
                    )

                    // 3. Profile
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Profile") },
                        label = { Text("Profile", fontSize = 10.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FoodHubPrimary,
                            selectedTextColor = FoodHubPrimary,
                            indicatorColor = FoodHubPrimary.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_profile")
                    )

                    // 4. Payouts & Support
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.Payments, contentDescription = "Payouts") },
                        label = { Text("Payouts", fontSize = 10.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FoodHubPrimary,
                            selectedTextColor = FoodHubPrimary,
                            indicatorColor = FoodHubPrimary.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.testTag("nav_tab_payouts")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> OrdersTabScreen(repository = repository, restaurant = restaurant)
                    1 -> MenuTabScreen(repository = repository)
                    2 -> AnalyticsTabScreen(repository = repository)
                    3 -> ProfileTabScreen(repository = repository, restaurant = restaurant)
                    4 -> PayoutsAndSupportTabScreen(repository = repository)
                }
            }
        }
    }
}
