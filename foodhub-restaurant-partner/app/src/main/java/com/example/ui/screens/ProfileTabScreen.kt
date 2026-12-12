package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Coupon
import com.example.data.model.Restaurant
import com.example.data.repository.FirestoreRepository
import com.example.ui.theme.FoodHubGold
import com.example.ui.theme.FoodHubPrimary
import com.example.ui.theme.FoodHubSecondary

@Composable
fun ProfileTabScreen(
    repository: FirestoreRepository,
    restaurant: Restaurant?
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coupons by repository.coupons.collectAsState()
    val offerBanners by repository.offerBanners.collectAsState()
    val isDarkMode by repository.isDarkMode.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddCouponDialog by remember { mutableStateOf(false) }
    var showAddBannerDialog by remember { mutableStateOf(false) }

    // Launcher for updating restaurant cover/banner photo
    val bannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            repository.updateRestaurantBannerImage(uri.toString())
            android.widget.Toast.makeText(context, "Restaurant Banner Image Updated!", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Header Hero Banner & Logo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                if (!restaurant?.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = restaurant!!.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1784912198506),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(14.dp)
                ) {
                    // Top-Right Change Photo Button
                    Button(
                        onClick = { bannerLauncher.launch("image/*") },
                        modifier = Modifier.align(Alignment.TopEnd).height(34.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = FoodHubPrimary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Change Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FoodHubPrimary)
                    }

                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(FoodHubPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Restaurant, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = restaurant?.name ?: "Spice Station Restaurant",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Owner: ${restaurant?.ownerName ?: "Rajesh Patel"} • ${restaurant?.phone ?: ""}",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Unique Restaurant ID & Credentials Card
            val context = androidx.compose.ui.platform.LocalContext.current
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = FoodHubPrimary.copy(alpha = 0.08f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VpnKey, contentDescription = null, tint = FoodHubPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Unique Restaurant ID",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = FoodHubPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("Restaurant ID", restaurant?.id ?: "")
                                clipboard.setPrimaryClip(clip)
                                android.widget.Toast.makeText(context, "Copied ID: ${restaurant?.id}", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID", tint = FoodHubPrimary, modifier = Modifier.size(18.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = restaurant?.id ?: "Not Logged In",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("display_unique_restaurant_id")
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(FoodHubSecondary.copy(alpha = 0.2f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (restaurant?.isApproved == true) "APPROVED" else "PENDING",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FoodHubSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dark Mode Theme Switcher Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = FoodHubPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = "Application Dark Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = if (isDarkMode) "Dark Theme Active" else "Light Theme Active", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { repository.toggleDarkMode() },
                        colors = SwitchDefaults.colors(checkedTrackColor = FoodHubPrimary),
                        modifier = Modifier.testTag("dark_mode_toggle_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Restaurant Details Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Operational Settings", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = FoodHubPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    ProfileItemRow(icon = Icons.Default.Schedule, label = "Timings", value = restaurant?.timing ?: "10:00 AM - 11:00 PM")
                    ProfileItemRow(icon = Icons.Default.Restaurant, label = "Packaging Fee", value = "₹${restaurant?.packagingCharge ?: 15.0} per order")
                    ProfileItemRow(icon = Icons.Default.Description, label = "GST Tax Rate", value = "${restaurant?.gstPercentage ?: 5.0}%")
                    ProfileItemRow(icon = Icons.Default.LocationOn, label = "Address", value = restaurant?.address ?: "Indiranagar, Bengaluru")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Verified Compliance Badges
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = FoodHubSecondary.copy(alpha = 0.08f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = FoodHubSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Verified Government Compliance", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FoodHubSecondary)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ComplianceBadgeRow(title = "GSTIN Verified", number = restaurant?.gstNumber ?: "29ABCDE1234F1Z5")
                    ComplianceBadgeRow(title = "PAN Card Verified", number = restaurant?.panNumber ?: "ABCDE1234F")
                    ComplianceBadgeRow(title = "FSSAI License Approved", number = restaurant?.fssaiLicense ?: "11223344556677")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Offers & Coupons Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Offers & Discount Coupons", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Button(
                    onClick = { showAddCouponDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Coupon", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (coupons.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(text = "No active promo coupons. Tap 'Add Coupon' to create one.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                coupons.forEach { coupon ->
                    CouponCardItem(
                        coupon = coupon,
                        onToggleActive = { active -> repository.toggleCouponActive(coupon.id, active) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Promotional Banners Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Promotional Banners", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Button(
                    onClick = { showAddBannerDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Banner", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (offerBanners.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(text = "No active promotional banners. Tap 'Add Banner' to create one.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                offerBanners.forEach { banner ->
                    BannerCardItem(
                        banner = banner,
                        onToggleActive = { active -> repository.toggleOfferBannerActive(banner.id, active) },
                        onDelete = { repository.deleteOfferBanner(banner.id) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Logout / Switch Account Action
            Button(
                onClick = { repository.logout() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_restaurant_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ExitToApp,
                    contentDescription = "Log Out",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Log Out / Switch Restaurant Account",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        var timing by remember { mutableStateOf(restaurant?.timing ?: "10:00 AM - 11:00 PM") }
        var packagingFee by remember { mutableStateOf((restaurant?.packagingCharge ?: 15.0).toString()) }
        var gstPercentage by remember { mutableStateOf((restaurant?.gstPercentage ?: 5.0).toString()) }
        var address by remember { mutableStateOf(restaurant?.address ?: "") }
        var bankAccount by remember { mutableStateOf(restaurant?.bankAccount ?: "") }
        var ifscCode by remember { mutableStateOf(restaurant?.ifscCode ?: "") }
        var upiId by remember { mutableStateOf(restaurant?.upiId ?: "") }
        var rLat by remember { mutableStateOf(restaurant?.latitude ?: 12.9716) }
        var rLng by remember { mutableStateOf(restaurant?.longitude ?: 77.5946) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile & Settings") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Full Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Location on Map", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Color.Gray, RoundedCornerShape(8.dp))) {
                        com.example.ui.components.OSMDroidMap(
                            initialLat = if (rLat == 0.0) 12.9716 else rLat,
                            initialLng = if (rLng == 0.0) 77.5946 else rLng,
                            onLocationSelected = { lat, lng ->
                                rLat = lat
                                rLng = lng
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = bankAccount,
                        onValueChange = { bankAccount = it },
                        label = { Text("Bank Account Number") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ifscCode,
                        onValueChange = { ifscCode = it },
                        label = { Text("IFSC Code") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = timing,
                        onValueChange = { timing = it },
                        label = { Text("Operating Hours") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = packagingFee,
                        onValueChange = { packagingFee = it },
                        label = { Text("Packaging Charge (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = gstPercentage,
                        onValueChange = { gstPercentage = it },
                        label = { Text("GST Rate (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pFee = packagingFee.toDoubleOrNull() ?: 15.0
                        val gRate = gstPercentage.toDoubleOrNull() ?: 5.0
                        // Manually update the restaurant object using repository method then override specific fields
                        // Wait, updateRestaurantProfile doesn't accept the new fields, so let's use it and then fix the repo
                        repository.updateRestaurantProfileExtended(
                            name = restaurant?.name ?: "Spice Station",
                            timing = timing,
                            packagingCharge = pFee,
                            gstPercentage = gRate,
                            categories = restaurant?.categories ?: listOf("Biryani", "North Indian"),
                            address = address,
                            bankAccount = bankAccount,
                            ifscCode = ifscCode,
                            upiId = upiId,
                            latitude = rLat,
                            longitude = rLng
                        )
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
                ) {
                    Text("Save Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Coupon Dialog
    if (showAddCouponDialog) {
        var code by remember { mutableStateOf("FOODHUB50") }
        var discountValue by remember { mutableStateOf("50.0") }
        var minOrderValue by remember { mutableStateOf("200.0") }

        AlertDialog(
            onDismissRequest = { showAddCouponDialog = false },
            title = { Text("Create Customer Offer Coupon") },
            text = {
                Column {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Promo Code (e.g. FOODHUB50)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = discountValue,
                        onValueChange = { discountValue = it },
                        label = { Text("Discount Value (e.g. 50% OFF or ₹50)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = minOrderValue,
                        onValueChange = { minOrderValue = it },
                        label = { Text("Min Order Value (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val valDouble = discountValue.toDoubleOrNull() ?: 20.0
                        val minDouble = minOrderValue.toDoubleOrNull() ?: 150.0
                        repository.addCoupon(
                            code = code,
                            discountType = "PERCENTAGE",
                            value = valDouble,
                            minOrder = minDouble,
                            maxDiscount = 100.0
                        )
                        showAddCouponDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
                ) {
                    Text("Publish Coupon")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCouponDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Banner Dialog
    if (showAddBannerDialog) {
        var bannerTitle by remember { mutableStateOf("Weekend Special 50% Off") }
        var bannerUrl by remember { mutableStateOf("https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=800&auto=format&fit=crop") }

        AlertDialog(
            onDismissRequest = { showAddBannerDialog = false },
            title = { Text("Create Promotional Banner") },
            text = {
                Column {
                    OutlinedTextField(
                        value = bannerTitle,
                        onValueChange = { bannerTitle = it },
                        label = { Text("Banner Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bannerUrl,
                        onValueChange = { bannerUrl = it },
                        label = { Text("Image URL") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (bannerUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AsyncImage(
                            model = bannerUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Gray.copy(alpha = 0.2f))
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        repository.addOfferBanner(bannerTitle, bannerUrl)
                        showAddBannerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodHubPrimary)
                ) {
                    Text("Publish Banner")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBannerDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProfileItemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = FoodHubPrimary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = "$label: ", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ComplianceBadgeRow(title: String, number: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Check, contentDescription = null, tint = FoodHubSecondary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "($number)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CouponCardItem(
    coupon: Coupon,
    onToggleActive: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocalOffer, contentDescription = null, tint = FoodHubGold)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(text = coupon.code, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = FoodHubGold)
                    Text(text = "${coupon.value.toInt()}% OFF on orders above ₹${coupon.minOrderValue.toInt()}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Switch(
                checked = coupon.isActive,
                onCheckedChange = onToggleActive,
                colors = SwitchDefaults.colors(checkedTrackColor = FoodHubGold)
            )
        }
    }
}

@Composable
private fun BannerCardItem(
    banner: com.example.data.model.OfferBanner,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            AsyncImage(
                model = banner.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Gray.copy(alpha = 0.2f))
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = banner.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                    Text(text = if (banner.isActive) "Currently Published" else "Hidden", fontSize = 11.sp, color = if (banner.isActive) FoodHubPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = banner.isActive,
                        onCheckedChange = onToggleActive,
                        colors = SwitchDefaults.colors(checkedTrackColor = FoodHubPrimary)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Edit, contentDescription = "Delete Banner", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
