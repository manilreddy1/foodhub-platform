package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.foodhub.ui.screens.AdminNavigationContainer
import com.example.foodhub.ui.screens.LoginScreen
import com.example.foodhub.ui.viewmodel.AdminViewModel
import com.example.ui.theme.FoodHubAdminTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      FoodHubAdminTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
          val adminViewModel: AdminViewModel = viewModel()
          val isLoggedIn by adminViewModel.isLoggedIn.collectAsState()

          if (!isLoggedIn) {
            LoginScreen(
              viewModel = adminViewModel,
              onLoginSuccess = { email, role ->
                adminViewModel.loginAdmin(email, role)
              }
            )
          } else {
            AdminNavigationContainer(
              viewModel = adminViewModel,
              onLogout = { adminViewModel.logout() }
            )
          }
        }
      }
    }
  }
}

