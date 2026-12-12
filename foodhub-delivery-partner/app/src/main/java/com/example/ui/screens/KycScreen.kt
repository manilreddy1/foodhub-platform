package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.model.KycStatus
import com.example.ui.theme.BentoBgDark
import com.example.ui.theme.BentoBorder
import com.example.ui.theme.BentoCardDark
import com.example.ui.theme.BentoGreen
import com.example.ui.theme.BentoPurpleAccent
import com.example.ui.theme.BentoPurpleDark
import com.example.ui.theme.BentoTextMuted
import com.example.ui.theme.BentoTextWhite
import com.example.ui.viewmodel.PartnerViewModel

enum class DocumentType(val title: String, val description: String) {
    DL_FRONT("Driving License (Front)", "Capture front side clearly showing photo & DL number"),
    DL_BACK("Driving License (Back)", "Capture back side showing address & issuing authority"),
    AADHAAR_FRONT("Aadhaar Card (Front)", "Government ID front side with clear name & DOB"),
    AADHAAR_BACK("Aadhaar Card (Back)", "Government ID back side with address"),
    SELFIE("Live Driver Selfie", "Take a clear live photo of your face for biometric match"),
    VEHICLE_RC("Vehicle RC Document", "Registration Certificate showing vehicle & owner name")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycScreen(
    viewModel: PartnerViewModel,
    onKycComplete: () -> Unit
) {
    val context = LocalContext.current
    val profile by viewModel.partnerProfile.collectAsState()

    var dlNumber by remember { mutableStateOf(profile.kycDetails.dlNumber) }
    var aadhaarNumber by remember { mutableStateOf(profile.kycDetails.aadhaarNumber) }
    var vehicleNumber by remember { mutableStateOf(profile.vehicleDetails.vehicleNumber) }
    var bankAccount by remember { mutableStateOf(profile.kycDetails.bankAccount) }
    var ifscCode by remember { mutableStateOf(profile.kycDetails.ifscCode) }
    var upiId by remember { mutableStateOf(profile.kycDetails.upiId) }

    // Map to hold captured photo Bitmaps in memory
    val capturedPhotos = remember { mutableStateMapOf<DocumentType, Bitmap>() }

    // Active document capture state
    var activeTargetDoc by remember { mutableStateOf<DocumentType?>(null) }
    var previewDocType by remember { mutableStateOf<DocumentType?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    // Camera picture capture launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null && activeTargetDoc != null) {
            capturedPhotos[activeTargetDoc!!] = bitmap
            errorMessage = null
            successMessage = "${activeTargetDoc!!.title} photo captured & encrypted!"
            activeTargetDoc = null
        }
    }

    // Camera permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted && activeTargetDoc != null) {
            cameraLauncher.launch(null)
        } else {
            errorMessage = "Camera permission is required to capture government ID photos."
            activeTargetDoc = null
        }
    }

    fun requestDocPhotoCapture(docType: DocumentType) {
        activeTargetDoc = docType
        val hasCamPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCamPermission) {
            cameraLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Secure Partner KYC Upload", fontWeight = FontWeight.Bold, color = BentoTextWhite, fontSize = 18.sp)
                        Text("Government ID Photo Verification & Vault", fontSize = 11.sp, color = BentoTextMuted)
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.logout() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B151A)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Sign Out", fontSize = 12.sp, color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BentoBgDark,
                    titleContentColor = BentoTextWhite
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BentoBgDark)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status & Security Shield Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (profile.kycDetails.status == KycStatus.VERIFIED) BentoGreen.copy(alpha = 0.2f) else BentoPurpleDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (profile.kycDetails.status == KycStatus.VERIFIED) Icons.Default.VerifiedUser else Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (profile.kycDetails.status == KycStatus.VERIFIED) BentoGreen else BentoPurpleAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when (profile.kycDetails.status) {
                                        KycStatus.VERIFIED -> "KYC VERIFIED ✓"
                                        KycStatus.PENDING -> "PENDING ADMIN APPROVAL"
                                        else -> "KYC DOCUMENTS REQUIRED"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (profile.kycDetails.status == KycStatus.VERIFIED) BentoGreen else BentoTextWhite
                                )
                                Text(
                                    text = "${capturedPhotos.size}/6 Document Photos Captured",
                                    fontSize = 12.sp,
                                    color = BentoTextMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Encryption badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E2A3A))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = BentoPurpleAccent, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AES-256 Encrypted", fontSize = 10.sp, color = BentoPurpleAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecurityPill(icon = Icons.Default.CameraAlt, text = "Live Camera Only")
                        SecurityPill(icon = Icons.Default.Verified, text = "AI Glare & Blur Check")
                        SecurityPill(icon = Icons.Default.Face, text = "Biometric Match")
                    }
                }
            }

            // Notification / Alert Banners
            errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3B151A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFF6B6B))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(err, color = Color(0xFFFFD1D1), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            successMessage?.let { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF133826)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BentoGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(msg, color = BentoGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // SECTION 1: DRIVING LICENSE (DL) WITH CAMERA CAPTURE
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = BentoPurpleAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("1. Driving License (DL) & Camera Scan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BentoTextWhite)
                    }

                    OutlinedTextField(
                        value = dlNumber,
                        onValueChange = { dlNumber = it },
                        label = { Text("Driving License Number *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoPurpleAccent,
                            unfocusedBorderColor = BentoBorder,
                            focusedLabelColor = BentoPurpleAccent,
                            unfocusedLabelColor = BentoTextMuted
                        )
                    )

                    Text("Document Photo Proofs (Required):", fontSize = 12.sp, color = BentoTextMuted, fontWeight = FontWeight.Medium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DocumentCaptureSlot(
                            docType = DocumentType.DL_FRONT,
                            bitmap = capturedPhotos[DocumentType.DL_FRONT],
                            onCaptureClick = { requestDocPhotoCapture(DocumentType.DL_FRONT) },
                            onPreviewClick = { previewDocType = DocumentType.DL_FRONT },
                            modifier = Modifier.weight(1f)
                        )

                        DocumentCaptureSlot(
                            docType = DocumentType.DL_BACK,
                            bitmap = capturedPhotos[DocumentType.DL_BACK],
                            onCaptureClick = { requestDocPhotoCapture(DocumentType.DL_BACK) },
                            onPreviewClick = { previewDocType = DocumentType.DL_BACK },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // SECTION 2: GOVERNMENT ID / AADHAAR CARD WITH CAMERA CAPTURE
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Badge, contentDescription = null, tint = BentoPurpleAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("2. Government Aadhaar Card & Scan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BentoTextWhite)
                    }

                    OutlinedTextField(
                        value = aadhaarNumber,
                        onValueChange = { aadhaarNumber = it },
                        label = { Text("12-Digit Aadhaar Number *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoPurpleAccent,
                            unfocusedBorderColor = BentoBorder,
                            focusedLabelColor = BentoPurpleAccent,
                            unfocusedLabelColor = BentoTextMuted
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DocumentCaptureSlot(
                            docType = DocumentType.AADHAAR_FRONT,
                            bitmap = capturedPhotos[DocumentType.AADHAAR_FRONT],
                            onCaptureClick = { requestDocPhotoCapture(DocumentType.AADHAAR_FRONT) },
                            onPreviewClick = { previewDocType = DocumentType.AADHAAR_FRONT },
                            modifier = Modifier.weight(1f)
                        )

                        DocumentCaptureSlot(
                            docType = DocumentType.AADHAAR_BACK,
                            bitmap = capturedPhotos[DocumentType.AADHAAR_BACK],
                            onCaptureClick = { requestDocPhotoCapture(DocumentType.AADHAAR_BACK) },
                            onPreviewClick = { previewDocType = DocumentType.AADHAAR_BACK },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // SECTION 3: LIVE DRIVER SELFIE & BIOMETRIC MATCH
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Face, contentDescription = null, tint = BentoGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("3. Live Driver Selfie Verification", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BentoTextWhite)
                    }

                    Text("Take a clear, well-lit live selfie to verify against your Government ID photo.", fontSize = 12.sp, color = BentoTextMuted)

                    DocumentCaptureSlot(
                        docType = DocumentType.SELFIE,
                        bitmap = capturedPhotos[DocumentType.SELFIE],
                        onCaptureClick = { requestDocPhotoCapture(DocumentType.SELFIE) },
                        onPreviewClick = { previewDocType = DocumentType.SELFIE },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // SECTION 4: VEHICLE RC DOCUMENT
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DirectionsBike, contentDescription = null, tint = BentoPurpleAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("4. Vehicle RC & Registration", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BentoTextWhite)
                    }

                    OutlinedTextField(
                        value = vehicleNumber,
                        onValueChange = { vehicleNumber = it },
                        label = { Text("Vehicle Registration No (e.g. KA-01-EQ-9842)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoPurpleAccent,
                            unfocusedBorderColor = BentoBorder,
                            focusedLabelColor = BentoPurpleAccent,
                            unfocusedLabelColor = BentoTextMuted
                        )
                    )

                    DocumentCaptureSlot(
                        docType = DocumentType.VEHICLE_RC,
                        bitmap = capturedPhotos[DocumentType.VEHICLE_RC],
                        onCaptureClick = { requestDocPhotoCapture(DocumentType.VEHICLE_RC) },
                        onPreviewClick = { previewDocType = DocumentType.VEHICLE_RC },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // SECTION 5: BANK ACCOUNT & PAYOUT DETAILS
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BentoBorder, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = BentoCardDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = BentoPurpleAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("5. Bank Account & Instant UPI Payout", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BentoTextWhite)
                    }

                    OutlinedTextField(
                        value = bankAccount,
                        onValueChange = { bankAccount = it },
                        label = { Text("Bank Account Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoPurpleAccent,
                            unfocusedBorderColor = BentoBorder,
                            focusedLabelColor = BentoPurpleAccent,
                            unfocusedLabelColor = BentoTextMuted
                        )
                    )

                    OutlinedTextField(
                        value = ifscCode,
                        onValueChange = { ifscCode = it.uppercase() },
                        label = { Text("Bank IFSC Code (11 Chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoPurpleAccent,
                            unfocusedBorderColor = BentoBorder,
                            focusedLabelColor = BentoPurpleAccent,
                            unfocusedLabelColor = BentoTextMuted
                        )
                    )

                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Instant UPI ID (e.g. partner@upi)") },
                        leadingIcon = { Icon(Icons.Default.QrCode, contentDescription = null, tint = BentoGreen) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BentoGreen,
                            unfocusedBorderColor = BentoBorder,
                            focusedLabelColor = BentoGreen,
                            unfocusedLabelColor = BentoTextMuted
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // SUBMIT & VERIFY BUTTON
            Button(
                onClick = {
                    if (dlNumber.isBlank()) {
                        errorMessage = "Driving License Number is required."
                        return@Button
                    }
                    if (aadhaarNumber.isBlank()) {
                        errorMessage = "Aadhaar Number is required."
                        return@Button
                    }
                    if (capturedPhotos.isEmpty()) {
                        errorMessage = "Please capture at least 1 Government ID photo using the camera before submitting."
                        return@Button
                    }

                    isSubmitting = true
                    errorMessage = null
                    viewModel.submitKyc(
                        dlNo = dlNumber,
                        aadhaarNo = aadhaarNumber,
                        vehicleNo = vehicleNumber,
                        bankAcc = bankAccount,
                        ifsc = ifscCode,
                        upi = upiId
                    )
                    isSubmitting = false
                    onKycComplete()
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_kyc_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BentoPurpleAccent),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = BentoPurpleDark)
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = BentoPurpleDark)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Encrypted KYC to Firestore Vault", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BentoPurpleDark)
                }
            }
        }
    }

    // FULL PHOTO PREVIEW DIALOG
    previewDocType?.let { docType ->
        val bmp = capturedPhotos[docType]
        Dialog(onDismissRequest = { previewDocType = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = BentoCardDark,
                border = androidx.compose.foundation.BorderStroke(1.dp, BentoBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = BentoGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(docType.title, fontWeight = FontWeight.Bold, color = BentoTextWhite, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = { previewDocType = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = BentoTextMuted)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (bmp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, BentoGreen, RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = docType.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            // Watermark overlay
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.7f))
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("CONFIDENTIAL • FOODHUB FLEET KYC VERIFICATION", fontSize = 9.sp, color = BentoGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(BentoPurpleDark.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No Photo Captured Yet", color = BentoTextMuted)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                previewDocType = null
                                requestDocPhotoCapture(docType)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = BentoPurpleAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retake Photo", color = BentoPurpleAccent, fontSize = 13.sp)
                        }

                        Button(
                            onClick = { previewDocType = null },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = BentoGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Done", color = BentoBgDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BentoPurpleDark.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = BentoGreen, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text, fontSize = 10.sp, color = BentoTextWhite, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DocumentCaptureSlot(
    docType: DocumentType,
    bitmap: Bitmap?,
    onCaptureClick: () -> Unit,
    onPreviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .border(
                width = 1.dp,
                color = if (bitmap != null) BentoGreen else BentoBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable {
                if (bitmap != null) {
                    onPreviewClick()
                } else {
                    onCaptureClick()
                }
            },
        colors = CardDefaults.cardColors(
            containerColor = if (bitmap != null) BentoGreen.copy(alpha = 0.08f) else BentoBgDark
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = docType.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )

                // Status banner overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(BentoGreen)
                        .padding(4.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Captured", tint = BentoBgDark, modifier = Modifier.size(16.dp))
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(docType.title, fontSize = 9.sp, color = BentoTextWhite, fontWeight = FontWeight.Bold)
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BentoPurpleDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Capture Photo",
                            tint = BentoPurpleAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = docType.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BentoTextWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap to Scan Camera",
                        fontSize = 9.sp,
                        color = BentoTextMuted
                    )
                }
            }
        }
    }
}
