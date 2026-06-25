package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.data.NotificationEntity
import com.example.data.PaymentLogEntity
import com.example.data.ReceiptEntity
import com.example.data.UnitEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUi(viewModel: ApartmentViewModel) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()

    if (!isLoggedIn) {
        LoginScreen(
            viewModel = viewModel,
            onLoginSuccess = { email ->
                viewModel.logInUser(email)
            }
        )
        return
    }

    val userRole by viewModel.currentUserRole.collectAsStateWithLifecycle()
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
    val selectedUnitId by viewModel.selectedUnitId.collectAsStateWithLifecycle()
    val operationMessage by viewModel.operationMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Observe DB counts
    val pendingReceipts by viewModel.pendingReceipts.collectAsStateWithLifecycle()
    val notifications by viewModel.allNotifications.collectAsStateWithLifecycle()
    
    val landlordNotificationCount = notifications.count { it.unitId == "LANDLORD" && !it.isRead }
    val currentTenantId by viewModel.currentTenantUnitId.collectAsStateWithLifecycle()
    val tenantNotificationCount = notifications.count { (it.unitId == currentTenantId || it.unitId == "ALL") && !it.isRead }

    // Quick Toast-like dialog for messages
    if (operationMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearOperationMessage() },
            title = { Text("Tracy Apartments") },
            text = { Text(operationMessage ?: "") },
            confirmButton = {
                Button(onClick = { viewModel.clearOperationMessage() }) {
                    Text("OK")
                }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth > 600.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "Tracy Apartments",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                "Property Management System",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        // User Role Switcher in Top Bar for Demo
                        RoleSwitcherDropdown(viewModel)
                    }
                )
            },
            bottomBar = {
                if (!isWide) {
                    BottomNavBar(
                        role = userRole,
                        activeScreen = activeScreen,
                        pendingReceiptsCount = pendingReceipts.size,
                        notificationCount = if (userRole == "LANDLORD") landlordNotificationCount else tenantNotificationCount,
                        onNavigate = { viewModel.navigateTo(it) }
                    )
                }
            }
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (isWide) {
                    // Left drawer / rail navigation on tablets/foldables
                    SideNavRail(
                        role = userRole,
                        activeScreen = activeScreen,
                        pendingReceiptsCount = pendingReceipts.size,
                        notificationCount = if (userRole == "LANDLORD") landlordNotificationCount else tenantNotificationCount,
                        onNavigate = { viewModel.navigateTo(it) }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    AnimatedContent(
                        targetState = activeScreen,
                        transitionSpec = {
                            fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                        },
                        label = "ScreenTransition"
                    ) { screen ->
                        if (userRole == "LANDLORD") {
                            when (screen) {
                                "DASHBOARD" -> LandlordDashboardScreen(viewModel)
                                "BILL_MANAGEMENT" -> LandlordBillDistributionScreen(viewModel)
                                "PAYMENT_VERIFICATION" -> LandlordReceiptVerificationScreen(viewModel)
                                "ALL_UNITS" -> LandlordAllUnitsScreen(viewModel)
                                "NOTIFICATIONS" -> LandlordNotificationsScreen(viewModel)
                                else -> LandlordDashboardScreen(viewModel)
                            }
                        } else {
                            when (screen) {
                                "DASHBOARD" -> TenantDashboardScreen(viewModel)
                                "UPLOAD_RECEIPT" -> TenantUploadProofScreen(viewModel)
                                "HISTORY" -> TenantHistoryScreen(viewModel)
                                "NOTIFICATIONS" -> TenantNotificationsScreen(viewModel)
                                else -> TenantDashboardScreen(viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoleSwitcherDropdown(viewModel: ApartmentViewModel) {
    val currentRole by viewModel.currentUserRole.collectAsStateWithLifecycle()
    val authenticatedRole by viewModel.authenticatedUserRole.collectAsStateWithLifecycle()
    val tenantUnitId by viewModel.currentTenantUnitId.collectAsStateWithLifecycle()
    val allUnits by viewModel.allUnits.collectAsStateWithLifecycle()

    var expanded by remember { mutableStateOf(false) }

    val activeUnit = allUnits.find { it.id == tenantUnitId }

    Box {
        Button(
            onClick = { expanded = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            modifier = Modifier
                .padding(end = 8.dp)
                .testTag("role_switcher")
        ) {
            Icon(Icons.Default.Person, contentDescription = "Switch User", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (currentRole == "LANDLORD") "Landlord" else "Tenant: ${activeUnit?.id ?: tenantUnitId}",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.width(4.dp))
            if (authenticatedRole != "TENANT") {
                Icon(Icons.Default.Settings, contentDescription = "Arrow Drop Down", modifier = Modifier.size(16.dp))
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (authenticatedRole != "TENANT") {
                DropdownMenuItem(
                    text = { Text("Landlord Mode (Admin)", fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Landlord") },
                    onClick = {
                        expanded = false
                        viewModel.switchUserRole("LANDLORD")
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("TENANTS SELECTION", style = MaterialTheme.typography.labelSmall, color = Color.Gray) },
                    enabled = false,
                    onClick = {}
                )
                // Show first few houses and shops as quick selects
                val demoTenants = listOf("H02", "H03", "H06", "S02", "S03", "S05")
                for (tid in demoTenants) {
                    val unit = allUnits.find { it.id == tid } ?: continue
                    DropdownMenuItem(
                        text = { Text("${unit.id} - ${unit.tenantName}") },
                        leadingIcon = { Icon(Icons.Default.Home, contentDescription = "Tenant") },
                        onClick = {
                            expanded = false
                            viewModel.switchUserRole("TENANT", tid)
                        }
                    )
                }
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text("Sign Out", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Default.Close, contentDescription = "Sign Out", tint = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    viewModel.logOutUser()
                }
            )
        }
    }
}

@Composable
fun BottomNavBar(
    role: String,
    activeScreen: String,
    pendingReceiptsCount: Int,
    notificationCount: Int,
    onNavigate: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("bottom_nav_bar"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            val navItemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            )

            if (role == "LANDLORD") {
                NavigationBarItem(
                    selected = activeScreen == "DASHBOARD",
                    onClick = { onNavigate("DASHBOARD") },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_landlord_home")
                )
                NavigationBarItem(
                    selected = activeScreen == "BILL_MANAGEMENT",
                    onClick = { onNavigate("BILL_MANAGEMENT") },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Bills") },
                    label = { Text("Bills", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_landlord_bills")
                )
                NavigationBarItem(
                    selected = activeScreen == "PAYMENT_VERIFICATION",
                    onClick = { onNavigate("PAYMENT_VERIFICATION") },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (pendingReceiptsCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = Color.White
                                    ) {
                                        Text(pendingReceiptsCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Verify Payments")
                        }
                    },
                    label = { Text("Verify", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_landlord_verify")
                )
                NavigationBarItem(
                    selected = activeScreen == "NOTIFICATIONS",
                    onClick = { onNavigate("NOTIFICATIONS") },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (notificationCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ) {
                                        Text(notificationCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    },
                    label = { Text("Alerts", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_landlord_alerts")
                )
            } else {
                NavigationBarItem(
                    selected = activeScreen == "DASHBOARD",
                    onClick = { onNavigate("DASHBOARD") },
                    icon = { Icon(Icons.Default.Home, contentDescription = "My Balance") },
                    label = { Text("Balance", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_tenant_dashboard")
                )
                NavigationBarItem(
                    selected = activeScreen == "UPLOAD_RECEIPT",
                    onClick = { onNavigate("UPLOAD_RECEIPT") },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Submit Proof") },
                    label = { Text("Upload Pay", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_tenant_upload")
                )
                NavigationBarItem(
                    selected = activeScreen == "HISTORY",
                    onClick = { onNavigate("HISTORY") },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "History Logs") },
                    label = { Text("Receipts", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_tenant_history")
                )
                NavigationBarItem(
                    selected = activeScreen == "NOTIFICATIONS",
                    onClick = { onNavigate("NOTIFICATIONS") },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (notificationCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ) {
                                        Text(notificationCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    },
                    label = { Text("Inbox", fontWeight = FontWeight.SemiBold) },
                    colors = navItemColors,
                    modifier = Modifier.testTag("nav_tenant_alerts")
                )
            }
        }
    }
}

@Composable
fun SideNavRail(
    role: String,
    activeScreen: String,
    pendingReceiptsCount: Int,
    notificationCount: Int,
    onNavigate: (String) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .testTag("side_navigation_rail")
    ) {
        val railItemColors = NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            indicatorColor = MaterialTheme.colorScheme.primaryContainer
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (role == "LANDLORD") {
            NavigationRailItem(
                selected = activeScreen == "DASHBOARD",
                onClick = { onNavigate("DASHBOARD") },
                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                label = { Text("Home", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
            NavigationRailItem(
                selected = activeScreen == "BILL_MANAGEMENT",
                onClick = { onNavigate("BILL_MANAGEMENT") },
                icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Distribute Water Bills") },
                label = { Text("Water bills", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
            NavigationRailItem(
                selected = activeScreen == "PAYMENT_VERIFICATION",
                onClick = { onNavigate("PAYMENT_VERIFICATION") },
                icon = {
                    BadgedBox(
                        badge = {
                            if (pendingReceiptsCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                ) {
                                    Text(pendingReceiptsCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Verify Payments")
                    }
                },
                label = { Text("Verify", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
            NavigationRailItem(
                selected = activeScreen == "NOTIFICATIONS",
                onClick = { onNavigate("NOTIFICATIONS") },
                icon = {
                    BadgedBox(
                        badge = {
                            if (notificationCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ) {
                                    Text(notificationCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                    }
                },
                label = { Text("Alerts", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
        } else {
            NavigationRailItem(
                selected = activeScreen == "DASHBOARD",
                onClick = { onNavigate("DASHBOARD") },
                icon = { Icon(Icons.Default.Home, contentDescription = "My Balance") },
                label = { Text("Balance", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
            NavigationRailItem(
                selected = activeScreen == "UPLOAD_RECEIPT",
                onClick = { onNavigate("UPLOAD_RECEIPT") },
                icon = { Icon(Icons.Default.Add, contentDescription = "Upload Receipt") },
                label = { Text("Upload", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
            NavigationRailItem(
                selected = activeScreen == "HISTORY",
                onClick = { onNavigate("HISTORY") },
                icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "History") },
                label = { Text("Ledger", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
            NavigationRailItem(
                selected = activeScreen == "NOTIFICATIONS",
                onClick = { onNavigate("NOTIFICATIONS") },
                icon = {
                    BadgedBox(
                        badge = {
                            if (notificationCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ) {
                                    Text(notificationCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                    }
                },
                label = { Text("Inbox", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = railItemColors
            )
        }
    }
}

// ==========================================
// LANDLORD SCREEN VIEWS
// ==========================================

@Composable
fun LandlordDashboardScreen(viewModel: ApartmentViewModel) {
    val allUnits by viewModel.allUnits.collectAsStateWithLifecycle()
    val allReceipts by viewModel.allReceipts.collectAsStateWithLifecycle()
    val analyticsFilter by viewModel.analyticsFilter.collectAsStateWithLifecycle()
    val selectedUnitId by viewModel.selectedUnitId.collectAsStateWithLifecycle()
    val allWaterBills by viewModel.allWaterBills.collectAsStateWithLifecycle()

    var showAddTenantDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Calculate analytics metrics
        val totalCollected = allReceipts.filter { it.status == "APPROVED" }.sumOf { it.amount } + 50000.0 // static original factor
    val totalRentBalance = allUnits.sumOf { it.rentBalance }
    val totalWaterBalance = allUnits.sumOf { it.waterBalance }
    val totalOutstanding = totalRentBalance + totalWaterBalance

    val collectionEfficiency = if (totalCollected + totalOutstanding == 0.0) 100f
    else ((totalCollected / (totalCollected + totalOutstanding)) * 100).toFloat()

    val countsPaidRent = allUnits.count { it.rentBalance == 0.0 }
    val countsUnpaidRent = allUnits.count { it.rentBalance > 0.0 }
    val countsPaidWater = allUnits.count { it.waterBalance == 0.0 }
    val countsUnpaidWater = allUnits.count { it.waterBalance > 0.0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome and Date Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Overview Studio",
                        fontWeight = FontWeight.Light,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tracy Apartments Control Board",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Houses: 12  •  Shops: 7  •  Total Units: 19",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Visual Custom Analytics Ring Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text(
                            "Revenue Collection Board",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Collected: KSh ${String.format("%,.0f", totalCollected)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Pending: KSh ${String.format("%,.0f", totalOutstanding)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Outst. Rent: KSh ${String.format("%,.0f", totalRentBalance)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            "Outst. Water: KSh ${String.format("%,.0f", totalWaterBalance)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    // Circular Progress Canvas Chart
                    Box(
                        modifier = Modifier
                            .weight(0.8f)
                            .aspectRatio(1f)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val strokeColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.surface
                        val efficiencyFraction = collectionEfficiency / 100f

                        val infiniteTransition = rememberInfiniteTransition(label = "efficiencyRing")
                        val rotation by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(6000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "efficiencyRot"
                        )

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Track
                            drawCircle(
                                color = trackColor,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                            // Stroke
                            drawArc(
                                color = strokeColor,
                                startAngle = -90f,
                                sweepAngle = 360f * efficiencyFraction,
                                useCenter = false,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${String.format("%.1f", collectionEfficiency)}%",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "LTD Performance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

        // Quick Filters Section
        item {
            Column {
                Text(
                    "Quick Analytics Filters",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipComponent(
                        selected = analyticsFilter == "ALL",
                        label = "All List (${allUnits.size})",
                        onClick = { viewModel.setAnalyticsFilter("ALL") }
                    )
                    FilterChipComponent(
                        selected = analyticsFilter == "RENT_PAID",
                        label = "Rent Cleared ($countsPaidRent)",
                        color = MaterialTheme.colorScheme.primary,
                        onClick = { viewModel.setAnalyticsFilter("RENT_PAID") }
                    )
                    FilterChipComponent(
                        selected = analyticsFilter == "RENT_UNPAID",
                        label = "Rent Pending ($countsUnpaidRent)",
                        color = MaterialTheme.colorScheme.error,
                        onClick = { viewModel.setAnalyticsFilter("RENT_UNPAID") }
                    )
                    FilterChipComponent(
                        selected = analyticsFilter == "WATER_PAID",
                        label = "Water Cleared ($countsPaidWater)",
                        color = MaterialTheme.colorScheme.primary,
                        onClick = { viewModel.setAnalyticsFilter("WATER_PAID") }
                    )
                    FilterChipComponent(
                        selected = analyticsFilter == "WATER_UNPAID",
                        label = "Water Pending ($countsUnpaidWater)",
                        color = MaterialTheme.colorScheme.error,
                        onClick = { viewModel.setAnalyticsFilter("WATER_UNPAID") }
                    )
                }
            }
        }

        // Units Listing Header the matching criteria
        item {
            Text(
                text = "Building Units (Houses & Shops)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Filter and compile units list
        val filteredUnits = when (analyticsFilter) {
            "RENT_PAID" -> allUnits.filter { it.rentBalance == 0.0 }
            "RENT_UNPAID" -> allUnits.filter { it.rentBalance > 0.0 }
            "WATER_PAID" -> allUnits.filter { it.waterBalance == 0.0 }
            "WATER_UNPAID" -> allUnits.filter { it.waterBalance > 0.0 }
            else -> allUnits
        }

        if (filteredUnits.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No units match this filter criteria.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        color = Color.Gray
                    )
                }
            }
        } else {
            items(filteredUnits) { unit ->
                UnitRowItem(unit = unit, onClick = { viewModel.selectUnit(unit.id) })
            }
        }
    }

    // Landlord Unit detail visual modal / dialog
    if (selectedUnitId != null) {
        val activeUnit = allUnits.find { it.id == selectedUnitId }
        val unitBillsByThis = allWaterBills.filter { it.unitId == selectedUnitId }
        val unitPaymentsByThis = allReceipts.filter { it.unitId == selectedUnitId }

        if (activeUnit != null) {
            Dialog(onDismissRequest = { viewModel.selectUnit(null) }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.85f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Title bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    activeUnit.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    "Tenant: ${activeUnit.tenantName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                            IconButton(onClick = { viewModel.selectUnit(null) }) {
                                Icon(Icons.Default.Close, contentDescription = "Close Dialog")
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        // Balance cards inside dialog
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (activeUnit.rentBalance > 0.0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Rent Balance", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        "KSh ${String.format("%,.0f", activeUnit.rentBalance)}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (activeUnit.waterBalance > 0.0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Water Balance", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        "KSh ${String.format("%,.0f", activeUnit.waterBalance)}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Quick info table
                        Text("Contact Info", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Phone", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                            Text(activeUnit.tenantPhone, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Monthly Rent Due", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                            Text("KSh ${String.format("%,.0f", activeUnit.rentAmount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Tenant Transaction History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (unitPaymentsByThis.isEmpty()) {
                                item {
                                    Text(
                                        "No historical payment submissions found.",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.Gray,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                                    )
                                }
                            } else {
                                items(unitPaymentsByThis) { payment ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    "${payment.paymentType} Payment",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Text(
                                                    "Ref: ${payment.reference}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Gray
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    "KSh ${String.format("%,.0f", payment.amount)}",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Text(
                                                    payment.status,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when (payment.status) {
                                                        "APPROVED" -> Color(0xFF1B5E20)
                                                        "REJECTED" -> Color.Red
                                                        else -> Color(0xFFE65100)
                                                    },
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Switch to Tenant View Button
                        Button(
                            onClick = {
                                viewModel.switchUserRole("TENANT", activeUnit.id)
                                viewModel.selectUnit(null)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Person, contentDescription = "View Tenant View")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Switch to Tenant View")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick buttons to Call or text
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { /* SMS trigger simulated */ },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Send Reminder")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Remind SMS")
                            }

                            Button(
                                onClick = {
                                    viewModel.navigateTo("BILL_MANAGEMENT")
                                    viewModel.selectUnit(null)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Water Bill")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Bill")
                            }
                        }
                    }
                }
            }
        }
    }

        // Floating Action Button to Register Tenant
        ExtendedFloatingActionButton(
            onClick = { showAddTenantDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = "Add Tenant") },
            text = { Text("Add Tenant", fontWeight = FontWeight.Bold) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .padding(bottom = 16.dp) // extra padding to clear navigation bar
                .testTag("add_tenant_fab")
        )
    }

    if (showAddTenantDialog) {
        AddTenantDialog(
            viewModel = viewModel,
            onDismiss = { showAddTenantDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTenantDialog(
    viewModel: ApartmentViewModel,
    onDismiss: () -> Unit
) {
    val allUnits by viewModel.allUnits.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var idNumber by remember { mutableStateOf("") }
    var selectedHouse by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var role by remember { mutableStateOf("TENANT") }
    
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    
    var isHouseDropdownExpanded by remember { mutableStateOf(false) }
    var isGenderDropdownExpanded by remember { mutableStateOf(false) }
    var isRoleDropdownExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!isSubmitting) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Tenant",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Register Account",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close dialog"
                        )
                    }
                }
                
                Text(
                    text = "Add new tenant or administrator. Email and national ID number will serve as their login credentials.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                
                HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))
                
                // Form Fields (Scrollable Column)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errorMessage != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }
                    
                    if (successMessage != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = successMessage ?: "",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    // Name Field
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("tenant_name_input"),
                        singleLine = true,
                        enabled = !isSubmitting
                    )

                    // Email Field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("tenant_email_input"),
                        singleLine = true,
                        enabled = !isSubmitting
                    )

                    // Phone Number Field
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("tenant_phone_input"),
                        placeholder = { Text("+2547XXXXXXXX") },
                        singleLine = true,
                        enabled = !isSubmitting
                    )

                    // ID Number Field
                    OutlinedTextField(
                        value = idNumber,
                        onValueChange = { idNumber = it },
                        label = { Text("National ID Number") },
                        leadingIcon = { Icon(Icons.Default.AccountBox, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("tenant_id_input"),
                        singleLine = true,
                        enabled = !isSubmitting
                    )

                    // House Assignment Dropdown
                    val isHouseRequired = role == "TENANT"
                    if (isHouseRequired) {
                        ExposedDropdownMenuBox(
                            expanded = isHouseDropdownExpanded,
                            onExpandedChange = { if (!isSubmitting) isHouseDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = if (selectedHouse.isNotBlank()) {
                                    val unit = allUnits.find { it.id == selectedHouse }
                                    "${unit?.id ?: selectedHouse} - ${unit?.name ?: ""}"
                                } else "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Assign House / Shop") },
                                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isHouseDropdownExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(),
                                enabled = !isSubmitting
                            )
                            ExposedDropdownMenu(
                                expanded = isHouseDropdownExpanded,
                                onDismissRequest = { isHouseDropdownExpanded = false }
                            ) {
                                allUnits.forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text("${unit.id} - ${unit.name} (${unit.tenantName})") },
                                        onClick = {
                                            selectedHouse = unit.id
                                            isHouseDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = "Not Applicable (Landlord / Admin)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Assign House / Shop") },
                            leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false
                        )
                    }

                    // Gender Field (Dropdown)
                    ExposedDropdownMenuBox(
                        expanded = isGenderDropdownExpanded,
                        onExpandedChange = { if (!isSubmitting) isGenderDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = gender,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Gender") },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isGenderDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            enabled = !isSubmitting
                        )
                        ExposedDropdownMenu(
                            expanded = isGenderDropdownExpanded,
                            onDismissRequest = { isGenderDropdownExpanded = false }
                        ) {
                            listOf("Male", "Female", "Other").forEach { g ->
                                DropdownMenuItem(
                                    text = { Text(g) },
                                    onClick = {
                                        gender = g
                                        isGenderDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Role Selection (Dropdown)
                    ExposedDropdownMenuBox(
                        expanded = isRoleDropdownExpanded,
                        onExpandedChange = { if (!isSubmitting) isRoleDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = if (role == "TENANT") "Tenant" else "Landlord / Admin",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Account Role") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isRoleDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            enabled = !isSubmitting
                        )
                        ExposedDropdownMenu(
                            expanded = isRoleDropdownExpanded,
                            onDismissRequest = { isRoleDropdownExpanded = false }
                        ) {
                            listOf("TENANT" to "Tenant", "LANDLORD" to "Landlord / Admin").forEach { (rCode, rName) ->
                                DropdownMenuItem(
                                    text = { Text(rName) },
                                    onClick = {
                                        role = rCode
                                        isRoleDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Submit Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        enabled = !isSubmitting
                    ) {
                        Text("Cancel")
                    }
                    
                    Button(
                        onClick = {
                            val isHouseRequired = role == "TENANT"
                            if (name.isBlank() || email.isBlank() || phone.isBlank() || idNumber.isBlank() || (isHouseRequired && selectedHouse.isBlank())) {
                                errorMessage = "Please fill out all required fields."
                                return@Button
                            }
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                                errorMessage = "Please enter a valid email address."
                                return@Button
                            }
                            
                            isSubmitting = true
                            errorMessage = null
                            
                            viewModel.addTenant(
                                name = name,
                                email = email,
                                phone = phone,
                                idNumber = idNumber,
                                houseId = if (isHouseRequired) selectedHouse else "LANDLORD",
                                gender = gender,
                                role = role
                            ) { success, msg ->
                                isSubmitting = false
                                if (success) {
                                    successMessage = "Registered successfully!"
                                    scope.launch {
                                        delay(1200)
                                        onDismiss()
                                    }
                                } else {
                                    errorMessage = msg
                                }
                            }
                        },
                        modifier = Modifier.weight(1.5f).testTag("tenant_submit_button"),
                        enabled = !isSubmitting
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Register Tenant")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterChipComponent(
    selected: Boolean,
    label: String,
    color: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .shadow(elevation = if (selected) 4.dp else 1.dp, shape = RoundedCornerShape(20.dp))
            .clickable { onClick() },
        color = if (selected) color else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun UnitRowItem(unit: UnitEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("unit_item_${unit.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Unit ID Badge icon
            Surface(
                color = if (unit.type == "HOUSE") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = unit.id,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Unit Tenant Details
            Column(modifier = Modifier.weight(1.2f)) {
                Text(
                    text = unit.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = unit.tenantName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Balances display
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(0.9f)
            ) {
                val totalBal = unit.rentBalance + unit.waterBalance
                if (totalBal > 0.0) {
                    Text(
                        "KSh ${String.format("%,.0f", totalBal)}",
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        "due",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Cleared status",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Cleared",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LandlordBillDistributionScreen(viewModel: ApartmentViewModel) {
    val allUnits by viewModel.allUnits.collectAsStateWithLifecycle()

    var selectedUnitIdForBill by remember { mutableStateOf("") }
    var selectedMonth by remember { mutableStateOf("June 2026") }
    var billingAmount by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Water Bill Distribution",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Submit individual monthly water bills directly into unit balances.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Target Unit select
                    Text("Select Unit to Bill", fontWeight = FontWeight.Bold)

                    // Standard horizontal grid selecting units for easy tap
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (unit in allUnits) {
                            FilterChip(
                                selected = selectedUnitIdForBill == unit.id,
                                onClick = { selectedUnitIdForBill = unit.id },
                                label = { Text(unit.id) }
                            )
                        }
                    }

                    if (selectedUnitIdForBill.isNotEmpty()) {
                        val targeted = allUnits.find { it.id == selectedUnitIdForBill }
                        Text(
                            "Tenant: ${targeted?.tenantName ?: ""} - Monthly Rent: KSh ${targeted?.rentAmount ?: 0.0}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider()

                    // 2. Billing Month select
                    Text("Billing Month", fontWeight = FontWeight.Bold)
                    val months = listOf("May 2026", "June 2026", "July 2026")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (m in months) {
                            ElevatedFilterChip(
                                selected = selectedMonth == m,
                                onClick = { selectedMonth = m },
                                label = { Text(m) }
                            )
                        }
                    }

                    HorizontalDivider()

                    // 3. Amount Field
                    OutlinedTextField(
                        value = billingAmount,
                        onValueChange = { billingAmount = it },
                        label = { Text("Water Consumption Amount (KSh)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_amount_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            val amt = billingAmount.toDoubleOrNull()
                            if (selectedUnitIdForBill.isEmpty()) {
                                viewModel.distributeWaterBill("", "", 0.0) // triggering validation error
                            } else if (amt == null || amt <= 0.0) {
                                // triggering invalid validation state
                            } else {
                                viewModel.distributeWaterBill(selectedUnitIdForBill, selectedMonth, amt)
                                billingAmount = "" // reset
                            }
                        },
                        enabled = selectedUnitIdForBill.isNotEmpty() && billingAmount.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("distribute_bill_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add bill")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Post & Notify Tenant", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun LandlordReceiptVerificationScreen(viewModel: ApartmentViewModel) {
    val pendingReceipts by viewModel.pendingReceipts.collectAsStateWithLifecycle()

    var activeVerifyReceiptId by remember { mutableStateOf<Int?>(null) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectionReasonText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Payment Proof Verifications",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Inspect bank slips and M-Pesa statements uploaded by tenants to authorize balance settlement.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        if (pendingReceipts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "No items",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Awesome! Verification Feed is clear.",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "There are no outstanding tenant payment slips awaiting review.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(pendingReceipts) { receipt ->
                val expanded = activeVerifyReceiptId == receipt.id

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_card_${receipt.id}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    "Unit: ${receipt.unitId} (${receipt.paymentType} Payment)",
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    "Uploaded by matching unit tenant",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                "KSh ${String.format("%,.0f", receipt.amount)}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Reference: ${receipt.reference}  •  Slip Source: ${receipt.bankName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.DarkGray
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (expanded) {
                            // High Fidelity simulated slip printer visual display
                            Surface(
                                color = Color(0xFFFBFBF9),
                                border = BorderStroke(1.dp, Color.LightGray),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        "RECEIPT EXTRACTED TEXT READOUT",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = receipt.scannedText,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = Color.DarkGray,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (receipt.receiptNotes.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            "Tenant Remarks: ${receipt.receiptNotes}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            // Interactive Verification Action buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.approveReceipt(receipt.id)
                                        activeVerifyReceiptId = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("approve_button_${receipt.id}")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Accept")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Approve Payment", fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        showRejectDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .testTag("reject_button_${receipt.id}")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Decline")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { activeVerifyReceiptId = receipt.id },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Slip & Verify Details")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRejectDialog) {
        val currentReceiptId = activeVerifyReceiptId ?: 0
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Reject Payment Proof") },
            text = {
                Column {
                    Text("State reason why payment proof is rejected. Tenant will be updated instantly.")
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rejectionReasonText,
                        onValueChange = { rejectionReasonText = it },
                        label = { Text("Rejection Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rejectReceipt(currentReceiptId, rejectionReasonText)
                        showRejectDialog = false
                        activeVerifyReceiptId = null
                        rejectionReasonText = ""
                    }
                ) {
                    Text("Decline Receipt")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun LandlordAllUnitsScreen(viewModel: ApartmentViewModel) {
    // Simple complementary view to lists
}

@Composable
fun LandlordNotificationsScreen(viewModel: ApartmentViewModel) {
    val notifications by viewModel.allNotifications.collectAsStateWithLifecycle()
    val landlordNotifications = notifications.filter { it.unitId == "LANDLORD" || it.unitId == "ALL" }

    LaunchedEffect(Unit) {
        viewModel.markCurrentNotificationsAsRead()
    }

    NotificationFeedBody(landlordNotifications)
}

// ==========================================
// TENANT SCREEN VIEWS
// ==========================================

@Composable
fun TenantDashboardScreen(viewModel: ApartmentViewModel) {
    val tenantUnit by viewModel.currentTenantUnit.collectAsStateWithLifecycle()
    val bills by viewModel.currentTenantWaterBills.collectAsStateWithLifecycle()
    val logs by viewModel.currentTenantPaymentLogs.collectAsStateWithLifecycle()

    val isMpesaLoading by viewModel.isMpesaLoading.collectAsStateWithLifecycle()

    var showMpesaDialog by remember { mutableStateOf(false) }
    var mpesaPaymentType by remember { mutableStateOf("RENT") }
    var mpesaPhoneNumber by remember { mutableStateOf("+254712345678") }
    var mpesaAmountToPay by remember { mutableStateOf("") }

    if (tenantUnit == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val unit = tenantUnit!!

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Tracy Tenant Studio",
                        fontWeight = FontWeight.Light,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Welcome, ${unit.tenantName}!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                    Text(
                        "Resident of ${unit.name} (${unit.type})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Balances Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rent_balance_card"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Rent Outstanding", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "KSh ${String.format("%,.2f", unit.rentBalance)}",
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (unit.rentBalance > 0.0) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Monthly Rent: KSh ${String.format("%,.0f", unit.rentAmount)}", fontSize = 10.sp)
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("water_balance_card"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Water Outstanding", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "KSh ${String.format("%,.2f", unit.waterBalance)}",
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (unit.waterBalance > 0.0) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("M-Pesa STK push enabled", fontSize = 10.sp)
                    }
                }
            }
        }

        // Quick Pay / STK Push launch
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "M-Pesa Express Instant Settlement",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Use Safaricom STK Push to clear outstanding invoice balances instantly on your cell phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.DarkGray
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isMpesaLoading) {
                        // Interactive custom step-progress bar representing active M-Pesa push API
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Waiting for M-Pesa Pin confirmation on phone...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                mpesaAmountToPay = if (unit.rentBalance > 0.0) {
                                    mpesaPaymentType = "RENT"
                                    unit.rentBalance.toString()
                                } else {
                                    mpesaPaymentType = "WATER"
                                    unit.waterBalance.toString()
                                }
                                mpesaPhoneNumber = "+254712345678"
                                showMpesaDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pay_mpesa_shortcut_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "STK Pay")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Clear Outstanding via M-Pesa", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Historical Log Table title
        item {
            Text(
                "My Action Ledger & logs",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (logs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        "You have no recent billing or collection operations tracked.",
                        modifier = Modifier.padding(20.dp),
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(logs) { log ->
                TenantLogLineItem(log)
            }
        }
    }

    if (showMpesaDialog) {
        AlertDialog(
            onDismissRequest = { showMpesaDialog = false },
            title = { Text("Lipa na M-Pesa (STK Express)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Trigger direct cash settlement from your Safaricom SIM card.", fontSize = 12.sp, color = Color.Gray)

                    // Type switches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = mpesaPaymentType == "RENT",
                            label = { Text("Rent") },
                            onClick = { mpesaPaymentType = "RENT" }
                        )
                        FilterChip(
                            selected = mpesaPaymentType == "WATER",
                            label = { Text("Water") },
                            onClick = { mpesaPaymentType = "WATER" }
                        )
                    }

                    OutlinedTextField(
                        value = mpesaPhoneNumber,
                        onValueChange = { mpesaPhoneNumber = it },
                        label = { Text("Safaricom Tel Number") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = mpesaAmountToPay,
                        onValueChange = { mpesaAmountToPay = it },
                        label = { Text("Amount (KSh)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = mpesaAmountToPay.toDoubleOrNull() ?: 0.0
                        if (amount > 0.0 && mpesaPhoneNumber.isNotEmpty()) {
                            viewModel.payViaMpesaSTK(amount, mpesaPaymentType, mpesaPhoneNumber)
                            showMpesaDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
                ) {
                    Text("STK Push Pay KSh $mpesaAmountToPay")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMpesaDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun TenantLogLineItem(log: PaymentLogEntity) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("log_${log.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = when (log.status) {
                    "SUCCESS" -> Color(0xFFE8F5E9)
                    "REJECTED" -> Color(0xFFFFEBEE)
                    else -> Color(0xFFFFF8E1)
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (log.status) {
                            "SUCCESS" -> Icons.Default.Check
                            "REJECTED" -> Icons.Default.Close
                            else -> Icons.Default.Refresh
                        },
                        contentDescription = "Status",
                        tint = when (log.status) {
                            "SUCCESS" -> Color(0xFF2E7D32)
                            "REJECTED" -> Color.Red
                            else -> Color(0xFFF57F17)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.description,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ref: ${log.reference}  •  Amount: KSh ${String.format("%,.0f", log.amount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun TenantUploadProofScreen(viewModel: ApartmentViewModel) {
    val tenantUnit by viewModel.currentTenantUnit.collectAsStateWithLifecycle()
    val isReceiptLoading by viewModel.isReceiptLoading.collectAsStateWithLifecycle()

    var paymentType by remember { mutableStateOf("RENT") }
    var inputAmount by remember { mutableStateOf("") }
    var inputRefCode by remember { mutableStateOf("") }
    var selectedBank by remember { mutableStateOf("Equity Bank Kenya") }
    var tenantRemarks by remember { mutableStateOf("") }

    if (tenantUnit == null) return

    val unit = tenantUnit!!

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Upload Payment Slip",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Submit bank transfer proofs or receipts from agent transactions for manual verification.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Payment Target Category", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = paymentType == "RENT",
                            label = { Text("Rent Balance") },
                            onClick = { paymentType = "RENT" }
                        )
                        FilterChip(
                            selected = paymentType == "WATER",
                            label = { Text("Water Bill Balance") },
                            onClick = { paymentType = "WATER" }
                        )
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = inputAmount,
                        onValueChange = { inputAmount = it },
                        label = { Text("Amount Clear (KSh)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_amount_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = inputRefCode,
                        onValueChange = { inputRefCode = it },
                        label = { Text("Deposit Reference / Txn Code") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_ref_input"),
                        singleLine = true
                    )

                    // Bank selection dropdown simulated
                    Column {
                        Text("Select Banker / Channel", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        listOf("Equity Bank Kenya", "KCB Bank", "Co-operative Bank", "Family Bank Agent", "E-Citizen Core").forEach { bank ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedBank = bank }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selectedBank == bank, onClick = { selectedBank = bank })
                                Text(bank, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = tenantRemarks,
                        onValueChange = { tenantRemarks = it },
                        label = { Text("Additional Remarks") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isReceiptLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    } else {
                        Button(
                            onClick = {
                                val amount = inputAmount.toDoubleOrNull() ?: 0.0
                                if (amount > 0.0 && inputRefCode.isNotEmpty()) {
                                    viewModel.submitReceiptProof(
                                        amount = amount,
                                        paymentType = paymentType,
                                        reference = inputRefCode,
                                        bankName = selectedBank,
                                        notes = tenantRemarks
                                    )
                                }
                            },
                            enabled = inputAmount.isNotEmpty() && inputRefCode.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_receipt_proof_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add slip icon")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Proof & Submit Slip", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TenantHistoryScreen(viewModel: ApartmentViewModel) {
    val receipts by viewModel.currentTenantReceipts.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "My Verified Receipts",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Browse recent payment proof submission states under audit.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        if (receipts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        "No historical transaction proofs uploaded yet.",
                        modifier = Modifier.padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = Color.Gray
                    )
                }
            }
        } else {
            items(receipts) { receipt ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    "${receipt.paymentType} Verification",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    "Code: ${receipt.reference}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                "KSh ${String.format("%,.0f", receipt.amount)}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Status: ${receipt.status}",
                            fontWeight = FontWeight.Bold,
                            color = when (receipt.status) {
                                "APPROVED" -> Color(0xFF2E7D32)
                                "REJECTED" -> Color.Red
                                else -> Color(0xFFF57F17)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )

                        if (receipt.rejectionReason != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Rejection Reason: ${receipt.rejectionReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TenantNotificationsScreen(viewModel: ApartmentViewModel) {
    val notifications by viewModel.currentTenantNotifications.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.markCurrentNotificationsAsRead()
    }

    NotificationFeedBody(notifications)
}

// ==========================================
// COMMON HELPERS
// ==========================================

@Composable
fun NotificationFeedBody(notifications: List<NotificationEntity>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Inbox Notifications",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Stay informed on bills, receipts audit status, and general landlord updates.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        if (notifications.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        "Your Inbox is empty.",
                        modifier = Modifier.padding(24.dp),
                        textAlign = TextAlign.Center,
                        color = Color.Gray
                    )
                }
            }
        } else {
            items(notifications) { alert ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (alert.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Alert icon",
                            tint = if (alert.isRead) Color.Gray else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                alert.title,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                alert.message,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
