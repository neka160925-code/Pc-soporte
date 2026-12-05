package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PaymentInfo
import com.example.data.ReceptionChecklist
import com.example.data.ServiceOrder
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberErrorContainer
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import kotlin.random.Random

@Composable
fun CreateOrderDialog(
    initialSuggestedCode: String,
    isSubmitting: Boolean,
    existingOrder: ServiceOrder? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        preferredCode: String,
        finalPrice: Double?,
        receptionChecklist: ReceptionChecklist
    ) -> Unit
) {
    val isEditMode = existingOrder != null
    var clientName by remember(existingOrder) { mutableStateOf(existingOrder?.clientName.orEmpty()) }
    var deviceModel by remember(existingOrder) { mutableStateOf(existingOrder?.deviceModel.orEmpty()) }
    var issueDescription by remember(existingOrder) { mutableStateOf(existingOrder?.issueDescription.orEmpty()) }
    var orderCode by remember(initialSuggestedCode, existingOrder) {
        mutableStateOf(existingOrder?.orderCode ?: initialSuggestedCode)
    }
    var priceInput by remember(existingOrder) {
        mutableStateOf(
            existingOrder?.finalPrice?.let { price ->
                if (price % 1.0 == 0.0) price.toInt().toString() else price.toString()
            }.orEmpty()
        )
    }

    var hasCharger by remember(existingOrder) { mutableStateOf(existingOrder?.hasCharger ?: false) }
    var powersOn by remember(existingOrder) { mutableStateOf(existingOrder?.powersOn ?: false) }
    var screenIntact by remember(existingOrder) { mutableStateOf(existingOrder?.screenIntact ?: false) }
    var casingComplete by remember(existingOrder) { mutableStateOf(existingOrder?.casingComplete ?: false) }
    var physicalNotes by remember(existingOrder) { mutableStateOf(existingOrder?.physicalNotes.orEmpty()) }

    var signatureStrokes by remember(existingOrder) { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var signatureCanvasSize by remember(existingOrder) { mutableStateOf(IntSize.Zero) }
    var preservedSignatureBase64 by remember(existingOrder) {
        mutableStateOf(existingOrder?.clientSignatureData)
    }

    val normalizedPrice = priceInput.trim().replace(',', '.').takeIf { it.isNotEmpty() }
    val parsedFinalPrice = normalizedPrice?.toDoubleOrNull()
    val isPriceValid = normalizedPrice == null || (parsedFinalPrice != null && parsedFinalPrice in 0.0..10_000_000.0)

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CyberSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CyberBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (isEditMode) "Editar Orden ${existingOrder?.orderCode}" else "Registrar Nueva Orden",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.padding(top = 12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = orderCode,
                        onValueChange = {
                            if (!isEditMode) {
                                orderCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(20)
                            }
                        },
                        enabled = !isEditMode,
                        label = { Text("Código único de orden") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        trailingIcon = {
                            if (!isEditMode) {
                                IconButton(
                                    onClick = {
                                        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                                        val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
                                        orderCode = "ORD-$suffix"
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Generar nuevo código",
                                        tint = CyberCyan
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_order_code_input")
                    )

                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it.take(80) },
                        label = { Text("Nombre del cliente") },
                        placeholder = { Text("Ej. Sofía Hernández") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_order_client_input")
                    )

                    OutlinedTextField(
                        value = deviceModel,
                        onValueChange = { deviceModel = it.take(100) },
                        label = { Text("Modelo de equipo") },
                        placeholder = { Text("Ej. Lenovo ThinkPad X1 / RTX 4060") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_order_device_input")
                    )

                    OutlinedTextField(
                        value = issueDescription,
                        onValueChange = { issueDescription = it.take(500) },
                        label = { Text("Servicio a realizar / diagnóstico y notas") },
                        placeholder = { Text("Ej. Limpieza interna, cambio de pasta térmica y SSD") },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_order_issue_input")
                    )

                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { input ->
                            val cleaned = input.replace(',', '.')
                            if (cleaned.count { it == '.' } <= 1 && cleaned.all { it.isDigit() || it == '.' }) {
                                priceInput = cleaned.take(10)
                            }
                        },
                        label = { Text("Precio Final ($ MXN)") },
                        placeholder = { Text("Ej. 850.00 (opcional)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AttachMoney,
                                contentDescription = null,
                                tint = CyberNeonGreen
                            )
                        },
                        singleLine = true,
                        isError = !isPriceValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberNeonGreen,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_order_price_input")
                    )

                    HorizontalDivider(color = CyberBorder)

                    ReceptionChecklistSection(
                        hasCharger = hasCharger,
                        onHasChargerChange = { hasCharger = it },
                        powersOn = powersOn,
                        onPowersOnChange = { powersOn = it },
                        screenIntact = screenIntact,
                        onScreenIntactChange = { screenIntact = it },
                        casingComplete = casingComplete,
                        onCasingCompleteChange = { casingComplete = it },
                        physicalNotes = physicalNotes,
                        onPhysicalNotesChange = { physicalNotes = it }
                    )

                    if (existingOrder != null && existingOrder.hasClientSignature) {
                        SignedOrderStampBanner(
                            order = existingOrder,
                            showSignatureImage = false,
                            compact = true
                        )
                    } else {
                        Text(
                            text = "Firma opcional en taller: si se deja vacía, el cliente podrá firmar de forma remota desde su app.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SignaturePadCard(
                        strokes = signatureStrokes,
                        existingSignatureBase64 = preservedSignatureBase64,
                        canvasSize = signatureCanvasSize,
                        onCanvasSizeChanged = { signatureCanvasSize = it },
                        onAddStroke = { stroke ->
                            preservedSignatureBase64 = null
                            signatureStrokes = signatureStrokes + listOf(stroke)
                        },
                        onClearSignature = {
                            signatureStrokes = emptyList()
                            preservedSignatureBase64 = null
                        }
                    )
                }

                Spacer(modifier = Modifier.padding(top = 14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting
                    ) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val finalSignature = encodeSignatureStrokesToBase64(
                                strokes = signatureStrokes,
                                canvasSize = signatureCanvasSize
                            ) ?: preservedSignatureBase64
                            onConfirm(
                                clientName,
                                deviceModel,
                                issueDescription,
                                orderCode,
                                parsedFinalPrice,
                                ReceptionChecklist(
                                    hasCharger = hasCharger,
                                    powersOn = powersOn,
                                    screenIntact = screenIntact,
                                    casingComplete = casingComplete,
                                    physicalNotes = physicalNotes,
                                    clientSignatureData = finalSignature
                                )
                            )
                        },
                        enabled = !isSubmitting &&
                            clientName.isNotBlank() &&
                            deviceModel.isNotBlank() &&
                            orderCode.length >= 4 &&
                            isPriceValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberNeonGreen,
                            contentColor = CyberBackground
                        ),
                        modifier = Modifier.testTag("create_order_confirm_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = CyberBackground,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (isEditMode) "Guardar Cambios" else "Crear Orden",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderCreatedShareDialog(
    order: ServiceOrder,
    paymentInfo: PaymentInfo? = null,
    onShare: (includePaymentInfo: Boolean) -> Unit,
    onShareReceipt: (includePaymentInfo: Boolean) -> Unit,
    onCopy: () -> Unit,
    onOpenChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasPaymentInfo = paymentInfo?.hasCompleteBankDetails() == true
    var includePaymentInfo by remember(hasPaymentInfo) { mutableStateOf(hasPaymentInfo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = CyberNeonGreen
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Orden Registrada", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Comparte este código único con ${order.clientName} para que pueda seguir el estado de su ${order.deviceModel} y chatear contigo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = CyberGreenContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CÓDIGO DE ACCESO",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberNeonGreen
                            )
                            Text(
                                text = order.orderCode,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copiar código",
                                tint = CyberNeonGreen
                            )
                        }
                    }
                }

                ReceptionReceiptBlock(order = order)

                if (hasPaymentInfo) {
                    Surface(
                        color = CyberSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Incluir datos de transferencia",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = paymentInfo?.bankName.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan
                                )
                            }
                            Switch(
                                checked = includePaymentInfo,
                                onCheckedChange = { includePaymentInfo = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CyberBackground,
                                    checkedTrackColor = CyberNeonGreen
                                )
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onShareReceipt(includePaymentInfo) },
                    border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.8f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_share_receipt_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = CyberNeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Compartir Recibo Visual",
                        color = CyberNeonGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onShare(includePaymentInfo) },
                        border = BorderStroke(1.dp, CyberCyan),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_share_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir", color = CyberCyan)
                    }

                    Button(
                        onClick = onOpenChat,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = CyberBackground
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_open_chat_button")
                    ) {
                        Text("Abrir Chat", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun ConvertInquiryToOrderDialog(
    inquiryOrder: ServiceOrder,
    suggestedFormalCode: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        clientName: String,
        deviceModel: String,
        issueDescription: String,
        finalPrice: Double,
        receptionChecklist: ReceptionChecklist,
        formalOrderCode: String
    ) -> Unit
) {
    var formalCode by remember(inquiryOrder.documentId, suggestedFormalCode) {
        mutableStateOf(suggestedFormalCode)
    }
    var clientName by remember(inquiryOrder.documentId) { mutableStateOf(inquiryOrder.clientName) }
    var deviceModel by remember(inquiryOrder.documentId) { mutableStateOf(inquiryOrder.deviceModel) }
    var issueDescription by remember(inquiryOrder.documentId) {
        mutableStateOf(inquiryOrder.issueDescription.orEmpty())
    }
    var priceInput by remember(inquiryOrder.documentId) {
        mutableStateOf(
            inquiryOrder.finalPrice?.let { price ->
                if (price % 1.0 == 0.0) price.toInt().toString() else price.toString()
            }.orEmpty()
        )
    }
    var hasCharger by remember(inquiryOrder.documentId) { mutableStateOf(inquiryOrder.hasCharger) }
    var powersOn by remember(inquiryOrder.documentId) { mutableStateOf(inquiryOrder.powersOn) }
    var screenIntact by remember(inquiryOrder.documentId) { mutableStateOf(inquiryOrder.screenIntact) }
    var casingComplete by remember(inquiryOrder.documentId) { mutableStateOf(inquiryOrder.casingComplete) }
    var physicalNotes by remember(inquiryOrder.documentId) { mutableStateOf(inquiryOrder.physicalNotes.orEmpty()) }

    val normalizedPrice = priceInput.trim().replace(',', '.')
    val parsedFinalPrice = normalizedPrice.toDoubleOrNull()
    val isPriceValid = parsedFinalPrice != null && parsedFinalPrice in 0.0..10_000_000.0
    val isCodeValid = formalCode.trim().startsWith("ORD-") && formalCode.trim().length >= 5
    val canConfirm = !isSubmitting &&
        clientName.isNotBlank() &&
        deviceModel.isNotBlank() &&
        issueDescription.isNotBlank() &&
        isCodeValid &&
        isPriceValid

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CyberSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = CyberNeonGreen,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Convertir a Orden Formal",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = CyberAmberContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = inquiryOrder.orderCode,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyberAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text("→", color = CyberCyan, fontWeight = FontWeight.Bold)
                            Surface(
                                color = CyberGreenContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = formalCode.ifBlank { "ORD-XXXX" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyberNeonGreen,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.padding(top = 12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = formalCode,
                        onValueChange = {
                            formalCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(20)
                        },
                        label = { Text("Código formal asignado (ORD-XXXX)") },
                        singleLine = true,
                        isError = !isCodeValid,
                        textStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
                                    val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
                                    formalCode = "ORD-$suffix"
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Generar otro código",
                                    tint = CyberCyan
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("convert_order_code_input")
                    )

                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it.take(80) },
                        label = { Text("Nombre del cliente") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("convert_order_client_input")
                    )

                    OutlinedTextField(
                        value = deviceModel,
                        onValueChange = { deviceModel = it.take(100) },
                        label = { Text("Equipo") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("convert_order_device_input")
                    )

                    OutlinedTextField(
                        value = issueDescription,
                        onValueChange = { issueDescription = it.take(500) },
                        label = { Text("Servicio a realizar") },
                        placeholder = { Text("Ej. Limpieza interna, cambio de pasta térmica e instalación de SSD") },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("convert_order_service_input")
                    )

                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { input ->
                            val cleaned = input.replace(',', '.')
                            if (cleaned.count { it == '.' } <= 1 && cleaned.all { it.isDigit() || it == '.' }) {
                                priceInput = cleaned.take(10)
                            }
                        },
                        label = { Text("Precio Final ($ MXN)") },
                        placeholder = { Text("Ej. 850.00") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AttachMoney,
                                contentDescription = null,
                                tint = CyberNeonGreen
                            )
                        },
                        singleLine = true,
                        isError = priceInput.isNotBlank() && !isPriceValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberNeonGreen,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("convert_order_price_input")
                    )

                    HorizontalDivider(color = CyberBorder)

                    ReceptionChecklistSection(
                        hasCharger = hasCharger,
                        onHasChargerChange = { hasCharger = it },
                        powersOn = powersOn,
                        onPowersOnChange = { powersOn = it },
                        screenIntact = screenIntact,
                        onScreenIntactChange = { screenIntact = it },
                        casingComplete = casingComplete,
                        onCasingCompleteChange = { casingComplete = it },
                        physicalNotes = physicalNotes,
                        onPhysicalNotesChange = { physicalNotes = it }
                    )

                    Text(
                        text = "Al guardar, se conservará todo el historial de mensajes y el cliente podrá firmar de conformidad en su pantalla.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                }

                Spacer(modifier = Modifier.padding(top = 14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting
                    ) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val price = parsedFinalPrice ?: return@Button
                            onConfirm(
                                clientName,
                                deviceModel,
                                issueDescription,
                                price,
                                ReceptionChecklist(
                                    hasCharger = hasCharger,
                                    powersOn = powersOn,
                                    screenIntact = screenIntact,
                                    casingComplete = casingComplete,
                                    physicalNotes = physicalNotes,
                                    clientSignatureData = null
                                ),
                                formalCode
                            )
                        },
                        enabled = canConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberNeonGreen,
                            contentColor = CyberBackground,
                            disabledContainerColor = CyberBorder,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("convert_inquiry_confirm_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = CyberBackground,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Convertir a Orden", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteOrderConfirmationDialog(
    order: ServiceOrder,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        containerColor = CyberSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Surface(
                color = CyberErrorContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyberError.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteForever,
                    contentDescription = null,
                    tint = CyberError,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Eliminar ${order.orderCode}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "¿Eliminar definitivamente esta orden y todo su historial? Esta acción no se puede deshacer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = CyberSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${order.clientName} · ${order.deviceModel}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CyberCyan
                        )
                        if (!order.issueDescription.isNullOrBlank()) {
                            Text(
                                text = order.issueDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberError,
                    contentColor = CyberBackground
                ),
                modifier = Modifier.testTag("confirm_delete_order_button")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = CyberBackground,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.testTag("cancel_delete_order_button")
            ) {
                Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
