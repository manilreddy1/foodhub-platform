package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BatteryTrackingMode
import com.example.model.GpsBatteryModeState
import com.example.model.OrderStatus
import com.example.ui.theme.BentoBgDark
import com.example.ui.theme.BentoBorder
import com.example.ui.theme.BentoCardAlt
import com.example.ui.theme.BentoCardDark
import com.example.ui.theme.BentoCardPurple
import com.example.ui.theme.BentoGreen
import com.example.ui.theme.BentoPurpleAccent
import com.example.ui.theme.BentoPurpleDark
import com.example.ui.theme.BentoPurpleLight
import com.example.ui.theme.BentoSosRed
import com.example.ui.theme.BentoTextMuted
import com.example.ui.theme.BentoTextWhite
import com.example.ui.theme.FoodHubGreen
import com.example.ui.theme.FoodHubOrange
import com.example.ui.theme.FoodHubRed
import com.example.ui.viewmodel.PartnerViewModel

@Composable
fun DashboardScreen(
    viewModel: PartnerViewModel,
    onNavigateToKyc: () -> Unit
) {
    val context = LocalContext.current
    val profile by viewModel.partnerProfile.collectAsState()
    val incomingOffer by viewModel.incomingOffer.collectAsState()
    val activeOrder by viewModel.activeOrder.collectAsState()
    val offerCountdown by viewModel.offerCountdown.collectAsState()
    val gpsBatteryState by viewModel.gpsBatteryState.collectAsState()

    var enteredPickupCode by remember { mutableStateOf("") }
    var enteredDeliveryOtp by remember { mutableStateOf("") }

    val makeCall: (String) -> Unit = { phone ->
        try {
            val phoneNum = phone.ifBlank { "+919876543210" }
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phoneNum.replace(" ", "")}"))
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val openMapNavigation: (Double, Double, String) -> Unit = { lat, lng, name ->
        try {
            val gmmIntentUri = Uri.parse("google.navigation:q=$lat,$lng")
            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
            mapIntent.setPackage("com.google.android.apps.maps")
            context.startActivity(mapIntent)
        } catch (e: Exception) {
            val browserUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
            context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
        }
    }

    val statusBgColor by animateColorAsState(
        targetValue = if (profile.isOnline) FoodHubGreen else Color.Gray,
        animationSpec = tween(durationMillis = 400),
        label = "statusBg"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BentoBgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = if (incomingOffer != null) 280.dp else 24.dp)
        ) {
        // 1. Bento Header & Availability Switch
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(BentoPurpleAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_delivery_app_icon),
                            contentDescription = "Partner Avatar",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = profile.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoTextWhite
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = BentoPurpleAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = " ${profile.rating} • ${profile.vehicleDetails.vehicleType} • ID: FH-99281",
                                fontSize = 12.sp,
                                color = BentoTextMuted
                            )
                        }
                    }
                }

                // Online/Offline Toggle Switch Pill
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                    modifier = Modifier.border(1.dp, BentoBorder, RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (profile.isOnline) "ONLINE" else "OFFLINE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusBgColor,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Switch(
                            checked = profile.isOnline,
                            onCheckedChange = { viewModel.toggleAvailability(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BentoPurpleDark,
                                checkedTrackColor = BentoPurpleAccent,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color.Gray
                            ),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("availability_toggle")
                        )
                    }
                }
            }
        }

        // KYC Verification Banner with Camera Upload Prompt
        if (profile.kycDetails.status != com.example.model.KycStatus.VERIFIED) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable { onNavigateToKyc() }
                    .border(1.dp, BentoPurpleAccent, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BentoPurpleDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = BentoPurpleAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Camera Government ID Photo Scan Required",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoTextWhite
                            )
                            Text(
                                text = "Scan Driving License & Govt ID for instant verification",
                                fontSize = 11.sp,
                                color = BentoPurpleAccent
                            )
                        }
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = BentoPurpleAccent)
                }
            }
        }

        // 2. Bento Grid Primary Earnings Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .border(1.dp, BentoBorder, RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoCardDark),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TODAY'S EARNINGS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoPurpleAccent,
                        letterSpacing = 1.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(BentoPurpleDark)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "+12% vs Yesterday",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoPurpleAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "₹${String.format("%.2f", profile.todayEarnings)}",
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }


                }

                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = BentoBorder)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("ORDERS", fontSize = 10.sp, color = BentoTextMuted, letterSpacing = 0.5.sp)
                        Text("${profile.todayTrips}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                    }
                    Divider(
                        modifier = Modifier
                            .height(30.dp)
                            .width(1.dp),
                        color = BentoBorder
                    )
                    Column {
                        Text("INCENTIVE", fontSize = 10.sp, color = BentoTextMuted, letterSpacing = 0.5.sp)
                        Text("₹150.00", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BentoGreen)
                    }
                    Divider(
                        modifier = Modifier
                            .height(30.dp)
                            .width(1.dp),
                        color = BentoBorder
                    )
                    Column {
                        Text("ONLINE HR", fontSize = 10.sp, color = BentoTextMuted, letterSpacing = 0.5.sp)
                        Text("6.5h", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Bento Grid Secondary Cards (2 Columns)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, BentoBorder, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardPurple),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BentoPurpleAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = BentoPurpleDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("${profile.rating}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("CUSTOMER RATING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BentoPurpleAccent, letterSpacing = 0.5.sp)
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, BentoBorder, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardAlt),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BentoPurpleLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("#12", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = BentoBgDark)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("#12", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("CITY LEADERBOARD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BentoPurpleLight, letterSpacing = 0.5.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Hero Banner & Zone Radar Visual (Bento Style)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(1.dp, BentoPurpleAccent.copy(alpha = 0.3f), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoBgDark),
            shape = RoundedCornerShape(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_delivery_hero),
                    contentDescription = "Delivery Map Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = statusBgColor),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (profile.isOnline) "High Demand Zone: ${profile.currentLocationAddress.split(",").firstOrNull() ?: "Current Area"}" else "You are offline. Turn switch ON to get orders.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "📍 ${profile.currentLocationAddress}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "GPS: ${String.format("%.4f", profile.currentLat)}, ${String.format("%.4f", profile.currentLng)}",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    Row(
                        modifier = Modifier.align(Alignment.TopEnd),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.startRealLocationUpdates() },
                            modifier = Modifier
                                .background(BentoCardDark, CircleShape)
                                .size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Refresh GPS Location",
                                tint = BentoPurpleAccent
                            )
                        }

                        // Emergency SOS Button in Bento style
                        IconButton(
                            onClick = { viewModel.toggleSosDialog(true) },
                            modifier = Modifier
                                .background(BentoSosRed, CircleShape)
                                .size(40.dp)
                                .testTag("sos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "SOS Emergency",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4.5 Smart Battery-Efficient GPS Tracking Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(1.dp, BentoBorder, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = BentoCardDark),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (gpsBatteryState.isLowBattery) FoodHubRed.copy(alpha = 0.2f)
                                    else BentoPurpleAccent.copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (gpsBatteryState.isLowBattery) "🪫" else "⚡",
                                fontSize = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "BATTERY-EFFICIENT GPS TRACKING",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoPurpleAccent,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = gpsBatteryState.modeLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BentoTextWhite
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = when (gpsBatteryState.mode) {
                                BatteryTrackingMode.PERFORMANCE -> FoodHubGreen.copy(alpha = 0.15f)
                                BatteryTrackingMode.STATIONARY_SAVER -> BentoPurpleAccent.copy(alpha = 0.15f)
                                BatteryTrackingMode.LOW_BATTERY_SAVER -> FoodHubOrange.copy(alpha = 0.15f)
                                BatteryTrackingMode.CRITICAL_SAVER -> FoodHubRed.copy(alpha = 0.15f)
                                else -> FoodHubGreen.copy(alpha = 0.15f)
                            }
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${gpsBatteryState.batteryPercent}% ${if (gpsBatteryState.isCharging) "⚡" else ""}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (gpsBatteryState.mode) {
                                BatteryTrackingMode.PERFORMANCE -> FoodHubGreen
                                BatteryTrackingMode.STATIONARY_SAVER -> BentoPurpleAccent
                                BatteryTrackingMode.LOW_BATTERY_SAVER -> FoodHubOrange
                                BatteryTrackingMode.CRITICAL_SAVER -> FoodHubRed
                                else -> FoodHubGreen
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("GPS INTERVAL", fontSize = 10.sp, color = BentoTextMuted)
                        Text("${gpsBatteryState.updateIntervalMs / 1000}s updates", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BentoTextWhite)
                    }
                    Divider(modifier = Modifier.height(26.dp).width(1.dp), color = BentoBorder)
                    Column {
                        Text("POWER SAVED", fontSize = 10.sp, color = BentoTextMuted)
                        Text("+${gpsBatteryState.savedBatteryEnergyEstimatePct}% Eco", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FoodHubGreen)
                    }
                    Divider(modifier = Modifier.height(26.dp).width(1.dp), color = BentoBorder)
                    Column {
                        Text("RIDER SPEED", fontSize = 10.sp, color = BentoTextMuted)
                        Text(
                            if (gpsBatteryState.isStationary) "Stationary (0 km/h)" else "${String.format("%.1f", gpsBatteryState.speedKmh)} km/h",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoTextWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Divider(color = BentoBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Quick Mode Control / Simulation Action Row
                Text("ECO GPS SIMULATION & OVERRIDE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BentoTextMuted, letterSpacing = 0.5.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.toggleManualBatterySaver() },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("toggle_battery_saver"),
                        shape = RoundedCornerShape(10.dp),
                        colors = if (gpsBatteryState.isManualSaverEnabled) {
                            ButtonDefaults.outlinedButtonColors(containerColor = BentoPurpleDark)
                        } else ButtonDefaults.outlinedButtonColors()
                    ) {
                        Text(
                            if (gpsBatteryState.isManualSaverEnabled) "Eco: ON" else "Eco: OFF",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoPurpleAccent
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.toggleSimulatedLowBattery() },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("toggle_low_battery"),
                        shape = RoundedCornerShape(10.dp),
                        colors = if (gpsBatteryState.isLowBattery) {
                            ButtonDefaults.outlinedButtonColors(containerColor = FoodHubRed.copy(alpha = 0.2f))
                        } else ButtonDefaults.outlinedButtonColors()
                    ) {
                        Text(
                            if (gpsBatteryState.isLowBattery) "Bat: 14%" else "Low Bat",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (gpsBatteryState.isLowBattery) FoodHubRed else BentoTextWhite
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.toggleSimulatedStationary() },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("toggle_stationary"),
                        shape = RoundedCornerShape(10.dp),
                        colors = if (gpsBatteryState.isStationary) {
                            ButtonDefaults.outlinedButtonColors(containerColor = BentoPurpleDark)
                        } else ButtonDefaults.outlinedButtonColors()
                    ) {
                        Text(
                            if (gpsBatteryState.isStationary) "Stopped" else "Stationary",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoTextWhite
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 5. Active Order Live Execution Flow
        activeOrder?.let { order ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Order Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = FoodHubOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ACTIVE ORDER: ${order.orderNumber}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FoodHubOrange.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = order.status.name.replace("_", " "),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = FoodHubOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Step Tracker
                    when (order.status) {
                        OrderStatus.ACCEPTED, OrderStatus.PLACED, OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP -> {
                            // Step 1: Navigate to Restaurant
                            Column {
                                Text(
                                    text = "Step 1: Navigate to Restaurant",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FoodHubOrange
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(order.restaurantName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text(order.restaurantAddress, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { makeCall(order.restaurantPhone) },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Call", fontSize = 12.sp)
                                            }

                                            OutlinedButton(
                                                onClick = { openMapNavigation(order.restaurantLat, order.restaurantLng, order.restaurantName) },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Navigate", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = { viewModel.markArrivedAtRestaurant() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("arrived_restaurant_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Restaurant, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("I HAVE ARRIVED AT RESTAURANT", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        OrderStatus.AT_RESTAURANT -> {
                            // Step 2: Pickup Confirmation & Pin Code
                            Column {
                                Text(
                                    text = "Step 2: Pickup Confirmation",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FoodHubOrange
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Text("Order Items Checklist:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                order.items.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${item.quantity}x ${item.name}", fontSize = 14.sp)
                                        Text("₹${item.price.toInt()}", fontWeight = FontWeight.Medium)
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Default.Verified, contentDescription = null, tint = FoodHubGreen, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "RESTAURANT POS SYNCED",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = FoodHubGreen
                                                )
                                            }

                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Ask restaurant staff for the 4-digit handover code to confirm dispatch.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = enteredPickupCode,
                                    onValueChange = { if (it.length <= 4) enteredPickupCode = it },
                                    label = { Text("Enter Pickup Code") },
                                    leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null, tint = FoodHubOrange) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pickup_code_input")
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (viewModel.confirmPickupWithCode(enteredPickupCode)) {
                                            enteredPickupCode = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("confirm_pickup_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubGreen),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("CONFIRM ORDER PICKUP", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        OrderStatus.PICKED_UP, OrderStatus.ON_THE_WAY -> {
                            // Step 3: Navigate to Customer
                            Column {
                                Text(
                                    text = "Step 3: On The Way to Customer",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FoodHubOrange
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(order.customerName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text(order.customerAddress, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { makeCall(order.customerPhone) },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Call", fontSize = 12.sp)
                                            }

                                            OutlinedButton(
                                                onClick = { openMapNavigation(order.customerLat, order.customerLng, order.customerName) },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Navigate", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = { viewModel.markArrivedAtCustomer() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("arrived_customer_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubOrange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Directions, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("I HAVE ARRIVED AT DROP LOCATION", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        else -> {}
                    }

                    // OTP Verification Step
                    if (order.status == OrderStatus.ON_THE_WAY || order.status == OrderStatus.PICKED_UP) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(16.dp))

                        Card(
                            colors = CardDefaults.cardColors(containerColor = FoodHubGreen.copy(alpha = 0.08f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Step 4: Customer OTP Verification",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FoodHubGreen
                                    )
                                    Text(
                                        text = "Ask customer for delivery OTP at drop location.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                }
                            }
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = enteredDeliveryOtp,
                            onValueChange = { if (it.length <= 4) enteredDeliveryOtp = it },
                            label = { Text("4-digit Customer OTP") },
                            leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FoodHubGreen) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delivery_otp_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (viewModel.completeDeliveryWithOtp(enteredDeliveryOtp)) {
                                    enteredDeliveryOtp = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("complete_delivery_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = FoodHubGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("VERIFY OTP & COMPLETE DELIVERY", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

        // Animated Popup from bottom for Incoming Delivery Request
        AnimatedVisibility(
            visible = incomingOffer != null,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> fullHeight },
                animationSpec = tween(durationMillis = 350)
            ) + fadeIn(animationSpec = tween(durationMillis = 300)),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> fullHeight },
                animationSpec = tween(durationMillis = 300)
            ) + fadeOut(animationSpec = tween(durationMillis = 200)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            incomingOffer?.let { offer ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .border(2.dp, BentoPurpleAccent, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = FoodHubOrange),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "NEW ORDER REQUEST",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Text(
                                text = "00:${if (offerCountdown < 10) "0$offerCountdown" else offerCountdown}s",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = FoodHubRed
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { offerCountdown / 30f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = FoodHubOrange,
                            trackColor = FoodHubOrange.copy(alpha = 0.2f)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = offer.restaurantName,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoTextWhite
                                )
                                Text(
                                    text = "Pickup: ${offer.restaurantAddress}",
                                    fontSize = 13.sp,
                                    color = BentoTextMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "₹${(offer.deliveryFee + offer.tip).toInt()}",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BentoGreen
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Divider(color = BentoBorder)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = BentoPurpleAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Drop: ${offer.customerAddress}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = BentoTextWhite
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Distance: ${offer.distanceKm} km • ${offer.items.size} Items (Incl. ₹${offer.tip.toInt()} Tip)",
                            fontSize = 12.sp,
                            color = BentoTextMuted
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.rejectIncomingOffer() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, FoodHubRed)
                            ) {
                                Text("Decline", color = FoodHubRed, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.acceptIncomingOffer() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("accept_offer_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = FoodHubGreen),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("ACCEPT OFFER", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
