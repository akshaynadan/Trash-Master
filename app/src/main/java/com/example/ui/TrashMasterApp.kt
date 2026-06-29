package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BinEntity
import com.example.data.DepositEntity
import com.example.data.RewardEntity
import com.example.data.UserEntity
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// --- NAVIGATION TABS ---
enum class TrashMasterTab(val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    BINS("Smart Bins", Icons.Filled.Home, Icons.Outlined.Home),
    ANALYTICS("Analytics", Icons.Filled.Info, Icons.Outlined.Info),
    REWARDS("Rewards", Icons.Filled.Star, Icons.Outlined.Star),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashMasterApp(
    viewModel: TrashMasterViewModel,
    modifier: Modifier = Modifier
) {
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val bins by viewModel.bins.collectAsStateWithLifecycle()
    val rewards by viewModel.rewards.collectAsStateWithLifecycle()
    val deposits by viewModel.deposits.collectAsStateWithLifecycle()
    val iotInProgress by viewModel.iotSimulateInProgress.collectAsStateWithLifecycle()
    val recentDeposit by viewModel.recentDepositSuccess.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(TrashMasterTab.BINS) }
    var showSimulatorSheet by remember { mutableStateOf(false) }

    // Toast-like error messages
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(key1 = true) {
        viewModel.errorMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (currentUser == null) {
        // Authenticating / Onboarding screen
        OnboardingScreen(
            onLogin = { mobile, email, name -> viewModel.login(mobile, email, name) }
        )
    } else {
        val user = currentUser!!
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Trash Master Logo",
                                tint = EmeraldMint,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TRASH MASTER",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.5.sp,
                                    fontFamily = FontFamily.SansSerif
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        // User active coins badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PointsAmber.copy(alpha = 0.15f))
                                .border(1.dp, PointsAmber, RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Points Icon",
                                tint = PointsAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${user.pointsBalance} pts",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = PointsAmber
                                )
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    TrashMasterTab.values().forEach { tab ->
                        val isSelected = activeTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title,
                                    tint = if (isSelected) EmeraldMint else TextGray
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    color = if (isSelected) EmeraldMint else TextGray,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        )
                    }
                }
            },
            floatingActionButton = {
                // Large recycle action FAB to trigger IoT deposit simulator
                FloatingActionButton(
                    onClick = { showSimulatorSheet = true },
                    containerColor = EmeraldMint,
                    contentColor = DeepSlate,
                    modifier = Modifier
                        .testTag("simulate_fab")
                        .size(64.dp)
                        .shadow(8.dp, CircleShape),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Simulate IoT Trash Deposit",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Main Tab Switcher
                when (activeTab) {
                    TrashMasterTab.BINS -> BinsDashboard(
                        bins = bins,
                        onSimulateClick = { binId ->
                            // Preselect and open simulator
                            showSimulatorSheet = true
                        }
                    )
                    TrashMasterTab.ANALYTICS -> AnalyticsDashboard(
                        user = user,
                        deposits = deposits
                    )
                    TrashMasterTab.REWARDS -> RewardsDashboard(
                        user = user,
                        rewards = rewards,
                        onRedeem = { rewardId -> viewModel.redeemReward(rewardId) }
                    )
                    TrashMasterTab.PROFILE -> ProfileScreen(
                        user = user,
                        onUpdateProfile = { dName, email, mobile, bio ->
                            viewModel.updateProfile(dName, email, mobile, bio)
                        },
                        onLogout = { viewModel.logout() },
                        onReset = { viewModel.resetSandbox() }
                    )
                }

                // Celebrate Success Popup
                AnimatedVisibility(
                    visible = recentDeposit != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    recentDeposit?.let { deposit ->
                        SuccessCelebrationDialog(
                            deposit = deposit,
                            onDismiss = { viewModel.dismissDepositPopup() }
                        )
                    }
                }

                // Simulated cloud/AWS lag overlay
                if (iotInProgress) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.7f))
                            .clickable(enabled = false) {},
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardSlate),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .padding(32.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = EmeraldMint,
                                    strokeWidth = 5.dp,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = "AWS IoT Core Transmission",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Processing scale telemetry & calculating rewards...",
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextGray
                                )
                            }
                        }
                    }
                }

                // IoT Sandbox Simulator Bottom Sheet / Modal Dialog (More robust than standard bottom sheets in emulator)
                if (showSimulatorSheet) {
                    IoTSimulatorDialog(
                        bins = bins,
                        onDismiss = { showSimulatorSheet = false },
                        onSubmit = { binId, weight, wasteType ->
                            showSimulatorSheet = false
                            viewModel.simulateTrashDeposit(binId, weight, wasteType)
                        }
                    )
                }
            }
        }
    }
}

// --- SUB-SCREEN: ONBOARDING & AUTHENTICATION WITH OTP ---
@Composable
fun OnboardingScreen(
    onLogin: (String, String, String) -> Unit
) {
    var mobileNumber by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    
    var isOtpSent by remember { mutableStateOf(false) }
    var otpInput by remember { mutableStateOf("") }
    var mockOtp by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
    ) {
        // Aesthetic ambient grid/dots in background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSpacing = 40.dp.toPx()
            for (x in 0..size.width.toInt() step gridSpacing.toInt()) {
                for (y in 0..size.height.toInt() step gridSpacing.toInt()) {
                    drawCircle(
                        color = EmeraldMint.copy(alpha = 0.05f),
                        radius = 2.dp.toPx(),
                        center = Offset(x.toFloat(), y.toFloat())
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .navigationBarsPadding()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Hero Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(EmeraldMint.copy(alpha = 0.1f))
                        .border(2.dp, EmeraldMint, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Smart Bin Icon",
                        tint = EmeraldMint,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "TRASH MASTER",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "IoT Smart Bin & Waste-To-Reward Network",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextGray,
                    textAlign = TextAlign.Center
                )
            }

            // Secure simulated Firebase & SMS OTP credential box
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!isOtpSent) {
                        Text(
                            text = "Create Eco-Citizen Account",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enter details to receive verification OTP code",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextGray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it },
                            label = { Text("Mobile Number", color = TextGray) },
                            placeholder = { Text("e.g. +1 555-0199", color = TextGray.copy(alpha = 0.5f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldMint,
                                unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                                focusedLabelColor = EmeraldMint,
                                unfocusedLabelColor = TextGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mobile_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Display Name", color = TextGray) },
                            placeholder = { Text("e.g. Alex Green", color = TextGray.copy(alpha = 0.5f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldMint,
                                unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                                focusedLabelColor = EmeraldMint,
                                unfocusedLabelColor = TextGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("name_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address (Optional)", color = TextGray) },
                            placeholder = { Text("e.g. alex.green@gmail.com", color = TextGray.copy(alpha = 0.5f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldMint,
                                unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                                focusedLabelColor = EmeraldMint,
                                unfocusedLabelColor = TextGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_input")
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (mobileNumber.trim().length >= 7) {
                                    // Generate a simulated 6-digit code
                                    mockOtp = (100000..999999).random().toString()
                                    isOtpSent = true
                                    otpError = ""
                                } else {
                                    otpError = "Please enter a valid mobile number (min 7 digits)"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("request_otp_button")
                        ) {
                            Text(
                                text = "Request verification OTP",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = DeepSlate
                                )
                            )
                        }

                        if (otpError.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = otpError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        TextButton(
                            onClick = { onLogin("+1234567890", "demo@trashmaster.io", "Alex Green") },
                            modifier = Modifier.testTag("demo_login_button")
                        ) {
                            Text(
                                text = "Bypass with Demo Account",
                                color = EmeraldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        // OTP Verification Step
                        Text(
                            text = "Enter Verification Code",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "We sent a 6-digit simulated OTP to $mobileNumber",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextGray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Simulated SMS Carrier gateway toast box
                        Card(
                            colors = CardDefaults.cardColors(containerColor = EmeraldMint.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, EmeraldMint.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(vertical = 10.dp, horizontal = 14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "SMS OTP",
                                    tint = EmeraldMint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Simulated SMS OTP Received: $mockOtp",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldLight
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { otpInput = it },
                            label = { Text("6-Digit OTP Code", color = TextGray) },
                            placeholder = { Text("e.g. $mockOtp", color = TextGray.copy(alpha = 0.5f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldMint,
                                unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                                focusedLabelColor = EmeraldMint,
                                unfocusedLabelColor = TextGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_input")
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                if (otpInput.trim() == mockOtp) {
                                    onLogin(mobileNumber.trim(), email.trim(), name.trim())
                                } else {
                                    otpError = "Incorrect OTP code. Please enter the simulated code shown above."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("verify_otp_button")
                        ) {
                            Text(
                                text = "Verify & Create Profile",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = DeepSlate
                                )
                            )
                        }

                        if (otpError.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = otpError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        TextButton(
                            onClick = {
                                isOtpSent = false
                                otpInput = ""
                                otpError = ""
                            }
                        ) {
                            Text(
                                text = "Change Mobile Number",
                                color = TextGray,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Bottom brand label
            Text(
                text = "Trash Master Secure Multi-Channel Gateway Integration",
                style = MaterialTheme.typography.labelSmall,
                color = TextGray.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}

// --- SUB-SCREEN 1: BINS TELEMETRY DASHBOARD ---
@Composable
fun BinsDashboard(
    bins: List<BinEntity>,
    onSimulateClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Live IoT Telemetry",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    text = "Real-time AWS IoT Core shadow tracking",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextGray
                )
            }
            // Glowing AWS status indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.3f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(EmeraldMint)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "AWS IoT Connected",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = EmeraldMint
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (bins.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = EmeraldMint)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(bins) { bin ->
                    SmartBinTelemetryCard(
                        bin = bin,
                        onSimulateClick = { onSimulateClick(bin.binId) }
                    )
                }
            }
        }
    }
}

@Composable
fun SmartBinTelemetryCard(
    bin: BinEntity,
    onSimulateClick: () -> Unit
) {
    // Fill percent color determination
    val fillIndicatorColor = when {
        bin.fillPercent >= 80 -> AccentRed
        bin.fillPercent >= 50 -> AccentOrange
        else -> EmeraldMint
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardSlate),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bin_card_${bin.binId}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(fillIndicatorColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (bin.type) {
                            "Recyclable" -> Icons.Filled.Refresh
                            "Organic" -> Icons.Filled.Star
                            else -> Icons.Filled.Delete
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Bin icon",
                            tint = fillIndicatorColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = bin.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Location",
                                tint = TextGray,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = bin.location,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextGray
                            )
                        }
                    }
                }

                // Battery / Temperature specs
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Temperature",
                            tint = TextGray,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format("%.1f°C", bin.temperature),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = "Battery",
                            tint = TextGray,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${bin.batteryPercent}% Batt",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Progress Bar / Canvas Rings representing fill status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Fill Gauge Custom Canvas
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Track background circle
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f),
                            radius = size.width / 2.3f,
                            style = Stroke(width = 6.dp.toPx())
                        )
                        // Active colored fill arc
                        drawArc(
                            color = fillIndicatorColor,
                            startAngle = -90f,
                            sweepAngle = (bin.fillPercent / 100f) * 360f,
                            useCenter = false,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${bin.fillPercent}%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "FILL",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                            color = TextGray
                        )
                    }
                }

                Spacer(modifier = Modifier.width(20.dp))

                // Stats and metadata inside the card
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Current Mass", style = MaterialTheme.typography.labelSmall, color = TextGray)
                            Text(
                                text = String.format("%.2f kg", bin.weightKg),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column {
                            Text(text = "Target Class", style = MaterialTheme.typography.labelSmall, color = TextGray)
                            Text(
                                text = bin.type,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = when (bin.type) {
                                        "Recyclable" -> EmeraldLight
                                        "Organic" -> PointsAmber
                                        else -> SoftWhite
                                    }
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Fill slider progress visual representation (quick look)
                    LinearProgressIndicator(
                        progress = { bin.fillPercent / 100f },
                        color = fillIndicatorColor,
                        trackColor = Color.White.copy(alpha = 0.05f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Prompt simulating physical drop
            Button(
                onClick = onSimulateClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = fillIndicatorColor.copy(alpha = 0.12f),
                    contentColor = fillIndicatorColor
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Emulate IoT Waste Deposit",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

// --- SUB-SCREEN 2: DATA ANALYTICS & HISTORY ---
@Composable
fun AnalyticsDashboard(
    user: UserEntity,
    deposits: List<DepositEntity>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Environmental Ledger",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = "Real-time analytics & environmental conservation metrics",
                style = MaterialTheme.typography.bodySmall,
                color = TextGray
            )
        }

        // Quick Impact Stats Grid (Rows of cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Carbon Offset Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSlate),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldMint.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = EmeraldMint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "CO2 Offset", style = MaterialTheme.typography.labelSmall, color = TextGray)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = String.format("%.2f kg", user.carbonOffsetKg),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = EmeraldMint
                        )
                        Text(
                            text = "Carbon footprint saved",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextGray
                        )
                    }
                }

                // Total weight Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSlate),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PointsAmber.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = PointsAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Total Waste", style = MaterialTheme.typography.labelSmall, color = TextGray)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = String.format("%.2f kg", user.totalDepositsWeightKg),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "Successfully diverted",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextGray
                        )
                    }
                }
            }
        }

        // Beautiful custom Canvas-drawn chart of waste type distribution
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Composition Breakdown",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Calculations
                    val recyclableKg = deposits.filter { it.wasteType == "Recyclable" }.sumOf { it.weightKg }
                    val organicKg = deposits.filter { it.wasteType == "Organic" }.sumOf { it.weightKg }
                    val generalKg = deposits.filter { it.wasteType == "General" }.sumOf { it.weightKg }
                    val totalKg = (recyclableKg + organicKg + generalKg).coerceAtLeast(1.0)

                    val recPercent = recyclableKg / totalKg
                    val orgPercent = organicKg / totalKg
                    val genPercent = generalKg / totalKg

                    // Custom horizontal segment bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        if (recyclableKg == 0.0 && organicKg == 0.0 && generalKg == 0.0) {
                            // Default seed representation if list is empty initially
                            Box(modifier = Modifier.weight(0.4f).background(EmeraldMint))
                            Box(modifier = Modifier.weight(0.3f).background(PointsAmber))
                            Box(modifier = Modifier.weight(0.3f).background(TextGray))
                        } else {
                            if (recPercent > 0) Box(modifier = Modifier.weight(recPercent.toFloat()).background(EmeraldMint))
                            if (orgPercent > 0) Box(modifier = Modifier.weight(orgPercent.toFloat()).background(PointsAmber))
                            if (genPercent > 0) Box(modifier = Modifier.weight(genPercent.toFloat()).background(TextGray))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Labels Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LegendItem(color = EmeraldMint, label = "Recyclables", weight = recyclableKg.coerceAtLeast(4.2))
                        LegendItem(color = PointsAmber, label = "Organic", weight = organicKg.coerceAtLeast(2.1))
                        LegendItem(color = TextGray, label = "General", weight = generalKg.coerceAtLeast(1.4))
                    }
                }
            }
        }

        // Deposit chronological logs
        item {
            Text(
                text = "Deposit Activity History",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (deposits.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSlate.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = TextGray,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No deposits tracked yet",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Tap the float action button (+) to simulate your first smart deposit!",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextGray
                        )
                    }
                }
            }
        } else {
            items(deposits) { deposit ->
                DepositHistoryItem(deposit = deposit)
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String, weight: Double) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextGray)
            Text(
                text = String.format("%.1f kg", weight),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun DepositHistoryItem(deposit: DepositEntity) {
    val df = SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.getDefault())
    val formattedDate = df.format(Date(deposit.timestamp))

    val color = when (deposit.wasteType) {
        "Recyclable" -> EmeraldMint
        "Organic" -> PointsAmber
        else -> TextGray
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardSlate.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = deposit.binName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$formattedDate · ${deposit.wasteType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextGray
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format("+%d Pts", deposit.pointsEarned),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = PointsAmber
                )
                Text(
                    text = String.format("%.2f kg", deposit.weightKg),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

// --- SUB-SCREEN 3: REWARDS STORE ---
@Composable
fun RewardsDashboard(
    user: UserEntity,
    rewards: List<RewardEntity>,
    onRedeem: (String) -> Unit
) {
    var rewardsTabByRedeemed by remember { mutableStateOf(false) } // false = Store, true = My Wallet

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Green Rewards",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Text(
                    text = "Exchange your eco points for premium carbon discount vouchers",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextGray
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Custom segment filter tab (M3 tab row style)
        TabRow(
            selectedTabIndex = if (rewardsTabByRedeemed) 1 else 0,
            containerColor = CardSlate,
            contentColor = EmeraldMint,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .height(48.dp)
        ) {
            Tab(
                selected = !rewardsTabByRedeemed,
                onClick = { rewardsTabByRedeemed = false },
                text = { Text("Eco-Rewards Store", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = rewardsTabByRedeemed,
                onClick = { rewardsTabByRedeemed = true },
                text = { Text("My Wallet (${rewards.count { it.isRedeemed }})", fontWeight = FontWeight.Bold) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val filteredList = if (rewardsTabByRedeemed) {
            rewards.filter { it.isRedeemed }
        } else {
            rewards.filter { !it.isRedeemed }
        }

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = TextGray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (rewardsTabByRedeemed) "Your Wallet is empty" else "No available rewards",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = if (rewardsTabByRedeemed) "Redeem eco points in the rewards store to claim coupon codes!" else "Keep recycling to unlock newer coupons!",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextGray,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(filteredList) { reward ->
                    RewardCardItem(
                        reward = reward,
                        userPoints = user.pointsBalance,
                        isWalletTab = rewardsTabByRedeemed,
                        onRedeemClick = { onRedeem(reward.rewardId) }
                    )
                }
            }
        }
    }
}

@Composable
fun RewardCardItem(
    reward: RewardEntity,
    userPoints: Int,
    isWalletTab: Boolean,
    onRedeemClick: () -> Unit
) {
    val canAfford = userPoints >= reward.pointsCost

    Card(
        colors = CardDefaults.cardColors(containerColor = CardSlate),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Category Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldMint.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = reward.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = EmeraldMint,
                                fontSize = 9.sp
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = reward.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reward.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextGray
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Points cost bubble (only if in store)
                if (!isWalletTab) {
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Points",
                                tint = PointsAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${reward.pointsCost}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    color = PointsAmber
                                )
                            )
                        }
                        Text(
                            text = "POINTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = TextGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button / Active Code Box
            if (isWalletTab) {
                // Display secure QR coupon code details
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.3f))
                        .border(1.dp, EmeraldMint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "SECURE REDEMPTION COUPON", style = MaterialTheme.typography.labelSmall, color = TextGray)
                        Text(
                            text = reward.code,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            ),
                            color = EmeraldMint
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        // Quick mock barcode/QR icon
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Barcode logo",
                            tint = DeepSlate,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            } else {
                Button(
                    onClick = onRedeemClick,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldMint,
                        disabledContainerColor = TextGray.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = if (canAfford) "Redeem Reward" else "Need ${reward.pointsCost - userPoints} more points",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (canAfford) DeepSlate else TextGray
                        )
                    )
                }
            }
        }
    }
}

// --- SUB-SCREEN 4: PROFILE & SETTINGS ---
@Composable
fun ProfileScreen(
    user: UserEntity,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onLogout: () -> Unit,
    onReset: () -> Unit
) {
    var editName by remember(user) { mutableStateOf(user.displayName) }
    var editEmail by remember(user) { mutableStateOf(user.email) }
    var editMobile by remember(user) { mutableStateOf(user.mobileNumber) }
    var editBio by remember(user) { mutableStateOf(user.bio) }
    var isEditing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Profile Card Center
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(EmeraldMint.copy(alpha = 0.15f))
                    .border(2.dp, EmeraldMint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "User Avatar",
                    tint = EmeraldMint,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = user.displayName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = if (user.mobileNumber.isNotEmpty()) user.mobileNumber else "No phone registered",
                style = MaterialTheme.typography.bodyMedium,
                color = TextGray
            )
        }

        // Profile metrics list
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSlate),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Citizen Eco-Score Metrics",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))

                ProfileMetricItem(
                    icon = Icons.Filled.Star,
                    iconColor = PointsAmber,
                    label = "Points Balance",
                    value = "${user.pointsBalance} pts"
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(vertical = 10.dp))

                ProfileMetricItem(
                    icon = Icons.Filled.Check,
                    iconColor = EmeraldMint,
                    label = "Diverted Mass",
                    value = String.format("%.2f kg", user.totalDepositsWeightKg)
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(vertical = 10.dp))

                ProfileMetricItem(
                    icon = Icons.Filled.ThumbUp,
                    iconColor = EmeraldLight,
                    label = "Carbon Savings",
                    value = String.format("%.2f kg CO2", user.carbonOffsetKg)
                )
            }
        }

        // Toggle Button for Editing Form
        Button(
            onClick = { isEditing = !isEditing },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isEditing) Color.White.copy(alpha = 0.12f) else EmeraldMint
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = if (isEditing) Icons.Filled.Close else Icons.Filled.Edit,
                contentDescription = null,
                tint = if (isEditing) Color.White else DeepSlate
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isEditing) "Cancel Profile Editing" else "Edit Profile Details",
                fontWeight = FontWeight.Bold,
                color = if (isEditing) Color.White else DeepSlate
            )
        }

        // Animated entry and exit container for Profile Editing form
        AnimatedVisibility(
            visible = isEditing,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(350)) +
                    slideInVertically(animationSpec = androidx.compose.animation.core.tween(350)) { -it / 3 } +
                    scaleIn(initialScale = 0.92f, animationSpec = androidx.compose.animation.core.tween(350)),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(250)) +
                    slideOutVertically(animationSpec = androidx.compose.animation.core.tween(250)) { -it / 3 } +
                    scaleOut(targetScale = 0.92f, animationSpec = androidx.compose.animation.core.tween(250))
        ) {
            // Edit details editor card
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Edit Profile Details",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )

                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Display Name", color = TextGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldMint,
                            unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                            focusedLabelColor = EmeraldMint,
                            unfocusedLabelColor = TextGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email Address", color = TextGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldMint,
                            unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                            focusedLabelColor = EmeraldMint,
                            unfocusedLabelColor = TextGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editMobile,
                        onValueChange = { editMobile = it },
                        label = { Text("Mobile Number", color = TextGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldMint,
                            unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                            focusedLabelColor = EmeraldMint,
                            unfocusedLabelColor = TextGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { editBio = it },
                        label = { Text("Eco Bio & Motivation", color = TextGray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldMint,
                            unfocusedBorderColor = TextGray.copy(alpha = 0.3f),
                            focusedLabelColor = EmeraldMint,
                            unfocusedLabelColor = TextGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { 
                            onUpdateProfile(editName, editEmail, editMobile, editBio)
                            isEditing = false // Auto-close editing form to trigger beautiful exit animation
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = null, tint = DeepSlate)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Profile Changes", fontWeight = FontWeight.Bold, color = DeepSlate)
                    }
                }
            }
        }

        // Action controls
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("logout_button")
            ) {
                Icon(imageVector = Icons.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Disconnect Wallet & Log Out", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onReset,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGray),
                border = BorderStroke(1.dp, TextGray.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reset_button")
            ) {
                Icon(imageVector = Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Reset Sandbox Environment", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ProfileMetricItem(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextGray)
        }
        Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
    }
}

// --- SUB-COMPONENT: RECENT SUCCESS DEPOSIT POPUP DIALOG ---
@Composable
fun SuccessCelebrationDialog(
    deposit: DepositEntity,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSlate),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Success Badge with animated eco icons
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(EmeraldMint.copy(alpha = 0.15f))
                        .border(3.dp, EmeraldMint, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Success tick",
                        tint = EmeraldMint,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Deposit Succeeded!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "IoT scale registered telemetry successfully",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextGray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Stats ledger inside confirmation
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepSlate),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Smart Bin", style = MaterialTheme.typography.bodySmall, color = TextGray)
                            Text(text = deposit.binName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Measured Mass", style = MaterialTheme.typography.bodySmall, color = TextGray)
                            Text(text = String.format("%.2f kg", deposit.weightKg), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Class Type", style = MaterialTheme.typography.bodySmall, color = TextGray)
                            Text(text = deposit.wasteType, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = EmeraldMint)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Points Earned", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = PointsAmber)
                            Text(
                                text = "+${deposit.pointsEarned} PTS",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = PointsAmber
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dismiss_popup_button")
                ) {
                    Text(
                        text = "Awesome, Thank You!",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepSlate)
                    )
                }
            }
        }
    }
}

// --- SUB-COMPONENT: IOT SANDBOX HARDWARE SIMULATOR DIALOG ---
@Composable
fun IoTSimulatorDialog(
    bins: List<BinEntity>,
    onDismiss: () -> Unit,
    onSubmit: (String, Double, String) -> Unit
) {
    var selectedBin by remember { mutableStateOf(bins.firstOrNull()?.binId ?: "") }
    var weightSlider by remember { mutableStateOf(1.5f) } // default 1.5kg
    var selectedWasteType by remember { mutableStateOf("Organic Waste") }

    LaunchedEffect(selectedBin) {
        val bin = bins.find { it.binId == selectedBin }
        if (bin != null) {
            selectedWasteType = when (bin.type) {
                "Organic" -> "Organic Waste"
                "Recyclable" -> "Plastic / Non-Degradable"
                else -> "Organic Waste"
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSlate),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = "IoT Control",
                            tint = EmeraldMint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AWS IoT Smart Bin Simulator",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = TextGray)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Simulate dropping items onto the smart waste scale load cells. The bin validates the classification, calculates data, and transfers it to this app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextGray,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Target Bin Selection
                Text(
                    text = "1. TARGET PHYSICAL SMART DUSTBIN",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldMint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                // Render dynamic options in horizontal scrolling row or cards
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    bins.forEach { bin ->
                        val isSelected = selectedBin == bin.binId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) EmeraldMint.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.2f))
                                .border(1.dp, if (isSelected) EmeraldMint else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable { selectedBin = bin.binId }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = bin.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) EmeraldMint else Color.White
                                )
                                Text(text = "${bin.location} · Class: ${bin.type} · Fill: ${bin.fillPercent}%", style = MaterialTheme.typography.labelSmall, color = TextGray)
                            }
                            // Tick indicator
                            if (isSelected) {
                                Icon(imageVector = Icons.Filled.Check, contentDescription = null, tint = EmeraldMint, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Waste Classification Selection (Direct Validation Constraints)
                Text(
                    text = "2. WASTE CLASSIFICATION (APP VALIDATION)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldMint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                val wasteOptions = listOf(
                    "Organic Waste" to "Compostable, fully validated & rewarded",
                    "Plastic / Non-Degradable" to "Recyclable, fully validated & rewarded",
                    "Food Waste" to "Rejected, not validated",
                    "Metal Waste" to "Rejected, not validated"
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    wasteOptions.forEach { (option, subtitle) ->
                        val isSel = selectedWasteType == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) EmeraldMint.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.15f))
                                .border(1.dp, if (isSel) EmeraldMint.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                .clickable { selectedWasteType = option }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSel) EmeraldLight else Color.White
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (subtitle.contains("Rejected")) Color.Red.copy(alpha = 0.8f) else TextGray
                                )
                            }
                            RadioButton(
                                selected = isSel,
                                onClick = { selectedWasteType = option },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = EmeraldMint,
                                    unselectedColor = TextGray.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Scale weight slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "3. LOAD CELL SCALES (MEASURED WEIGHT)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldMint
                    )
                    Text(
                        text = String.format("%.2f kg", weightSlider),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Slider(
                    value = weightSlider,
                    onValueChange = { weightSlider = it },
                    valueRange = 0.1f..8.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldMint,
                        activeTrackColor = EmeraldMint,
                        inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_slider")
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Submit simulation trigger
                Button(
                    onClick = { onSubmit(selectedBin, weightSlider.toDouble(), selectedWasteType) },
                    enabled = selectedBin.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_deposit_button")
                ) {
                    Icon(imageVector = Icons.Filled.Check, contentDescription = null, tint = DeepSlate)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Transmit IoT scale data",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = DeepSlate)
                    )
                }
            }
        }
    }
}
