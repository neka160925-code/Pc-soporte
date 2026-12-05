package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PaymentInfo
import com.example.data.ReceptionChecklist
import com.example.data.ServiceCatalogItem
import com.example.data.ServiceOrder
import com.example.data.ServiceStatus
import com.example.data.UiState
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianDashboardScreen(
    ordersState: UiState<List<ServiceOrder>>,
    catalogState: UiState<List<ServiceCatalogItem>>,
    paymentInfo: PaymentInfo?,
    selectedFilter: ServiceStatus?,
    isCreatingOrder: Boolean,
    newlyCreatedOrder: ServiceOrder?,
    onSelectFilter: (ServiceStatus?) -> Unit,
    onOpenOrderChat: (String) -> Unit,
    onRequestSuggestedCode: suspend () -> String,
    onCreateOrder: (
        clientName: String,
        deviceModel: String,
        issue: String,
        preferredCode: String?,
        finalPrice: Double?,
        receptionChecklist: ReceptionChecklist,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateOrder: (
        order: ServiceOrder,
        clientName: String,
        deviceModel: String,
        issue: String,
        finalPrice: Double?,
        receptionChecklist: ReceptionChecklist,
        onDone: () -> Unit
    ) -> Unit,
    onSaveCatalogService: (ServiceCatalogItem, () -> Unit) -> Unit,
    onDeleteCatalogService: (String) -> Unit,
    onSavePaymentInfo: (String, String, String, String, () -> Unit) -> Unit,
    onDeleteOrder: (ServiceOrder) -> Unit,
    onDismissCreatedOrder: () -> Unit,
    onSwitchCodeClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showPaymentConfigDialog by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<ServiceOrder?>(null) }
    var orderPendingDeletion by remember { mutableStateOf<ServiceOrder?>(null) }
    var shareOptionsTarget by remember { mutableStateOf<Pair<ServiceOrder, ShareMode>?>(null) }
    var suggestedCode by remember { mutableStateOf("ORD-101") }

    Scaffold(
        containerColor = CyberBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.tech_panel_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (selectedTab == 0) {
                                "Órdenes activas en tiempo real"
                            } else {
                                "Configuración de precios y servicios"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberCyan
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showPaymentConfigDialog = true },
                        modifier = Modifier.testTag("tech_payment_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = "Datos de Pago",
                            tint = if (paymentInfo?.hasCompleteBankDetails() == true) {
                                CyberNeonGreen
                            } else {
                                CyberCyan
                            }
                        )
                    }
                    IconButton(
                        onClick = onSwitchCodeClick,
                        modifier = Modifier.testTag("tech_switch_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = stringResource(R.string.change_code),
                            tint = CyberCyan
                        )
                    }
                    IconButton(
                        onClick = onSignOutClick,
                        modifier = Modifier.testTag("tech_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.sign_out),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberBackground
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        scope.launch {
                            suggestedCode = onRequestSuggestedCode()
                            showCreateDialog = true
                        }
                    },
                    containerColor = CyberNeonGreen,
                    contentColor = CyberBackground,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("fab_new_order")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.tech_new_order_cd)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CyberSurface,
                    contentColor = CyberCyan,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = CyberNeonGreen
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                text = "Órdenes",
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        selectedContentColor = CyberNeonGreen,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("tech_tab_orders")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        text = {
                            Text(
                                text = "Catálogo de Servicios",
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        selectedContentColor = CyberCyan,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("tech_tab_catalog")
                    )
                }

                if (selectedTab == 1) {
                    ServiceCatalogPane(
                        catalogState = catalogState,
                        isTechnician = true,
                        isBusyAction = isCreatingOrder,
                        canRequestInChat = false,
                        onRequestService = {},
                        onSaveService = onSaveCatalogService,
                        onDeleteService = onDeleteCatalogService
                    )
                } else {
                when (ordersState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CyberCyan)
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = ordersState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val allOrders = ordersState.data
                        var showInquiriesOnly by remember { mutableStateOf(false) }
                        val inquiryCount = remember(allOrders) { allOrders.count { it.isInquiry } }
                        val filteredOrders = remember(allOrders, selectedFilter, showInquiriesOnly) {
                            allOrders.filter { order ->
                                val matchesInquiry = !showInquiriesOnly || order.isInquiry
                                val matchesStatus = selectedFilter == null || order.statusEnum == selectedFilter
                                matchesInquiry && matchesStatus
                            }
                        }
                        val totalUnread = allOrders.sumOf { it.unreadByTech }
                        val readyCount = allOrders.count { it.statusEnum == ServiceStatus.LISTO_PARA_ENTREGA }

                        // Metrics summary bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Activas",
                                value = allOrders.size.toString(),
                                accent = CyberCyan,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Sin leer",
                                value = totalUnread.toString(),
                                accent = if (totalUnread > 0) CyberNeonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Listos",
                                value = readyCount.toString(),
                                accent = CyberNeonGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Quick access banner to configure Datos de Pago
                        Surface(
                            onClick = { showPaymentConfigDialog = true },
                            color = CyberSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (paymentInfo?.hasCompleteBankDetails() == true) {
                                    CyberNeonGreen.copy(alpha = 0.55f)
                                } else {
                                    CyberCyan.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                                .testTag("tech_payment_banner_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountBalance,
                                        contentDescription = null,
                                        tint = if (paymentInfo?.hasCompleteBankDetails() == true) {
                                            CyberNeonGreen
                                        } else {
                                            CyberCyan
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Datos de Pago (Transferencia)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (paymentInfo?.hasCompleteBankDetails() == true) {
                                                "${paymentInfo.bankName} · ${paymentInfo.beneficiaryName}"
                                            } else {
                                                "Toca para registrar Banco, Beneficiario, CLABE y Tarjeta"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CyberCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = if (paymentInfo?.hasCompleteBankDetails() == true) "Editar" else "Configurar",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CyberNeonGreen
                                )
                            }
                        }

                        // Filter Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedFilter == null && !showInquiriesOnly,
                                onClick = {
                                    showInquiriesOnly = false
                                    onSelectFilter(null)
                                },
                                label = { Text("Todas (${allOrders.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyanContainer,
                                    selectedLabelColor = CyberCyan
                                ),
                                modifier = Modifier.testTag("filter_all")
                            )
                            FilterChip(
                                selected = showInquiriesOnly,
                                onClick = { showInquiriesOnly = !showInquiriesOnly },
                                label = { Text("Consultas ($inquiryCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberAmberContainer,
                                    selectedLabelColor = CyberAmber
                                ),
                                modifier = Modifier.testTag("filter_inquiries")
                            )
                            ServiceStatus.entries.forEach { status ->
                                val style = status.visualStyle()
                                FilterChip(
                                    selected = selectedFilter == status,
                                    onClick = {
                                        onSelectFilter(if (selectedFilter == status) null else status)
                                    },
                                    label = { Text(status.shortLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = style.containerColor,
                                        selectedLabelColor = style.color
                                    ),
                                    modifier = Modifier.testTag("filter_${status.key.lowercase()}")
                                )
                            }
                        }

                        if (filteredOrders.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        color = CyberSurface,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, CyberBorder),
                                        modifier = Modifier.size(72.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Inbox,
                                                contentDescription = null,
                                                tint = CyberCyan,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = if (allOrders.isEmpty()) {
                                            "Sin órdenes registradas aún"
                                        } else {
                                            "No hay equipos en esta etapa"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Presiona el botón + para registrar un cliente y generar su código único de soporte.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 6.dp,
                                    bottom = 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = filteredOrders,
                                    key = { it.documentId }
                                ) { order ->
                                    OrderSummaryCard(
                                        order = order,
                                        onClick = { onOpenOrderChat(order.documentId) },
                                        onEditClick = { editingOrder = order },
                                        onDeleteClick = { orderPendingDeletion = order },
                                        onShareReceiptClick = {
                                            if (paymentInfo?.hasCompleteBankDetails() == true) {
                                                shareOptionsTarget = order to ShareMode.VISUAL_RECEIPT
                                            } else {
                                                shareVisualOrderReceipt(
                                                    context = context,
                                                    order = order
                                                )
                                            }
                                        },
                                        onShareClick = {
                                            if (paymentInfo?.hasCompleteBankDetails() == true) {
                                                shareOptionsTarget = order to ShareMode.TEXT_SUMMARY
                                            } else {
                                                shareFullOrderSummary(
                                                    context = context,
                                                    order = order
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showPaymentConfigDialog) {
        PaymentInfoConfigDialog(
            initialInfo = paymentInfo,
            isSaving = isCreatingOrder,
            onDismiss = { showPaymentConfigDialog = false },
            onSave = { bank, beneficiary, clabe, card ->
                onSavePaymentInfo(bank, beneficiary, clabe, card) {
                    showPaymentConfigDialog = false
                }
            }
        )
    }

    val activeShareTarget = shareOptionsTarget
    if (activeShareTarget != null && paymentInfo != null) {
        val (targetOrder, initialMode) = activeShareTarget
        ShareOrderOptionsDialog(
            order = targetOrder,
            paymentInfo = paymentInfo,
            initialMode = initialMode,
            onDismiss = { shareOptionsTarget = null },
            onShareText = { includePay ->
                shareFullOrderSummary(
                    context = context,
                    order = targetOrder,
                    paymentInfo = paymentInfo,
                    includePaymentInfo = includePay
                )
            },
            onShareVisualReceipt = { includePay ->
                shareVisualOrderReceipt(
                    context = context,
                    order = targetOrder,
                    paymentInfo = paymentInfo,
                    includePaymentInfo = includePay
                )
            }
        )
    }

    if (showCreateDialog) {
        CreateOrderDialog(
            initialSuggestedCode = suggestedCode,
            isSubmitting = isCreatingOrder,
            onDismiss = { showCreateDialog = false },
            onConfirm = { clientName, deviceModel, issue, customCode, finalPrice, checklist ->
                onCreateOrder(clientName, deviceModel, issue, customCode, finalPrice, checklist) {
                    showCreateDialog = false
                }
            }
        )
    }

    val orderToEdit = editingOrder
    if (orderToEdit != null) {
        CreateOrderDialog(
            initialSuggestedCode = orderToEdit.orderCode,
            isSubmitting = isCreatingOrder,
            existingOrder = orderToEdit,
            onDismiss = { editingOrder = null },
            onConfirm = { clientName, deviceModel, issue, _, finalPrice, checklist ->
                onUpdateOrder(orderToEdit, clientName, deviceModel, issue, finalPrice, checklist) {
                    editingOrder = null
                }
            }
        )
    }

    if (newlyCreatedOrder != null) {
        OrderCreatedShareDialog(
            order = newlyCreatedOrder,
            paymentInfo = paymentInfo,
            onShare = { includePay ->
                shareFullOrderSummary(
                    context = context,
                    order = newlyCreatedOrder,
                    paymentInfo = paymentInfo,
                    includePaymentInfo = includePay
                )
            },
            onShareReceipt = { includePay ->
                shareVisualOrderReceipt(
                    context = context,
                    order = newlyCreatedOrder,
                    paymentInfo = paymentInfo,
                    includePaymentInfo = includePay
                )
            },
            onCopy = {
                copyOrderCodeToClipboard(context, newlyCreatedOrder.orderCode)
            },
            onOpenChat = {
                val docId = newlyCreatedOrder.documentId
                onDismissCreatedOrder()
                onOpenOrderChat(docId)
            },
            onDismiss = onDismissCreatedOrder
        )
    }

    val deleteTarget = orderPendingDeletion
    if (deleteTarget != null) {
        DeleteOrderConfirmationDialog(
            order = deleteTarget,
            isDeleting = isCreatingOrder,
            onDismiss = { orderPendingDeletion = null },
            onConfirmDelete = {
                orderPendingDeletion = null
                onDeleteOrder(deleteTarget)
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CyberSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CyberBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OrderSummaryCard(
    order: ServiceOrder,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onShareReceiptClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val checkedCount = listOf(
        order.hasCharger,
        order.powersOn,
        order.screenIntact,
        order.casingComplete
    ).count { it }
    val hasSignature = !order.clientSignatureData.isNullOrBlank()

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                order.unreadByTech > 0 -> CyberNeonGreen.copy(alpha = 0.65f)
                order.isInquiry -> CyberAmber.copy(alpha = 0.65f)
                else -> CyberBorder
            }
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.orderCode}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val codeAccent = if (order.isInquiry) CyberAmber else CyberCyan
                Surface(
                    color = CyberSurfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, codeAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = order.orderCode,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = codeAccent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (order.finalPrice != null) {
                        Surface(
                            color = CyberGreenContainer,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = formatMxnPrice(order.finalPrice),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberNeonGreen,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_order_${order.orderCode}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Eliminar orden ${order.orderCode}",
                            tint = CyberError.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.isInquiry) {
                    Surface(
                        color = CyberAmberContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.75f)),
                        modifier = Modifier.testTag("inquiry_badge_${order.orderCode}")
                    ) {
                        Text(
                            text = "CONSULTA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberAmber,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    ServiceStatusBadge(status = order.statusEnum)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = order.clientName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Computer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = order.deviceModel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!order.issueDescription.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = order.issueDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberCyan.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (order.isInquiry && checkedCount == 0 && !hasSignature) {
                Surface(
                    color = CyberAmberContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Consulta / Cotización previa · ${order.statusEnum.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = CyberSurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CyberBorder)
                        ) {
                            Text(
                                text = "Checklist: $checkedCount/4",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (!hasSignature) {
                            Surface(
                                color = CyberAmberContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "⏳ Pendiente de firma",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (hasSignature) {
                        SignedOrderStampBanner(
                            order = order,
                            showSignatureImage = true,
                            compact = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberSurfaceElevated, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = order.lastMessage.ifBlank { "Sin mensajes aún" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatShortTime(order.updatedAt ?: order.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (order.unreadByTech > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = CyberNeonGreen,
                            shape = CircleShape
                        ) {
                            Text(
                                text = order.unreadByTech.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberBackground,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    border = BorderStroke(1.dp, CyberBorder),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("edit_order_${order.orderCode}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar orden",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Editar", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onShareReceiptClick,
                    border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("share_receipt_${order.orderCode}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = "Recibo visual",
                        tint = CyberNeonGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Recibo", color = CyberNeonGreen, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onShareClick,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("share_code_${order.orderCode}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Compartir Orden",
                        tint = CyberCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Compartir", color = CyberCyan, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

fun formatShortTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Ahora"
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(timestamp.toDate())
}
