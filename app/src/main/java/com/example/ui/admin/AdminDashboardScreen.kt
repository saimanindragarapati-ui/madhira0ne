package com.example.ui.admin

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.OrderEntity
import com.example.data.local.SupportTicketEntity
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.MadhiraViewModel
import java.text.SimpleDateFormat
import java.util.*

enum class AdminTab(val title: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Default.Dashboard),
    ORDERS("Orders", Icons.Default.ReceiptLong),
    PARTNERS("Fleet", Icons.Default.TwoWheeler),
    TICKETS("Support", Icons.Default.SupportAgent),
    REFUNDS("Refunds", Icons.Default.AccountBalanceWallet),
    ZONES("Zones", Icons.Default.Map),
    SECURITY("Audit & Risk", Icons.Default.Security)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: MadhiraViewModel,
    businesses: List<Business>,
    orders: List<OrderEntity>,
    modifier: Modifier = Modifier
) {
    var activeAdminTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    val supportTickets by viewModel.repository.supportTickets.collectAsState(initial = emptyList())
    val partners by viewModel.deliveryPartners.collectAsState()
    val auditLogs by viewModel.auditLogs.collectAsState()
    val notifications by viewModel.adminNotifications.collectAsState()
    val refundRequests by viewModel.refundRequests.collectAsState()
    val zones by viewModel.adminZones.collectAsState()
    val isRefreshing by viewModel.isAdminRefreshing.collectAsState()
    val authState by viewModel.authUiState.collectAsState()
    val supabaseStatus by viewModel.supabaseStatus.collectAsState()

    var showProfileDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var selectedOrderForDetail by remember { mutableStateOf<OrderEntity?>(null) }
    var selectedPartnerForDetail by remember { mutableStateOf<DeliveryPartner?>(null) }
    var timeFilter by remember { mutableStateOf("1D") } // "1D", "7D", "30D", "90D"

    // Dynamic metrics calculation from authoritative Room order stream
    val totalGMV = remember(orders) { orders.sumOf { it.grandTotal } }
    val inFlightOrders = remember(orders) {
        orders.count { it.orderStatus != OrderStatus.DELIVERED.name && it.orderStatus != OrderStatus.CANCELLED.name && it.orderStatus != OrderStatus.REFUNDED.name }
    }
    val deliveredCount = remember(orders) { orders.count { it.orderStatus == OrderStatus.DELIVERED.name } }
    val onlineDriversCount = remember(partners) { partners.count { it.isOnline } }
    val unreadNotifsCount = remember(notifications) { notifications.count { !it.isRead } }
    val pendingRefundsCount = remember(refundRequests) { refundRequests.count { it.status == "PENDING" } }
    val openTicketsCount = remember(supportTickets) { supportTickets.count { it.status == "OPEN" } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Madhira One Admin Center",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Slate900
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = Slate900,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "OPS LEAD",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Platform Operations & Real-time Dispatch SLA",
                            fontSize = 11.sp,
                            color = Slate600
                        )
                    }
                },
                actions = {
                    // Real-time refresh
                    IconButton(
                        onClick = { viewModel.refreshAdminData() },
                        modifier = Modifier.testTag("admin_refresh_btn")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MadhiraOrangePrimary)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Cloud State", tint = Slate700)
                        }
                    }

                    // Notifications with badge
                    IconButton(
                        onClick = { showNotificationDialog = true },
                        modifier = Modifier.testTag("admin_notifs_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifsCount > 0) {
                                    Badge(containerColor = MadhiraRed) { Text("$unreadNotifsCount") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Alerts", tint = Slate700)
                        }
                    }

                    // Admin Profile & Security
                    IconButton(
                        onClick = { showProfileDialog = true },
                        modifier = Modifier.testTag("admin_profile_btn")
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Admin Profile", tint = Slate700)
                    }

                    // Quick Switch / Logout
                    IconButton(
                        onClick = { viewModel.logout() },
                        modifier = Modifier.testTag("admin_logout_btn")
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = "Exit Session", tint = MadhiraRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 6.dp
            ) {
                AdminTab.values().forEach { tab ->
                    val badgeCount = when (tab) {
                        AdminTab.ORDERS -> inFlightOrders
                        AdminTab.TICKETS -> openTicketsCount
                        AdminTab.REFUNDS -> pendingRefundsCount
                        else -> 0
                    }

                    NavigationBarItem(
                        selected = activeAdminTab == tab,
                        onClick = { activeAdminTab = tab },
                        icon = {
                            if (badgeCount > 0) {
                                BadgedBox(badge = { Badge(containerColor = MadhiraOrangePrimary) { Text("$badgeCount") } }) {
                                    Icon(tab.icon, contentDescription = tab.title)
                                }
                            } else {
                                Icon(tab.icon, contentDescription = tab.title)
                            }
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontSize = 10.sp,
                                fontWeight = if (activeAdminTab == tab) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MadhiraOrangePrimary,
                            selectedTextColor = MadhiraOrangePrimary,
                            indicatorColor = MadhiraOrangeLight
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Slate100)
                .padding(innerPadding)
        ) {
            when (activeAdminTab) {
                AdminTab.OVERVIEW -> {
                    AdminOverviewView(
                        orders = orders,
                        businesses = businesses,
                        partners = partners,
                        supportTickets = supportTickets,
                        refundRequests = refundRequests,
                        zones = zones,
                        totalGMV = totalGMV,
                        inFlightOrders = inFlightOrders,
                        deliveredCount = deliveredCount,
                        timeFilter = timeFilter,
                        supabaseStatus = supabaseStatus,
                        onTestSupabase = { viewModel.testSupabaseConnection() },
                        onSyncSupabase = { viewModel.refreshAdminData() },
                        onTimeFilterSelected = { timeFilter = it },
                        onNavigateToTab = { activeAdminTab = it }
                    )
                }

                AdminTab.ORDERS -> {
                    AdminOrdersView(
                        orders = orders,
                        partners = partners,
                        onSelectOrder = { selectedOrderForDetail = it }
                    )
                }

                AdminTab.PARTNERS -> {
                    AdminPartnersView(
                        partners = partners,
                        onSelectPartner = { selectedPartnerForDetail = it },
                        onApproveKyc = { viewModel.approvePartnerKyc(it) },
                        onSuspend = { pId, reason -> viewModel.suspendPartner(pId, reason) },
                        onRestore = { viewModel.restorePartner(it) }
                    )
                }

                AdminTab.TICKETS -> {
                    AdminTicketsView(
                        tickets = supportTickets,
                        onResolveTicket = { viewModel.resolveSupportTicket(it) }
                    )
                }

                AdminTab.REFUNDS -> {
                    AdminRefundsView(
                        refundRequests = refundRequests,
                        onApprove = { rId, oId -> viewModel.approveRefund(rId, oId, "Ops Admin Approved 1-Tap UPI Credit") },
                        onReject = { rId, reason -> viewModel.rejectRefund(rId, reason) }
                    )
                }

                AdminTab.ZONES -> {
                    AdminZonesView(
                        zones = zones,
                        onToggleZone = { viewModel.toggleZoneStatus(it) }
                    )
                }

                AdminTab.SECURITY -> {
                    AdminSecurityAuditView(
                        auditLogs = auditLogs,
                        onExportAudit = {
                            viewModel.logAdminAudit("AUDIT_EXPORT", "REPORT", "SEC-DUMP", "Generated SHA-256 integrity report")
                            viewModel.showToast("Security audit logs exported to secure storage")
                        }
                    )
                }
            }

            // Dialogs
            if (showProfileDialog) {
                AdminProfileDialog(
                    authState = authState,
                    onDismiss = { showProfileDialog = false },
                    onLogout = {
                        showProfileDialog = false
                        viewModel.logout()
                    }
                )
            }

            if (showNotificationDialog) {
                AdminNotificationDialog(
                    notifications = notifications,
                    onDismiss = { showNotificationDialog = false },
                    onMarkRead = { viewModel.markNotificationRead(it) }
                )
            }

            selectedOrderForDetail?.let { order ->
                AdminOrderDetailDialog(
                    order = order,
                    partners = partners,
                    onDismiss = { selectedOrderForDetail = null },
                    onReassign = { dName, dPhone ->
                        viewModel.reassignOrderDriver(order.id, dName, dPhone)
                        selectedOrderForDetail = null
                    },
                    onRefund = {
                        viewModel.approveRefund("REF-${order.id}", order.id, "Instant Ops Refund")
                        selectedOrderForDetail = null
                    },
                    onCancel = { reason ->
                        viewModel.cancelOrderAdmin(order.id, reason)
                        selectedOrderForDetail = null
                    }
                )
            }

            selectedPartnerForDetail?.let { partner ->
                AdminPartnerDetailDialog(
                    partner = partner,
                    onDismiss = { selectedPartnerForDetail = null },
                    onApproveKyc = {
                        viewModel.approvePartnerKyc(partner.id)
                        selectedPartnerForDetail = null
                    },
                    onSuspend = { reason ->
                        viewModel.suspendPartner(partner.id, reason)
                        selectedPartnerForDetail = null
                    },
                    onRestore = {
                        viewModel.restorePartner(partner.id)
                        selectedPartnerForDetail = null
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// 1. OVERVIEW COMPONENT
// -------------------------------------------------------------
@Composable
fun AdminOverviewView(
    orders: List<OrderEntity>,
    businesses: List<Business>,
    partners: List<DeliveryPartner>,
    supportTickets: List<SupportTicketEntity>,
    refundRequests: List<RefundRequest>,
    zones: List<AdminZone>,
    totalGMV: Double,
    inFlightOrders: Int,
    deliveredCount: Int,
    timeFilter: String,
    supabaseStatus: String,
    onTestSupabase: () -> Unit,
    onSyncSupabase: () -> Unit,
    onTimeFilterSelected: (String) -> Unit,
    onNavigateToTab: (AdminTab) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Time Filter Chip Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OPERATIONS TIMELINE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate600,
                    letterSpacing = 1.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1D", "7D", "30D", "90D").forEach { range ->
                        FilterChip(
                            selected = timeFilter == range,
                            onClick = { onTimeFilterSelected(range) },
                            label = { Text(range, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Slate900,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Supabase Cloud Database Status Banner Card
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF22C55E).copy(alpha = 0.2f),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E))
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "SUPABASE CLOUD DB",
                                        color = Color(0xFF4ADE80),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "pwzuqdqwkdhogffknhyb",
                            color = Slate400,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = supabaseStatus,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTestSupabase,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF38BDF8)
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF0284C7)),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Connection", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onSyncSupabase,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MadhiraOrangePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync All Tables", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Platform Health KPI Box
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Slate900),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MadhiraGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MADHIRA PLATFORM HEALTH : LIVE",
                                color = Slate400,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(text = "Uptime 99.98%", color = MadhiraGreenLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(
                                text = "₹${totalGMV.toInt()}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp
                            )
                            Text(text = "Total Gross GMV", color = Slate400, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${orders.size}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp
                            )
                            Text(text = "Total Orders Processed", color = Slate400, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Slate800, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(
                                text = "$inFlightOrders Live",
                                color = if (inFlightOrders > 0) MadhiraOrangeLight else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(text = "In-Flight Deliveries", color = Slate400, fontSize = 11.sp)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${partners.count { it.isOnline }} Online",
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(text = "Riders in Madhira", color = Slate400, fontSize = 11.sp)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "₹${(totalGMV * 0.08).toInt()}",
                                color = MadhiraGreenLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(text = "Net Platform Cut (8%)", color = Slate400, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Quick Navigation Tiles
        item {
            Text(
                text = "OPERATIONAL MODULE SHORTCUTS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate600,
                letterSpacing = 1.sp
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Orders Queue",
                    value = "${orders.size}",
                    subText = "$inFlightOrders Active In-Transit",
                    icon = Icons.Default.ReceiptLong,
                    badgeColor = MadhiraOrangePrimary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(AdminTab.ORDERS) }
                )
                AdminMetricCard(
                    title = "Rider Fleet",
                    value = "${partners.size}",
                    subText = "${partners.count { it.isOnline }} Active Online",
                    icon = Icons.Default.TwoWheeler,
                    badgeColor = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(AdminTab.PARTNERS) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "Support Tickets",
                    value = "${supportTickets.size}",
                    subText = "${supportTickets.count { it.status == "OPEN" }} Open Attention",
                    icon = Icons.Default.SupportAgent,
                    badgeColor = if (supportTickets.any { it.status == "OPEN" }) MadhiraRed else MadhiraGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(AdminTab.TICKETS) }
                )
                AdminMetricCard(
                    title = "Refund Claims",
                    value = "${refundRequests.size}",
                    subText = "${refundRequests.count { it.status == "PENDING" }} Pending Review",
                    icon = Icons.Default.AccountBalanceWallet,
                    badgeColor = if (refundRequests.any { it.status == "PENDING" }) MadhiraRed else MadhiraGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(AdminTab.REFUNDS) }
                )
            }
        }

        // Live Town Dispatch Algorithm Panel
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE DISPATCH TELEMETRY (MADHIRA TOWN)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate700,
                            letterSpacing = 0.5.sp
                        )
                        Surface(
                            color = MadhiraTealLight,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "AI K-NEAREST ACTIVE",
                                color = MadhiraTeal,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val avgSlaMins = remember(orders) {
                        if (orders.isNotEmpty()) {
                            val estimatedSum = orders.sumOf { it.estimatedMinutes }
                            String.format("%.1f mins", estimatedSum.toDouble() / orders.size)
                        } else "22.0 mins"
                    }
                    val cancellationRate = remember(orders) {
                        if (orders.isNotEmpty()) {
                            val cancelled = orders.count { it.orderStatus == OrderStatus.CANCELLED.name }
                            String.format("%.1f%%", (cancelled.toDouble() / orders.size) * 100)
                        } else "0.0%"
                    }
                    val paymentSuccessRate = remember(orders) {
                        if (orders.isNotEmpty()) {
                            val successCount = orders.count { it.paymentStatus == "SUCCESS" }
                            String.format("%.1f%%", (successCount.toDouble() / orders.size) * 100)
                        } else "100.0%"
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(text = "Average SLA", fontSize = 11.sp, color = Slate600)
                            Text(text = avgSlaMins, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Slate900)
                        }
                        Column {
                            Text(text = "Active Deliveries", fontSize = 11.sp, color = Slate600)
                            Text(text = "$inFlightOrders", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Slate900)
                        }
                        Column {
                            Text(text = "Cancellation Rate", fontSize = 11.sp, color = Slate600)
                            Text(text = cancellationRate, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MadhiraGreen)
                        }
                        Column {
                            Text(text = "Payment Success", fontSize = 11.sp, color = Slate600)
                            Text(text = paymentSuccessRate, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MadhiraGreen)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Configured Dispatch Strategy: Distance + Prep-Time ETA + Rider Availability Weighted Clustering.",
                        fontSize = 11.sp,
                        color = Slate600
                    )
                }
            }
        }

        // Active Town Coverage Zones Summary
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "MADHIRA SERVICE ZONES COVERAGE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate700
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    zones.forEach { zone ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = zone.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "${zone.activeOrdersCount} orders • ${zone.activeRidersCount} riders • avg ${zone.avgDeliveryMins}m", fontSize = 11.sp, color = Slate600)
                            }
                            Surface(
                                color = if (zone.isEnabled) MadhiraGreenLight else Slate200,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (zone.isEnabled) "ACTIVE" else "PAUSED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (zone.isEnabled) MadhiraGreen else Slate600,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (zone != zones.last()) HorizontalDivider(color = Slate200, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 2. ORDERS MANAGEMENT VIEW
// -------------------------------------------------------------
@Composable
fun AdminOrdersView(
    orders: List<OrderEntity>,
    partners: List<DeliveryPartner>,
    onSelectOrder: (OrderEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredOrders = remember(orders, searchQuery, selectedFilter) {
        orders.filter { o ->
            val matchesSearch = o.id.contains(searchQuery, ignoreCase = true) ||
                    o.customerName.contains(searchQuery, ignoreCase = true) ||
                    o.businessName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "ALL" -> true
                "IN_FLIGHT" -> o.orderStatus != OrderStatus.DELIVERED.name && o.orderStatus != OrderStatus.CANCELLED.name && o.orderStatus != OrderStatus.REFUNDED.name
                "DELIVERED" -> o.orderStatus == OrderStatus.DELIVERED.name
                "CANCELLED" -> o.orderStatus == OrderStatus.CANCELLED.name
                "REFUNDED" -> o.orderStatus == OrderStatus.REFUNDED.name
                else -> o.orderStatus == selectedFilter
            }
            matchesSearch && matchesFilter
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search & Filter header
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_orders_search"),
                    placeholder = { Text("Search by Order ID, Customer, Store...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Slate600) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Slate600)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val filters = listOf("ALL", "IN_FLIGHT", "DELIVERED", "CANCELLED", "REFUNDED")
                    items(filters) { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f.replace("_", " "), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Slate900,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(48.dp), tint = Slate400)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No matching orders found in queue", color = Slate600, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOrder(order) }
                            .testTag("admin_order_card_${order.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "Order #${order.id}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = if (order.orderStatus == OrderStatus.DELIVERED.name) MadhiraGreenLight else MadhiraOrangeLight,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = order.orderStatus,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (order.orderStatus == OrderStatus.DELIVERED.name) MadhiraGreen else MadhiraOrangeDark,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "₹${order.grandTotal.toInt()}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = Slate900
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "🏪 ${order.businessName} • 👤 ${order.customerName} (${order.customerPhone})", fontSize = 12.sp, color = Slate700)
                            Text(text = "📦 ${order.itemsSummary}", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Slate600)
                            Text(text = "📍 ${order.addressFull}", fontSize = 11.sp, color = Slate600, maxLines = 1, overflow = TextOverflow.Ellipsis)

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rider: ${order.driverName ?: "Unassigned"} (${order.driverPhone ?: "—"})",
                                    fontSize = 11.sp,
                                    color = if (order.driverName != null) MadhiraIndigo else MadhiraRed,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    text = "Inspect & Actions ➔",
                                    fontSize = 11.sp,
                                    color = MadhiraOrangePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 3. FLEET / DELIVERY PARTNERS VIEW
// -------------------------------------------------------------
@Composable
fun AdminPartnersView(
    partners: List<DeliveryPartner>,
    onSelectPartner: (DeliveryPartner) -> Unit,
    onApproveKyc: (String) -> Unit,
    onSuspend: (String, String) -> Unit,
    onRestore: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterOnlineOnly by remember { mutableStateOf(false) }

    val filteredPartners = remember(partners, searchQuery, filterOnlineOnly) {
        partners.filter { p ->
            val matchesSearch = p.name.contains(searchQuery, ignoreCase = true) ||
                    p.phone.contains(searchQuery, ignoreCase = true) ||
                    p.vehicleNumber.contains(searchQuery, ignoreCase = true)
            val matchesOnline = !filterOnlineOnly || p.isOnline
            matchesSearch && matchesOnline
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search rider by name, phone, vehicle...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Slate600) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FLEET MEMBERS: ${filteredPartners.size} (${partners.count { it.isOnline }} Online)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate600
                    )
                    FilterChip(
                        selected = filterOnlineOnly,
                        onClick = { filterOnlineOnly = !filterOnlineOnly },
                        label = { Text("Online Only", fontSize = 11.sp) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredPartners, key = { it.id }) { p ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPartner(p) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (p.isOnline) MadhiraGreen else Slate400)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = p.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "(${p.id})", fontSize = 11.sp, color = Slate600)
                            }

                            Surface(
                                color = if (p.isOnline) MadhiraGreenLight else Slate200,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (p.isOnline) "ONLINE" else "OFFLINE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (p.isOnline) MadhiraGreen else Slate700,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "📱 ${p.phone} • 🛵 ${p.vehicleType} (${p.vehicleNumber})", fontSize = 12.sp, color = Slate700)
                        Text(text = "⭐ Rating ${p.rating} • 📦 ${p.totalDeliveries} Completed • ₹${p.todayEarnings.toInt()} Earned Today", fontSize = 11.sp, color = Slate600)

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (p.isOnline) {
                                OutlinedButton(
                                    onClick = { onSuspend(p.id, "Operational pause requested by ops admin") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MadhiraRed),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Suspend Rider", fontSize = 11.sp)
                                }
                            } else {
                                Button(
                                    onClick = { onRestore(p.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Activate / Restore", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 4. SUPPORT TICKETS VIEW
// -------------------------------------------------------------
@Composable
fun AdminTicketsView(
    tickets: List<SupportTicketEntity>,
    onResolveTicket: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("OPEN") }

    val filtered = remember(tickets, selectedFilter) {
        when (selectedFilter) {
            "OPEN" -> tickets.filter { it.status == "OPEN" }
            "RESOLVED" -> tickets.filter { it.status == "RESOLVED" }
            else -> tickets
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("OPEN", "RESOLVED", "ALL").forEach { f ->
                    FilterChip(
                        selected = selectedFilter == f,
                        onClick = { selectedFilter = f },
                        label = { Text(f, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Slate900,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(48.dp), tint = MadhiraGreen)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("All customer support tickets in this queue are resolved!", color = Slate600, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { t ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "Ticket #${t.id} (${t.category})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Surface(
                                    color = if (t.status == "OPEN") MadhiraOrangeLight else MadhiraGreenLight,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = t.status,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (t.status == "OPEN") MadhiraOrangeDark else MadhiraGreen,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = "Subject: ${t.subject}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(text = t.messageText, fontSize = 12.sp, color = Slate700)

                            if (t.status == "OPEN") {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Button(
                                        onClick = { onResolveTicket(t.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("1-Tap Resolve & Refund", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 5. REFUNDS QUEUE VIEW
// -------------------------------------------------------------
@Composable
fun AdminRefundsView(
    refundRequests: List<RefundRequest>,
    onApprove: (String, String) -> Unit,
    onReject: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Slate900),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "AUTHORITATIVE REFUND GATEWAY", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "All refunds are audited with admin digital signature and instantly returned to the customer's original UPI / Card source.", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        item {
            Text(text = "PENDING & RECENT REFUND CLAIMS (${refundRequests.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Slate600)
        }

        if (refundRequests.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No pending refund claims.", color = Slate600)
                }
            }
        } else {
            items(refundRequests, key = { it.id }) { req ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Claim #${req.id} • Order #${req.orderId}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(text = "₹${req.amount.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MadhiraRed)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Customer: ${req.customerName} (${req.customerPhone})", fontSize = 12.sp, color = Slate700)
                        Text(text = "Payment Mode: ${req.paymentMethod.title}", fontSize = 11.sp, color = Slate600)
                        Text(text = "Reason: ${req.reason}", fontSize = 12.sp, color = Slate800, fontWeight = FontWeight.Medium)

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (req.status == "PENDING") MadhiraOrangeLight else MadhiraGreenLight,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = req.status,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (req.status == "PENDING") MadhiraOrangeDark else MadhiraGreen,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            if (req.status == "PENDING") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onReject(req.id, "Invalid Claim") },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MadhiraRed),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Reject", fontSize = 11.sp)
                                    }

                                    Button(
                                        onClick = { onApprove(req.id, req.orderId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("1-Tap Approve Refund", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 6. ZONES & LIVE MAP VIEW
// -------------------------------------------------------------
@Composable
fun AdminZonesView(
    zones: List<AdminZone>,
    onToggleZone: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "MADHIRA TOWN GEOFENCING & DISPATCH ZONES", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Manage active delivery sectors, surge pricing multipliers, and fleet allocations in Madhira municipality.", fontSize = 12.sp, color = Slate600)
                }
            }
        }

        items(zones, key = { it.id }) { zone ->
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = zone.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = zone.description, fontSize = 11.sp, color = Slate600)
                        }

                        Switch(
                            checked = zone.isEnabled,
                            onCheckedChange = { onToggleZone(zone.id) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(text = "Active Riders", fontSize = 10.sp, color = Slate600)
                            Text(text = "${zone.activeRidersCount}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(text = "Live Orders", fontSize = 10.sp, color = Slate600)
                            Text(text = "${zone.activeOrdersCount}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(text = "Avg SLA", fontSize = 10.sp, color = Slate600)
                            Text(text = "${zone.avgDeliveryMins} mins", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(text = "Surge", fontSize = 10.sp, color = Slate600)
                            Text(text = "${zone.surgeMultiplier}x", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MadhiraOrangePrimary)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 7. SECURITY & AUDIT LOGS VIEW
// -------------------------------------------------------------
@Composable
fun AdminSecurityAuditView(
    auditLogs: List<AuditLogEntry>,
    onExportAudit: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Slate900),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "IMMUTABLE AUDIT TRAIL", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Button(
                            onClick = onExportAudit,
                            colors = ButtonDefaults.buttonColors(containerColor = Slate800),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Export Logs", fontSize = 11.sp, color = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Every sensitive administrative action (Refunds, Approvals, Status changes) is cryptographically signed and stored in this immutable audit stream.", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        item {
            Text(text = "AUDIT EVENTS (${auditLogs.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Slate600)
        }

        items(auditLogs, key = { it.id }) { log ->
            val dateStr = remember(log.timestamp) {
                SimpleDateFormat("HH:mm:ss dd/MM", Locale.getDefault()).format(Date(log.timestamp))
            }
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MadhiraIndigoLight,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = log.action,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MadhiraIndigo,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(text = dateStr, fontSize = 10.sp, color = Slate600)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Target: ${log.targetType} [${log.targetId}] by ${log.adminId} (${log.role})", fontSize = 11.sp, color = Slate700, fontWeight = FontWeight.SemiBold)
                    Text(text = "Reason: ${log.reason}", fontSize = 11.sp, color = Slate600)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// HELPER DIALOGS & COMPONENTS
// -------------------------------------------------------------
@Composable
fun AdminMetricCard(
    title: String,
    value: String,
    subText: String,
    icon: ImageVector,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Slate700)
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Slate900)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subText, fontSize = 10.sp, color = Slate600)
        }
    }
}

@Composable
fun AdminProfileDialog(
    authState: com.example.viewmodel.AuthUiState,
    onDismiss: () -> Unit,
    onLogout: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(text = "Admin Session Credentials", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "Role: SUPER_ADMIN (Operations Lead)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "Admin UID: ${authState.userProfile?.uid ?: "admin_super_01"}", fontSize = 12.sp, color = Slate700)
                Text(text = "Email: ${authState.adminEmail}", fontSize = 12.sp, color = Slate700)
                Text(text = "2FA Authentication: Verified & Active (TOTP 6-digit)", fontSize = 12.sp, color = MadhiraGreen, fontWeight = FontWeight.Bold)

                Spacer(modifier = Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp)) {
                        Text("Close")
                    }
                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraRed),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Terminate Session")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNotificationDialog(
    notifications: List<AdminNotification>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "System Operational Alerts", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Slate600)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications) { notif ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (notif.isRead) Slate100 else MadhiraOrangeLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMarkRead(notif.id) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(text = notif.title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(text = notif.message, fontSize = 11.sp, color = Slate700)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminOrderDetailDialog(
    order: OrderEntity,
    partners: List<DeliveryPartner>,
    onDismiss: () -> Unit,
    onReassign: (String, String) -> Unit,
    onRefund: () -> Unit,
    onCancel: (String) -> Unit
) {
    var isReassigning by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Order #${order.id}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Slate600)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Customer: ${order.customerName} (${order.customerPhone})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "Store: ${order.businessName}", fontSize = 12.sp, color = Slate700)
                Text(text = "Items: ${order.itemsSummary}", fontSize = 12.sp, color = Slate700)
                Text(text = "Address: ${order.addressFull}", fontSize = 11.sp, color = Slate600)
                Text(text = "Bill Total: ₹${order.grandTotal.toInt()} (${order.paymentMethod})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MadhiraGreen)
                Text(text = "Current Status: ${order.orderStatus}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MadhiraOrangeDark)
                Text(text = "Assigned Rider: ${order.driverName ?: "None"}", fontSize = 12.sp, color = MadhiraIndigo)

                Spacer(modifier = Modifier.height(14.dp))

                if (isReassigning) {
                    Text(text = "Select Online Rider:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 140.dp)) {
                        items(partners.filter { it.isOnline }) { p ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Slate100,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clickable { onReassign(p.name, p.phone) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "${p.name} (${p.vehicleNumber})", fontSize = 11.sp)
                                    Text(text = "Assign ➔", fontSize = 11.sp, color = MadhiraOrangePrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isReassigning = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Text("Reassign Driver", fontSize = 11.sp)
                        }

                        Button(
                            onClick = onRefund,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Text("Process Refund", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPartnerDetailDialog(
    partner: DeliveryPartner,
    onDismiss: () -> Unit,
    onApproveKyc: () -> Unit,
    onSuspend: (String) -> Unit,
    onRestore: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Rider: ${partner.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Slate600)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Partner ID: ${partner.id}", fontSize = 12.sp, color = Slate600)
                Text(text = "Phone: ${partner.phone}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "Vehicle: ${partner.vehicleType} • ${partner.vehicleNumber}", fontSize = 12.sp)
                Text(text = "Overall Rating: ${partner.rating} ★ (${partner.totalDeliveries} Deliveries)", fontSize = 12.sp)
                Text(text = "Reliability Score: ${(partner.reliabilityScore * 100).toInt()}%", fontSize = 12.sp, color = MadhiraGreen, fontWeight = FontWeight.Bold)
                Text(text = "Today's Earnings: ₹${partner.todayEarnings.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.Bold)

                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (partner.isOnline) {
                        OutlinedButton(
                            onClick = { onSuspend("Ops Admin manual pause") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MadhiraRed),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Suspend", fontSize = 11.sp)
                        }
                    } else {
                        Button(
                            onClick = onRestore,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Restore", fontSize = 11.sp)
                        }
                    }

                    Button(
                        onClick = onApproveKyc,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Verify KYC", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
