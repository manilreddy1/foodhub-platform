package com.example.foodhub.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodhub.ui.viewmodel.AdminTab
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNavigationContainer(
    viewModel: AdminViewModel,
    onLogout: () -> Unit
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val pendingApprovals by viewModel.pendingApprovalsCount.collectAsState()
    val isWorkspaceLocked by viewModel.isWorkspaceLocked.collectAsState()
    val mandatory2FAEnabled by viewModel.mandatory2FAEnabled.collectAsState()

    var showRoleMenu by remember { mutableStateOf(false) }
    var enteredUnlockPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val tabs = AdminTab.values()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FoodHubOrange),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fastfood,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = "FoodHub Admin",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(10.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = if (mandatory2FAEnabled) "2FA • TLS" else "Secured DB",
                                        fontSize = 9.sp,
                                        color = StatusGreen,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.lockWorkspace() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock Workspace", tint = StatusAmber, modifier = Modifier.size(18.dp))
                        }

                        Box {
                            Surface(
                                color = Color(0xFF282C37),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showRoleMenu = true }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = FoodHubOrange,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    val shortRole = when (currentUser.role) {
                                        "SUPER_ADMIN" -> "SUPER"
                                        "OPS_ADMIN" -> "OPS"
                                        "FINANCE_LEAD" -> "FINANCE"
                                        "SUPPORT_LEAD" -> "SUPPORT"
                                        else -> currentUser.role
                                    }
                                    Text(
                                        text = shortRole,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FoodHubOrange
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showRoleMenu,
                                onDismissRequest = { showRoleMenu = false },
                                modifier = Modifier.background(Color(0xFF282C37))
                            ) {
                                listOf("SUPER_ADMIN", "OPS_ADMIN", "FINANCE_LEAD", "SUPPORT_LEAD").forEach { roleOption ->
                                    DropdownMenuItem(
                                        text = { Text(roleOption, color = Color.White, fontSize = 12.sp) },
                                        onClick = {
                                            viewModel.switchRole(roleOption)
                                            showRoleMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Log Out", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AdminNavyDark)
                )
            },
            bottomBar = {
                LiquidGlassDockNavBar(
                    tabs = tabs,
                    currentTab = currentTab,
                    pendingApprovals = pendingApprovals,
                    onTabSelected = { viewModel.setTab(it) }
                )
            },
            containerColor = AdminNavyDark
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (currentTab) {
                    AdminTab.DASHBOARD -> DashboardOverviewScreen(viewModel = viewModel, onNavigateTab = { viewModel.setTab(it) })
                    AdminTab.ORDERS -> OrdersScreen(viewModel = viewModel, onNavigateTab = { viewModel.setTab(it) })
                    AdminTab.LIVE_TRACKING -> LiveTrackingMapScreen(viewModel = viewModel)
                    AdminTab.RESTAURANTS -> RestaurantsScreen(viewModel = viewModel)
                    AdminTab.DELIVERY_PARTNERS -> DeliveryPartnersScreen(viewModel = viewModel)
                    AdminTab.CUSTOMERS -> CustomersScreen(viewModel = viewModel)
                    AdminTab.APPROVALS -> ApprovalsScreen(viewModel = viewModel)
                    AdminTab.FINANCIALS -> FinancialsScreen(viewModel = viewModel)
                    AdminTab.PROMOTIONS -> PromotionsScreen(viewModel = viewModel)
                    AdminTab.OFFER_ZONE -> OfferZoneManagementScreen(viewModel = viewModel)
                    AdminTab.CATALOG -> CatalogScreen(viewModel = viewModel)
                    AdminTab.TICKETS -> SupportTicketsScreen(viewModel = viewModel)
                    AdminTab.NOTIFICATIONS -> NotificationsScreen(viewModel = viewModel)
                    AdminTab.SETTINGS -> PlatformSettingsScreen(viewModel = viewModel)
                    AdminTab.LOGS -> AuditLogsScreen(viewModel = viewModel)
                }
            }
        }

        if (isWorkspaceLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.90f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF232733)),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth(0.9f)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(StatusAmber.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = StatusAmber,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Workspace Locked",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Session active for ${currentUser.email} (${currentUser.role})",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = enteredUnlockPin,
                            onValueChange = {
                                enteredUnlockPin = it
                                pinError = false
                            },
                            label = { Text("Enter 4-Digit Security PIN") },
                            leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null, tint = FoodHubOrange) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_pin_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FoodHubOrange,
                                unfocusedBorderColor = Color(0xFF475569),
                                focusedLabelColor = FoodHubOrange,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Enter your workspace Security PIN configured in Settings",
                                fontSize = 10.sp,
                                color = StatusAmber,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (pinError) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Incorrect Security PIN. Please try again.",
                                fontSize = 12.sp,
                                color = StatusRed,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onLogout,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Sign Out", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                            }

                            Button(
                                onClick = {
                                    val ok = viewModel.unlockWorkspace(enteredUnlockPin)
                                    if (!ok) {
                                        pinError = true
                                    } else {
                                        enteredUnlockPin = ""
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unlock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassDockNavBar(
    tabs: Array<AdminTab>,
    currentTab: AdminTab,
    pendingApprovals: Int,
    onTabSelected: (AdminTab) -> Unit
) {
    Surface(
        color = Color(0xFF141822),
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.15f),
                    Color.Transparent
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_bottom_nav")
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            items(tabs) { tab ->
                val isSelected = currentTab == tab
                val tabIcon = when (tab) {
                    AdminTab.DASHBOARD -> Icons.Default.Dashboard
                    AdminTab.ORDERS -> Icons.Default.ShoppingBag
                    AdminTab.LIVE_TRACKING -> Icons.Default.Map
                    AdminTab.RESTAURANTS -> Icons.Default.Storefront
                    AdminTab.DELIVERY_PARTNERS -> Icons.Default.TwoWheeler
                    AdminTab.CUSTOMERS -> Icons.Default.People
                    AdminTab.APPROVALS -> Icons.Default.Verified
                    AdminTab.FINANCIALS -> Icons.Default.AccountBalanceWallet
                    AdminTab.PROMOTIONS -> Icons.Default.Loyalty
                    AdminTab.OFFER_ZONE -> Icons.Default.LocalOffer
                    AdminTab.CATALOG -> Icons.Default.Category
                    AdminTab.TICKETS -> Icons.Default.SupportAgent
                    AdminTab.NOTIFICATIONS -> Icons.Default.NotificationsActive
                    AdminTab.SETTINGS -> Icons.Default.Settings
                    AdminTab.LOGS -> Icons.Default.Security
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isSelected) {
                                Brush.horizontalGradient(
                                    listOf(
                                        FoodHubOrange,
                                        Color(0xFFEA580C)
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.06f),
                                        Color.White.copy(alpha = 0.02f)
                                    )
                                )
                            }
                        )
                        .clickable { onTabSelected(tab) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tabIcon,
                            contentDescription = tab.title,
                            tint = if (isSelected) Color.White else Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.title,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                            maxLines = 1
                        )

                        if (tab == AdminTab.APPROVALS && pendingApprovals > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color.White else StatusAmber)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "$pendingApprovals",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) FoodHubOrange else Color.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
