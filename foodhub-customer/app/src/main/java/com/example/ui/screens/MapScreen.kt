package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocationManager
import com.example.model.Address
import com.example.ui.components.InteractiveMapView
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.VegGreen
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    deliveryPartnerName: String = "Suresh Kumar",
    deliveryPartnerLat: Double = 12.9780,
    deliveryPartnerLng: Double = 77.6010,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val locationManager = remember { LocationManager(context) }

    var userAddress by remember {
        mutableStateOf(
            Address(
                label = "Current Location",
                fullAddress = "Fetching GPS Location...",
                landmark = "GPS Active",
                latitude = 12.9716,
                longitude = 77.5946
            )
        )
    }

    var hasPermission by remember { mutableStateOf(locationManager.hasLocationPermission()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermission = granted
        if (granted) {
            coroutineScope.launch {
                userAddress = locationManager.getCurrentGpsLocation()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            userAddress = locationManager.getCurrentGpsLocation()
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(userAddress.latitude, userAddress.longitude), 15f)
    }

    LaunchedEffect(userAddress) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(
            LatLng(userAddress.latitude, userAddress.longitude),
            15f
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Live GPS Map Tracker", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(userAddress.fullAddress, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                userAddress = locationManager.getCurrentGpsLocation()
                            }
                        }
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Refresh GPS", tint = FoodHubPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Google Map View SDK Composable with fallback interactive custom map
            var mapLoaded by remember { mutableStateOf(false) }

            var useCanvasMap by remember { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxSize()) {
                if (!useCanvasMap) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(isMyLocationEnabled = hasPermission),
                        uiSettings = MapUiSettings(myLocationButtonEnabled = true, zoomControlsEnabled = false),
                        onMapLoaded = { mapLoaded = true }
                    ) {
                        // User GPS Location Marker
                        Marker(
                            state = MarkerState(position = LatLng(userAddress.latitude, userAddress.longitude)),
                            title = "Your Location",
                            snippet = userAddress.label
                        )

                        // Delivery Partner Live Marker
                        Marker(
                            state = MarkerState(position = LatLng(deliveryPartnerLat, deliveryPartnerLng)),
                            title = deliveryPartnerName,
                            snippet = "Delivery Executive (Live Coordinates)"
                        )
                    }
                } else {
                    InteractiveMapView(
                        restaurantName = "Spice Junction",
                        restaurantLat = 12.9716,
                        restaurantLng = 77.5946,
                        partnerName = deliveryPartnerName,
                        partnerLat = deliveryPartnerLat,
                        partnerLng = deliveryPartnerLng,
                        userLat = userAddress.latitude,
                        userLng = userAddress.longitude,
                        userAddressLabel = userAddress.label,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Map View Switcher Button
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !useCanvasMap,
                            onClick = { useCanvasMap = false },
                            label = { Text("Google Map", fontSize = 11.sp) },
                            shape = RoundedCornerShape(16.dp),
                            border = null
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        FilterChip(
                            selected = useCanvasMap,
                            onClick = { useCanvasMap = true },
                            label = { Text("Radar Canvas", fontSize = 11.sp) },
                            shape = RoundedCornerShape(16.dp),
                            border = null
                        )
                    }
                }
            }

            // Location Permission Request Banner if not granted
            AnimatedVisibility(
                visible = !hasPermission,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocationOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Location permission required for live GPS tracking",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
                        ) {
                            Text("Grant", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Bottom Floating Card for Live Coordinates Status
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xEE1E2430))
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(VegGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LIVE GPS COORDINATES",
                                color = VegGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Partner: %.4f, %.4f".format(deliveryPartnerLat, deliveryPartnerLng),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "User: %.4f, %.4f".format(userAddress.latitude, userAddress.longitude),
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                userAddress = locationManager.getCurrentGpsLocation()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Re-align GPS")
                    }
                }
            }
        }
    }
}
}
