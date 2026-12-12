package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EarningsScreen
import com.example.ui.screens.EmergencySosDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.KycScreen
import com.example.ui.screens.PerformanceScreen
import com.example.ui.theme.FoodHubGreen
import com.example.ui.theme.FoodHubOrange
import com.example.ui.theme.FoodHubPartnerTheme
import com.example.ui.viewmodel.PartnerViewModel

class MainActivity : ComponentActivity() {

    private val partnerViewModel: PartnerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodHubPartnerTheme {
                MainApp(viewModel = partnerViewModel)
            }
        }
    }
}

sealed class NavItem(val route: String, val title: String, val icon: ImageVector) {
    object Orders : NavItem("orders", "Orders", Icons.Default.TwoWheeler)
    object Earnings : NavItem("earnings", "Earnings", Icons.Default.AccountBalanceWallet)
    object History : NavItem("history", "History", Icons.Default.History)
    object Performance : NavItem("performance", "Performance", Icons.Default.Star)
    object Kyc : NavItem("kyc", "KYC & Bank", Icons.Default.Badge)
}

@Composable
fun MainApp(viewModel: PartnerViewModel) {
    val context = LocalContext.current
    val isAuthenticated by viewModel.isAuthenticated.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val showSos by viewModel.showSosDialog.collectAsState()
    val userMessage by viewModel.userMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.any { it }
        if (granted) {
            viewModel.startRealLocationUpdates()
        }
    }

    LaunchedEffect(Unit) {
        com.example.util.NotificationHelper.createNotificationChannel(context)
        
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
                val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                intent.data = android.net.Uri.parse("package:${context.packageName}")
                context.startActivity(intent)
            }
        }
    }

    LaunchedEffect(userMessage) {
        userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    if (!isAuthenticated) {
        AuthScreen(
            viewModel = viewModel,
            onLoginSuccess = { phone, name ->
                // Authenticated state handled directly by PartnerViewModel
            }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = com.example.ui.theme.BentoCardDark,
                    contentColor = com.example.ui.theme.BentoTextWhite
                ) {
                    val navItems = listOf(
                        NavItem.Orders,
                        NavItem.Earnings,
                        NavItem.History,
                        NavItem.Performance,
                        NavItem.Kyc
                    )

                    navItems.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = {
                                Text(
                                    text = item.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 10.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = com.example.ui.theme.BentoPurpleDark,
                                selectedTextColor = com.example.ui.theme.BentoPurpleAccent,
                                indicatorColor = com.example.ui.theme.BentoPurpleAccent,
                                unselectedIconColor = com.example.ui.theme.BentoTextMuted,
                                unselectedTextColor = com.example.ui.theme.BentoTextMuted
                            ),
                            modifier = Modifier.testTag("nav_item_${item.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (selectedTab) {
                    0 -> DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToKyc = { selectedTab = 4 }
                    )
                    1 -> EarningsScreen(viewModel = viewModel)
                    2 -> HistoryScreen(viewModel = viewModel)
                    3 -> PerformanceScreen(viewModel = viewModel)
                    4 -> KycScreen(
                        viewModel = viewModel,
                        onKycComplete = { selectedTab = 0 }
                    )
                }

                if (showSos) {
                    EmergencySosDialog(
                        onDismiss = { viewModel.toggleSosDialog(false) },
                        onTriggerSos = { viewModel.triggerEmergencyAlert() }
                    )
                }
            }
        }
    }
}
