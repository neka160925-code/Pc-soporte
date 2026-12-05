package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.ImageCompression
import com.example.data.PaymentInfo
import com.example.data.ServiceOrder
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReceptionChecklistSection(
    hasCharger: Boolean,
    onHasChargerChange: (Boolean) -> Unit,
    powersOn: Boolean,
    onPowersOnChange: (Boolean) -> Unit,
    screenIntact: Boolean,
    onScreenIntactChange: (Boolean) -> Unit,
    casingComplete: Boolean,
    onCasingCompleteChange: (Boolean) -> Unit,
    physicalNotes: String,
    onPhysicalNotesChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Checklist de Recepción Física",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = CyberCyan
        )

        ChecklistToggleRow(
            icon = Icons.Filled.BatteryChargingFull,
            label = "Incluye cargador",
            checked = hasCharger,
            onCheckedChange = onHasChargerChange,
            testTag = "checklist_charger"
        )
        ChecklistToggleRow(
            icon = Icons.Filled.PowerSettingsNew,
            label = "Equipo enciende",
            checked = powersOn,
            onCheckedChange = onPowersOnChange,
            testTag = "checklist_powers_on"
        )
        ChecklistToggleRow(
            icon = Icons.Filled.PhonelinkSetup,
            label = "Pantalla sin estrelladuras",
            checked = screenIntact,
            onCheckedChange = onScreenIntactChange,
            testTag = "checklist_screen_intact"
        )
        ChecklistToggleRow(
            icon = Icons.Filled.BuildCircle,
            label = "Tornillos completos",
            checked = casingComplete,
            onCheckedChange = onCasingCompleteChange,
            testTag = "checklist_casing_complete"
        )

        OutlinedTextField(
            value = physicalNotes,
            onValueChange = { onPhysicalNotesChange(it.take(300)) },
            label = { Text("Observaciones físicas (opcional)") },
            placeholder = { Text("Ej. Rayones en tapa, falta gomita inferior...") },
            maxLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberBorder,
                focusedContainerColor = CyberSurfaceElevated,
                unfocusedContainerColor = CyberSurfaceElevated
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("checklist_physical_notes")
        )
    }
}

@Composable
private fun ChecklistToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        color = if (checked) CyberGreenContainer.copy(alpha = 0.6f) else CyberSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) CyberNeonGreen.copy(alpha = 0.55f) else CyberBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) CyberNeonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = CyberNeonGreen,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkmarkColor = CyberBackground
                )
            )
        }
    }
}

@Composable
fun SignaturePadCard(
    strokes: List<List<Offset>>,
    existingSignatureBase64: String?,
    canvasSize: IntSize,
    onCanvasSizeChanged: (IntSize) -> Unit,
    onAddStroke: (List<Offset>) -> Unit,
    onClearSignature: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val existingBitmap = remember(existingSignatureBase64) {
        existingSignatureBase64?.let { ImageCompression.decodeBase64ToImageBitmap(it) }
    }
    val hasAnySignature = strokes.isNotEmpty() || activeStroke.isNotEmpty() || existingBitmap != null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Draw,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Firma Digital del Cliente",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberCyan
                )
            }

            TextButton(
                onClick = {
                    activeStroke = emptyList()
                    onClearSignature()
                },
                enabled = hasAnySignature,
                modifier = Modifier.testTag("clear_signature_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = "Borrar firma",
                    tint = if (hasAnySignature) CyberAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Borrar firma",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hasAnySignature) CyberAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            color = CyberBackground,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = if (hasAnySignature) CyberCyan else CyberBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(14.dp))
                .testTag("signature_pad_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (existingBitmap != null && strokes.isEmpty() && activeStroke.isEmpty()) {
                    Image(
                        bitmap = existingBitmap,
                        contentDescription = "Firma digital guardada",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { onCanvasSizeChanged(it) }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    activeStroke = listOf(startOffset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.isNotEmpty()) {
                                        onAddStroke(activeStroke)
                                        activeStroke = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    if (activeStroke.isNotEmpty()) {
                                        onAddStroke(activeStroke)
                                        activeStroke = emptyList()
                                    }
                                }
                            )
                        }
                ) {
                    val baselineY = size.height * 0.78f
                    drawLine(
                        color = CyberBorder.copy(alpha = 0.7f),
                        start = Offset(24f, baselineY),
                        end = Offset(size.width - 24f, baselineY),
                        strokeWidth = 2f
                    )

                    val allStrokes = if (activeStroke.isNotEmpty()) strokes + listOf(activeStroke) else strokes
                    allStrokes.forEach { pts ->
                        if (pts.size == 1) {
                            drawCircle(
                                color = CyberCyan,
                                radius = 3.5f,
                                center = pts.first()
                            )
                        } else if (pts.size > 1) {
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = CyberCyan,
                                style = Stroke(
                                    width = 6f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }

                if (!hasAnySignature) {
                    Text(
                        text = "Firme aquí con su dedo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceptionReceiptBlock(
    order: ServiceOrder,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChecklistStatusPill("Incluye cargador", order.hasCharger)
            ChecklistStatusPill("Equipo enciende", order.powersOn)
            ChecklistStatusPill("Pantalla sin estrelladuras", order.screenIntact)
            ChecklistStatusPill("Tornillos completos", order.casingComplete)
        }

        if (!order.physicalNotes.isNullOrBlank()) {
            Text(
                text = "Obs. físicas: ${order.physicalNotes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (order.hasClientSignature) {
            SignedOrderStampBanner(
                order = order,
                showSignatureImage = true,
                compact = false
            )
        } else {
            Surface(
                color = CyberAmberContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_signature_pending_badge")
            ) {
                Text(
                    text = "⏳ Pendiente de firma del cliente",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = CyberAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun SignedOrderStampBanner(
    order: ServiceOrder,
    showSignatureImage: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val signatureBitmap = remember(order.clientSignatureData) {
        order.clientSignatureData?.let { ImageCompression.decodeBase64ToImageBitmap(it) }
    }
    val signedTimestampText = remember(order.signedAt, order.updatedAt, order.createdAt) {
        formatSignedDateTime(order.signedAt ?: order.updatedAt ?: order.createdAt)
    }

    Surface(
        color = CyberGreenContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("order_signature_preview")
    ) {
        Column(modifier = Modifier.padding(if (compact) 8.dp else 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = CyberNeonGreen,
                        modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "✅ Orden Firmada por el Cliente",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyberNeonGreen
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Confirmada el $signedTimestampText",
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan
            )
            if (showSignatureImage && signatureBitmap != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = CyberBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        bitmap = signatureBitmap,
                        contentDescription = "Firma digital del cliente",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 58.dp else 86.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .padding(4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemoteOrderSignatureCard(
    order: ServiceOrder,
    isSubmitting: Boolean,
    onConfirmSignature: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var signatureStrokes by remember(order.orderCode) { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var signatureCanvasSize by remember(order.orderCode) { mutableStateOf(IntSize.Zero) }
    val hasStroke = signatureStrokes.isNotEmpty()
    val priceText = order.finalPrice?.let { formatMxnPrice(it) } ?: "Por definir / En cotización"

    Surface(
        color = CyberSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, CyberCyan.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("remote_order_signature_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CyberAmberContainer,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "RECEPCIÓN POR CONFIRMAR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyberAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = order.orderCode,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = CyberCyan
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Revisa y Firma tu Orden",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Verifica el resumen de recepción de tu equipo, el checklist físico y el precio antes de firmar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = CyberSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyberBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Equipo: ${order.deviceModel}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!order.issueDescription.isNullOrBlank()) {
                        Text(
                            text = "Servicio: ${order.issueDescription}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = CyberGreenContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Precio Final",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = priceText,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberNeonGreen
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Checklist de Recepción Física",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = CyberCyan
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChecklistStatusPill("Incluye cargador", order.hasCharger)
                    ChecklistStatusPill("Equipo enciende", order.powersOn)
                    ChecklistStatusPill("Pantalla sin estrelladuras", order.screenIntact)
                    ChecklistStatusPill("Tornillos completos", order.casingComplete)
                }
                if (!order.physicalNotes.isNullOrBlank()) {
                    Text(
                        text = "Obs. físicas: ${order.physicalNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SignaturePadCard(
                strokes = signatureStrokes,
                existingSignatureBase64 = null,
                canvasSize = signatureCanvasSize,
                onCanvasSizeChanged = { signatureCanvasSize = it },
                onAddStroke = { stroke ->
                    signatureStrokes = signatureStrokes + listOf(stroke)
                },
                onClearSignature = {
                    signatureStrokes = emptyList()
                }
            )

            androidx.compose.material3.Button(
                onClick = {
                    val encoded = encodeSignatureStrokesToBase64(
                        strokes = signatureStrokes,
                        canvasSize = signatureCanvasSize
                    )
                    if (!encoded.isNullOrBlank()) {
                        onConfirmSignature(encoded)
                    }
                },
                enabled = hasStroke && !isSubmitting,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = CyberNeonGreen,
                    contentColor = CyberBackground,
                    disabledContainerColor = CyberSurfaceElevated,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_confirm_sign_button")
            ) {
                if (isSubmitting) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = CyberBackground,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardando firma...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Confirmar y Firmar Orden",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemoteSignatureDialog(
    order: ServiceOrder,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmSignature: (String) -> Unit
) {
    var signatureStrokes by remember(order.orderCode) { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var signatureCanvasSize by remember(order.orderCode) { mutableStateOf(IntSize.Zero) }
    val hasStroke = signatureStrokes.isNotEmpty()
    val priceText = order.finalPrice?.let { formatMxnPrice(it) } ?: "Por definir / En cotización"

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = CyberSurface,
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 540.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Draw,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Firmar Orden ${order.orderCode}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Revisa el resumen de recepción de tu equipo y dibuja tu firma con el dedo para autorizar la orden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = CyberSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Equipo: ${order.deviceModel}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!order.issueDescription.isNullOrBlank()) {
                            Text(
                                text = "Servicio: ${order.issueDescription}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = CyberGreenContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Precio Final",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = priceText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyberNeonGreen
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Checklist de Recepción Física",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = CyberCyan
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChecklistStatusPill("Incluye cargador", order.hasCharger)
                        ChecklistStatusPill("Equipo enciende", order.powersOn)
                        ChecklistStatusPill("Pantalla sin estrelladuras", order.screenIntact)
                        ChecklistStatusPill("Tornillos completos", order.casingComplete)
                    }
                    if (!order.physicalNotes.isNullOrBlank()) {
                        Text(
                            text = "Obs. físicas: ${order.physicalNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SignaturePadCard(
                    strokes = signatureStrokes,
                    existingSignatureBase64 = null,
                    canvasSize = signatureCanvasSize,
                    onCanvasSizeChanged = { signatureCanvasSize = it },
                    onAddStroke = { stroke ->
                        signatureStrokes = signatureStrokes + listOf(stroke)
                    },
                    onClearSignature = {
                        signatureStrokes = emptyList()
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val encoded = encodeSignatureStrokesToBase64(
                        strokes = signatureStrokes,
                        canvasSize = signatureCanvasSize
                    )
                    if (!encoded.isNullOrBlank()) {
                        onConfirmSignature(encoded)
                    }
                },
                enabled = hasStroke && !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberNeonGreen,
                    contentColor = CyberBackground,
                    disabledContainerColor = CyberSurfaceElevated,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("client_confirm_sign_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = CyberBackground,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardando...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Confirmar y Firmar Orden", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun ClientOrderSummaryDialog(
    order: ServiceOrder,
    onShareOrder: () -> Unit,
    onShareReceipt: () -> Unit,
    onDismiss: () -> Unit
) {
    val priceText = order.finalPrice?.let { formatMxnPrice(it) } ?: "Por definir / En cotización"

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = CyberSurface,
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 540.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = CyberCyan
                )
                Text(
                    text = "Orden ${order.orderCode}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = CyberSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = order.deviceModel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!order.issueDescription.isNullOrBlank()) {
                            Text(
                                text = "Servicio: ${order.issueDescription}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Precio Final: $priceText",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CyberNeonGreen
                        )
                    }
                }

                ReceptionReceiptBlock(order = order)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            onDismiss()
                            onShareReceipt()
                        },
                        border = BorderStroke(1.dp, CyberNeonGreen.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Recibo", color = CyberNeonGreen, fontWeight = FontWeight.SemiBold)
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            onDismiss()
                            onShareOrder()
                        },
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Compartir", color = CyberCyan, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = CyberCyan)
            }
        }
    )
}

fun formatSignedDateTime(timestamp: com.google.firebase.Timestamp?): String {
    if (timestamp == null) return "Fecha registrada"
    val sdf = SimpleDateFormat("dd/MM/yyyy · HH:mm 'hrs'", Locale("es", "MX"))
    return sdf.format(timestamp.toDate())
}

@Composable
private fun ChecklistStatusPill(label: String, checked: Boolean) {
    Surface(
        color = if (checked) CyberGreenContainer else CyberAmberContainer,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            if (checked) CyberNeonGreen.copy(alpha = 0.4f) else CyberAmber.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.Close,
                contentDescription = null,
                tint = if (checked) CyberNeonGreen else CyberAmber,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (checked) CyberNeonGreen else CyberAmber
            )
        }
    }
}

fun encodeSignatureStrokesToBase64(
    strokes: List<List<Offset>>,
    canvasSize: IntSize
): String? {
    if (strokes.isEmpty() || canvasSize.width <= 0 || canvasSize.height <= 0) return null

    val targetW = 600
    val targetH = 220
    val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(AndroidColor.parseColor("#0A0F14"))

    val baselinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#243342")
        strokeWidth = 2f
    }
    canvas.drawLine(24f, targetH * 0.80f, targetW - 24f, targetH * 0.80f, baselinePaint)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#00B0FF")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    val scaleX = targetW.toFloat() / canvasSize.width.toFloat()
    val scaleY = targetH.toFloat() / canvasSize.height.toFloat()

    strokes.forEach { pts ->
        if (pts.size == 1) {
            val ptPaint = Paint(paint).apply { style = Paint.Style.FILL }
            canvas.drawCircle(pts[0].x * scaleX, pts[0].y * scaleY, 4f, ptPaint)
        } else if (pts.size > 1) {
            val path = AndroidPath().apply {
                moveTo(pts[0].x * scaleX, pts[0].y * scaleY)
                for (i in 1 until pts.size) {
                    lineTo(pts[i].x * scaleX, pts[i].y * scaleY)
                }
            }
            canvas.drawPath(path, paint)
        }
    }

    val pngOut = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
    var encoded = Base64.encodeToString(pngOut.toByteArray(), Base64.NO_WRAP)
    if (encoded.length > 130_000) {
        val jpgOut = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 78, jpgOut)
        encoded = Base64.encodeToString(jpgOut.toByteArray(), Base64.NO_WRAP)
    }
    bitmap.recycle()
    return encoded
}

fun shareVisualOrderReceipt(
    context: Context,
    order: ServiceOrder,
    paymentInfo: PaymentInfo? = null,
    includePaymentInfo: Boolean = false
) {
    val showPaymentSection = includePaymentInfo && paymentInfo != null && paymentInfo.hasCompleteBankDetails()
    val width = 1080
    val height = if (showPaymentSection) 1740 else 1480
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    val bgColor = AndroidColor.parseColor("#0A0F14")
    val cardColor = AndroidColor.parseColor("#131B24")
    val elevatedColor = AndroidColor.parseColor("#1A2532")
    val cyanColor = AndroidColor.parseColor("#00B0FF")
    val greenColor = AndroidColor.parseColor("#00E676")
    val amberColor = AndroidColor.parseColor("#FFB300")
    val textColor = AndroidColor.parseColor("#EBF4FA")
    val mutedColor = AndroidColor.parseColor("#92A6B8")
    val borderColor = AndroidColor.parseColor("#243342")

    canvas.drawColor(bgColor)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cardColor
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    val cyanBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cyanColor
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 54f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cyanColor
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedColor
        textSize = 26f
    }
    val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val greenValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = greenColor
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // Header bar
    val headerRect = RectF(48f, 48f, width - 48f, 220f)
    canvas.drawRoundRect(headerRect, 28f, 28f, cardPaint)
    canvas.drawRoundRect(headerRect, 28f, 28f, cyanBorderPaint)
    canvas.drawText("TechSoporte Lab", 84f, 124f, titlePaint)
    canvas.drawText("COMPROBANTE DIGITAL DE RECEPCIÓN", 84f, 174f, subtitlePaint)

    val codeBadge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = greenColor
        textSize = 40f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    canvas.drawText(order.orderCode, width - 84f, 128f, codeBadge)
    val dateLabel = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
    val formattedDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
    canvas.drawText(formattedDate, width - 84f, 174f, dateLabel)

    // Client & Service card
    val infoRect = RectF(48f, 250f, width - 48f, 640f)
    canvas.drawRoundRect(infoRect, 28f, 28f, cardPaint)
    canvas.drawRoundRect(infoRect, 28f, 28f, borderPaint)

    var y = 310f
    canvas.drawText("CLIENTE", 84f, y, labelPaint)
    y += 42f
    canvas.drawText(order.clientName.take(40), 84f, y, valuePaint)

    y += 58f
    canvas.drawText("EQUIPO", 84f, y, labelPaint)
    y += 42f
    canvas.drawText(order.deviceModel.take(48), 84f, y, valuePaint)

    y += 58f
    canvas.drawText("SERVICIO A REALIZAR / ESTADO: ${order.statusEnum.label}", 84f, y, labelPaint)
    y += 40f
    val serviceText = order.issueDescription?.trim()?.takeIf { it.isNotBlank() }
        ?: "Revisión y diagnóstico general"
    val wrappedLines = wrapReceiptText(serviceText, 54, 2)
    wrappedLines.forEach { line ->
        canvas.drawText(line, 84f, y, Paint(valuePaint).apply { textSize = 28f; typeface = Typeface.DEFAULT })
        y += 36f
    }

    val priceText = order.finalPrice?.let { formatMxnPrice(it) } ?: "Por definir / En cotización"
    canvas.drawText("PRECIO FINAL: $priceText", 84f, 608f, greenValuePaint)

    // Checklist card
    val checkRect = RectF(48f, 670f, width - 48f, 1020f)
    canvas.drawRoundRect(checkRect, 28f, 28f, cardPaint)
    canvas.drawRoundRect(checkRect, 28f, 28f, borderPaint)
    canvas.drawText("CHECKLIST DE INSPECCIÓN FÍSICA", 84f, 728f, subtitlePaint)

    val checklistItems = listOf(
        "Incluye cargador" to order.hasCharger,
        "Equipo enciende" to order.powersOn,
        "Pantalla sin estrelladuras" to order.screenIntact,
        "Tornillos completos" to order.casingComplete
    )
    var cy = 786f
    checklistItems.forEach { (itemLabel, ok) ->
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (ok) greenColor else amberColor
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val statusWord = if (ok) "SÍ ✓" else "NO ✗"
        canvas.drawText("• $itemLabel", 84f, cy, Paint(valuePaint).apply { textSize = 28f; typeface = Typeface.DEFAULT })
        markPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(statusWord, width - 84f, cy, markPaint)
        cy += 48f
    }

    val obsText = order.physicalNotes?.trim()?.takeIf { it.isNotBlank() }
    if (obsText != null) {
        canvas.drawText(
            "Obs: ${obsText.take(58)}",
            84f,
            992f,
            Paint(labelPaint).apply { color = textColor }
        )
    }

    // Signature box
    val sigRect = RectF(48f, 1050f, width - 48f, 1360f)
    val sigBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = elevatedColor }
    canvas.drawRoundRect(sigRect, 28f, 28f, sigBgPaint)
    canvas.drawRoundRect(sigRect, 28f, 28f, cyanBorderPaint)
    val sigHeader = if (order.hasClientSignature) {
        "FIRMA DE CONFORMIDAD · ${formatSignedDateTime(order.signedAt ?: order.updatedAt ?: order.createdAt)}"
    } else {
        "FIRMA DE CONFORMIDAD DEL CLIENTE"
    }
    canvas.drawText(sigHeader, 84f, 1106f, subtitlePaint)

    val decodedSig = order.clientSignatureData?.let { b64 ->
        try {
            val clean = b64.substringAfter("base64,", b64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
    if (decodedSig != null) {
        val targetRect = RectF(100f, 1130f, width - 100f, 1335f)
        canvas.drawBitmap(decodedSig, null, targetRect, null)
        decodedSig.recycle()
    } else {
        canvas.drawText("Pendiente de firma del cliente", 84f, 1230f, labelPaint)
    }

    // Payment Transfer Box (optional)
    if (showPaymentSection && paymentInfo != null) {
        val payRect = RectF(48f, 1390f, width - 48f, 1640f)
        canvas.drawRoundRect(payRect, 28f, 28f, cardPaint)
        val greenBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = greenColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(payRect, 28f, 28f, greenBorderPaint)
        canvas.drawText("DATOS BANCARIOS PARA TRANSFERENCIA", 84f, 1444f, subtitlePaint)
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = greenColor
            textSize = 32f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val infoPaint = Paint(valuePaint).apply { textSize = 27f; typeface = Typeface.DEFAULT }
        canvas.drawText("Banco: ${paymentInfo.bankName.take(36)}", 84f, 1492f, infoPaint)
        canvas.drawText("Beneficiario: ${paymentInfo.beneficiaryName.take(40)}", 84f, 1532f, infoPaint)
        var py = 1578f
        if (paymentInfo.clabe.isNotBlank()) {
            canvas.drawText("CLABE: ${paymentInfo.clabe}", 84f, py, monoPaint)
            py += 40f
        }
        if (paymentInfo.cardNumber.isNotBlank()) {
            canvas.drawText("Tarjeta: ${paymentInfo.cardNumber}", 84f, py, infoPaint)
        }
    }

    // Footer
    val footerPaint = Paint(labelPaint).apply { textAlign = Paint.Align.CENTER; textSize = 24f }
    canvas.drawText(
        "Seguimiento en vivo: ${buildAppDownloadUrl(context)}",
        width / 2f,
        if (showPaymentSection) 1696f else 1428f,
        footerPaint
    )

    val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
    val outFile = File(receiptsDir, "recibo_${order.orderCode}.png")
    FileOutputStream(outFile).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bitmap.recycle()

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Comprobante TechSoporte Lab - ${order.orderCode}")
        putExtra(
            Intent.EXTRA_TEXT,
            "Comprobante de recepción TechSoporte Lab (${order.orderCode}) — ${buildAppDownloadUrl(context)}"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Compartir Recibo ${order.orderCode}"))
}

private fun wrapReceiptText(text: String, maxChars: Int, maxLines: Int): List<String> {
    val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
    val lines = mutableListOf<String>()
    var current = StringBuilder()
    for (word in words) {
        if (current.isEmpty()) {
            current.append(word)
        } else if (current.length + 1 + word.length <= maxChars) {
            current.append(' ').append(word)
        } else {
            lines.add(current.toString())
            current = StringBuilder(word)
            if (lines.size >= maxLines) break
        }
    }
    if (current.isNotEmpty() && lines.size < maxLines) {
        lines.add(current.toString())
    }
    return lines
}
