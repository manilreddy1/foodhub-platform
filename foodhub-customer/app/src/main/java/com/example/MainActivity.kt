package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.FirebaseService
import com.example.data.LocalCartManager
import com.example.model.Restaurant
import com.example.ui.screens.*
import com.example.ui.theme.FoodHubTheme
import com.example.viewmodel.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val firebaseService = FirebaseService(applicationContext)
        val localCartManager = LocalCartManager()

        setContent {
            val profileViewModel = remember { ProfileViewModel(firebaseService) }
            val isDarkMode by profileViewModel.isDarkMode.collectAsState()

            FoodHubTheme(darkTheme = isDarkMode) {
                FoodHubApp(
                    firebaseService = firebaseService,
                    localCartManager = localCartManager,
                    profileViewModel = profileViewModel
                )
            }
        }
    }
}

@Composable
fun FoodHubApp(
    firebaseService: FirebaseService,
    localCartManager: LocalCartManager,
    profileViewModel: ProfileViewModel
) {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current

    val authViewModel = remember { AuthViewModel(firebaseService) }
    val homeViewModel = remember { HomeViewModel(firebaseService, context) }
    val restaurantViewModel = remember { RestaurantViewModel(firebaseService) }
    val cartViewModel = remember { CartViewModel(localCartManager, firebaseService) }
    val orderTrackingViewModel = remember { OrderTrackingViewModel(firebaseService) }

    val userProfile by authViewModel.userProfile.collectAsState()
    val currentAddress by homeViewModel.currentAddress.collectAsState()
    val cartItems by localCartManager.cartItems.collectAsState()
    var activeDetailRestaurant by remember { mutableStateOf<Restaurant?>(null) }

    val savedSessionUid = remember { firebaseService.getSavedSessionUid() }
    val startDestination = if (!savedSessionUid.isNullOrBlank()) "home" else "auth"

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("auth") {
            AuthScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate("home") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        composable("home") {
            HomeScreen(
                viewModel = homeViewModel,
                onRestaurantClick = { rest ->
                    activeDetailRestaurant = rest
                    navController.navigate("restaurant_detail")
                },
                onSearchClick = { navController.navigate("search") },
                onProfileClick = { navController.navigate("profile") },
                onCartClick = { navController.navigate("cart") },
                cartItemCount = cartItems.sumOf { it.quantity }
            )
        }

        composable("search") {
            SearchScreen(
                viewModel = homeViewModel,
                onRestaurantClick = { rest ->
                    activeDetailRestaurant = rest
                    navController.navigate("restaurant_detail")
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable("restaurant_detail") {
            activeDetailRestaurant?.let { rest ->
                RestaurantDetailScreen(
                    restaurant = rest,
                    viewModel = restaurantViewModel,
                    cartItemCount = cartItems.sumOf { it.quantity },
                    cartTotalPrice = localCartManager.getTotalAmount(),
                    onAddToCart = { restaurant, item, customizations ->
                        localCartManager.addItem(restaurant, item, customizations)
                    },
                    onViewCartClick = { navController.navigate("cart") },
                    onBackClick = { navController.popBackStack() }
                )
            } ?: LaunchedEffect(Unit) { navController.popBackStack() }
        }

        composable("cart") {
            CartScreen(
                viewModel = cartViewModel,
                currentAddress = currentAddress,
                customerName = userProfile?.name ?: "FoodHub Member",
                customerPhone = userProfile?.phone ?: "",
                isGuestUser = userProfile == null,
                onRequireLogin = { navController.navigate("auth") },
                onOrderPlaced = { orderId ->
                    navController.navigate("order_tracking/$orderId") {
                        popUpTo("home")
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = "order_tracking/{orderId}",
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
            OrderTrackingScreen(
                orderId = orderId,
                viewModel = orderTrackingViewModel,
                onBackClick = { navController.navigate("home") }
            )
        }

        composable("order_history") {
            OrderHistoryScreen(
                viewModel = profileViewModel,
                onTrackOrderClick = { orderId ->
                    navController.navigate("order_tracking/$orderId")
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable("profile") {
            ProfileScreen(
                authViewModel = authViewModel,
                profileViewModel = profileViewModel,
                onNavigateToOrders = { navController.navigate("order_history") },
                onNavigateToAuth = { navController.navigate("auth") },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable("map_screen") {
            val currentOrder by orderTrackingViewModel.order.collectAsState()
            MapScreen(
                deliveryPartnerName = currentOrder?.deliveryPartnerName ?: "Suresh Kumar",
                deliveryPartnerLat = currentOrder?.deliveryPartnerLat ?: 12.9780,
                deliveryPartnerLng = currentOrder?.deliveryPartnerLng ?: 77.6010,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
