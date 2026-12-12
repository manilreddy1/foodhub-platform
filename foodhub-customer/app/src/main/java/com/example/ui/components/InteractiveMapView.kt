package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.VegGreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun InteractiveMapView(
    restaurantName: String,
    restaurantLat: Double,
    restaurantLng: Double,
    partnerName: String,
    partnerLat: Double,
    partnerLng: Double,
    userLat: Double,
    userLng: Double,
    userAddressLabel: String,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Pulsing pulse ring animation for delivery executive & destination
    val infiniteTransition = rememberInfiniteTransition(label = "MapPulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 10f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "PulseRadius"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "PulseAlpha"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1E2430))
            .border(1.dp, Color(0xFF323B4D), RoundedCornerShape(18.dp))
    ) {
        // Map Canvas Drawing roads, terrain, markers & route
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.8f, 2.5f)
                        offset += pan
                    }
                }
        ) {
            val width = size.width
            val height = size.height

            // Background terrain blocks (Parks, water body, city blocks)
            drawRect(
                color = Color(0xFF1B212D),
                size = Size(width, height)
            )

            // Green park polygon
            val parkPath = Path().apply {
                moveTo(width * 0.05f, height * 0.1f)
                lineTo(width * 0.28f, height * 0.08f)
                lineTo(width * 0.32f, height * 0.35f)
                lineTo(width * 0.10f, height * 0.30f)
                close()
            }
            drawPath(parkPath, color = Color(0xFF1B3828))

            // Lake / River water path
            val riverPath = Path().apply {
                moveTo(0f, height * 0.85f)
                cubicTo(
                    width * 0.25f, height * 0.78f,
                    width * 0.60f, height * 0.95f,
                    width, height * 0.82f
                )
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(riverPath, color = Color(0xFF182D42))

            // Road grid network
            val roadColor = Color(0xFF384358)
            val mainRoadColor = Color(0xFF4A566E)

            // Major Avenues
            drawLine(roadColor, Offset(0f, height * 0.25f), Offset(width, height * 0.25f), strokeWidth = 12f)
            drawLine(mainRoadColor, Offset(0f, height * 0.50f), Offset(width, height * 0.50f), strokeWidth = 18f)
            drawLine(roadColor, Offset(0f, height * 0.75f), Offset(width, height * 0.75f), strokeWidth = 12f)

            drawLine(roadColor, Offset(width * 0.20f, 0f), Offset(width * 0.20f, height), strokeWidth = 12f)
            drawLine(mainRoadColor, Offset(width * 0.50f, 0f), Offset(width * 0.50f, height), strokeWidth = 18f)
            drawLine(roadColor, Offset(width * 0.80f, 0f), Offset(width * 0.80f, height), strokeWidth = 12f)

            // Map Coordinates mapping to canvas space
            // Restaurant fixed anchor: (0.22, 0.30)
            val restX = width * 0.22f + offset.x
            val restY = height * 0.30f + offset.y

            // Customer fixed anchor: (0.82, 0.72)
            val userX = width * 0.82f + offset.x
            val userY = height * 0.72f + offset.y

            // Delivery partner dynamic anchor based on coordinates offset
            val partnerX = width * 0.52f + offset.x
            val partnerY = height * 0.48f + offset.y

            // Route Polyline from Restaurant -> Partner -> User
            val routePath = Path().apply {
                moveTo(restX, restY)
                quadraticTo(
                    width * 0.35f + offset.x, height * 0.32f + offset.y,
                    partnerX, partnerY
                )
                quadraticTo(
                    width * 0.70f + offset.x, height * 0.58f + offset.y,
                    userX, userY
                )
            }

            // Outer glow path
            drawPath(
                path = routePath,
                color = Color(0x66FF5252),
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )

            // Core active delivery route line
            drawPath(
                path = routePath,
                color = Color(0xFFFF5252),
                style = Stroke(
                    width = 8f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 12f), 0f),
                    cap = StrokeCap.Round
                )
            )

            // Pulse ring around user destination
            drawCircle(
                color = Color(0xFF00E676).copy(alpha = pulseAlpha),
                radius = pulseRadius * scale,
                center = Offset(userX, userY)
            )
            drawCircle(
                color = Color(0xFF00E676),
                radius = 12f * scale,
                center = Offset(userX, userY)
            )

            // Pulse ring around delivery partner live location
            drawCircle(
                color = Color(0xFFFF5252).copy(alpha = pulseAlpha),
                radius = pulseRadius * 1.2f * scale,
                center = Offset(partnerX, partnerY)
            )

            // Restaurant Marker Circle
            drawCircle(
                color = Color(0xFFFF9800),
                radius = 16f * scale,
                center = Offset(restX, restY)
            )
            drawCircle(
                color = Color.White,
                radius = 8f * scale,
                center = Offset(restX, restY)
            )
        }

        // Overlay Map Controls (Zoom +, Zoom -, Recenter)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FloatingActionButton(
                onClick = { scale = (scale + 0.25f).coerceAtMost(2.5f) },
                modifier = Modifier.size(36.dp),
                containerColor = Color(0xFF2A3242),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
            }

            FloatingActionButton(
                onClick = { scale = (scale - 0.25f).coerceAtLeast(0.8f) },
                modifier = Modifier.size(36.dp),
                containerColor = Color(0xFF2A3242),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
            }

            FloatingActionButton(
                onClick = {
                    scale = 1f
                    offset = Offset.Zero
                },
                modifier = Modifier.size(36.dp),
                containerColor = Color(0xFF2A3242),
                contentColor = FoodHubPrimary
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Recenter", modifier = Modifier.size(18.dp))
            }
        }

        // Top Status Header overlay
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            color = Color(0xDD121620),
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(VegGreen)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "GPS LIVE • 2.1 km to $userAddressLabel",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom Telemetry Bar overlay
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp),
            color = Color(0xEE1E2430),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TwoWheeler,
                        contentDescription = null,
                        tint = FoodHubPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = partnerName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Lat: %.4f • Lng: %.4f".format(partnerLat, partnerLng),
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                    }
                }

                Surface(
                    color = FoodHubPrimary.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Speed: 28 km/h",
                        color = FoodHubPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
