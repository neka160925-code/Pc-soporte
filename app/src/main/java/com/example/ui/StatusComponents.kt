package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PaymentInfo
import com.example.data.ServiceOrder
import com.example.data.ServiceStatus
import java.text.NumberFormat
import java.util.Locale
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberAmberContainer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.CyberPurpleContainer
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated

data class StatusVisualStyle(
    val color: Color,
    val containerColor: Color,
    val icon: ImageVector
)

fun ServiceStatus.visualStyle(): StatusVisualStyle {
    return when (this) {
        ServiceStatus.EN_DIAGNOSTICO -> StatusVisualStyle(
            color = CyberCyan,
            containerColor = CyberCyanContainer,
            icon = Icons.Filled.Search
        )
        ServiceStatus.EN_REPARACION -> StatusVisualStyle(
            color = CyberPurple,
            containerColor = CyberPurpleContainer,
            icon = Icons.Filled.Build
        )
        ServiceStatus.ESPERANDO_REFACCION -> StatusVisualStyle(
            color = CyberAmber,
            containerColor = CyberAmberContainer,
            icon = Icons.Filled.HourglassTop
        )
        ServiceStatus.LISTO_PARA_ENTREGA -> StatusVisualStyle(
            color = CyberNeonGreen,
            containerColor = CyberGreenContainer,
            icon = Icons.Filled.CheckCircle
        )
    }
}

@Composable
fun ServiceStatusBadge(
    status: ServiceStatus,
    modifier: Modifier = Modifier
) {
    val style = status.visualStyle()
    Surface(
        color = style.containerColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, style.color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = style.color,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun LiveServiceStatusBar(
    currentStatus: ServiceStatus,
    isTechnician: Boolean,
    onStatusSelected: (ServiceStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentStyle = currentStatus.visualStyle()
    Surface(
        color = CyberSurface,
        border = BorderStroke(1.dp, CyberBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = CyberNeonGreen,
                        shape = CircleShape,
                        modifier = Modifier.size(8.dp)
                    ) {}
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = if (isTechnician) {
                            "Estado del Servicio (toca para cambiar)"
                        } else {
                            "Estado del Servicio en vivo"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = currentStatus.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = currentStyle.color
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ServiceStatus.entries.forEach { step ->
                    val style = step.visualStyle()
                    val isSelected = step == currentStatus
                    val isCompletedOrCurrent = step.stepIndex <= currentStatus.stepIndex
                    val bgColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> style.color
                            isCompletedOrCurrent -> style.containerColor
                            else -> CyberSurfaceElevated
                        },
                        label = "status_bg"
                    )
                    val contentColor = when {
                        isSelected -> CyberBackground
                        isCompletedOrCurrent -> style.color
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        onClick = { if (isTechnician && step != currentStatus) onStatusSelected(step) },
                        enabled = isTechnician,
                        color = bgColor,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected || isCompletedOrCurrent) style.color.copy(alpha = 0.6f) else CyberBorder
                        ),
                        modifier = Modifier.testTag("status_step_${step.key.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = step.label,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatMxnPrice(amount: Double): String {
    val currency = NumberFormat.getCurrencyInstance(Locale("es", "MX"))
    return "${currency.format(amount)} MXN"
}

fun buildAppDownloadUrl(context: Context): String {
    val repo = try {
        context.getString(R.string.github_repo).trim().removePrefix("https://github.com/").trim('/')
    } catch (_: Exception) {
        ""
    }
    return if (repo.contains("/")) {
        "https://github.com/$repo/releases/latest"
    } else {
        "https://github.com"
    }
}

fun shareFullOrderSummary(
    context: Context,
    order: ServiceOrder,
    paymentInfo: PaymentInfo? = null,
    includePaymentInfo: Boolean = false
) {
    val serviceDetails = order.issueDescription?.trim()?.takeIf { it.isNotBlank() }
        ?: "Revisión y diagnóstico general"
    val priceText = order.finalPrice?.let { formatMxnPrice(it) }
        ?: "Por definir / En cotización"
    val downloadUrl = buildAppDownloadUrl(context)
    val checklistSummary = listOf(
        "Incluye cargador: ${if (order.hasCharger) "Sí" else "No"}",
        "Equipo enciende: ${if (order.powersOn) "Sí" else "No"}",
        "Pantalla sin estrelladuras: ${if (order.screenIntact) "Sí" else "No"}",
        "Tornillos completos: ${if (order.casingComplete) "Sí" else "No"}"
    ).joinToString(" | ")

    val message = buildString {
        appendLine("SoporteGL — Resumen de Orden de Servicio")
        appendLine()
        appendLine("Código de Orden: ${order.orderCode}")
        appendLine("Cliente: ${order.clientName}")
        appendLine("Equipo: ${order.deviceModel}")
        appendLine("Servicio a realizar: $serviceDetails")
        appendLine("Estado actual: ${order.statusEnum.label}")
        appendLine("Precio Final: $priceText")
        appendLine("Recepción física: $checklistSummary")
        if (!order.physicalNotes.isNullOrBlank()) {
            appendLine("Observaciones físicas: ${order.physicalNotes}")
        }
        if (order.hasClientSignature) {
            appendLine("✅ Orden Firmada por el Cliente (${formatSignedDateTime(order.signedAt ?: order.updatedAt ?: order.createdAt)})")
        }
        if (includePaymentInfo && paymentInfo != null && paymentInfo.hasCompleteBankDetails()) {
            appendLine()
            appendLine("Datos para Transferencia Bancaria:")
            appendLine("Banco: ${paymentInfo.bankName}")
            appendLine("Beneficiario: ${paymentInfo.beneficiaryName}")
            if (paymentInfo.clabe.isNotBlank()) {
                appendLine("CLABE: ${paymentInfo.clabe}")
            }
            if (paymentInfo.cardNumber.isNotBlank()) {
                appendLine("Tarjeta: ${paymentInfo.cardNumber}")
            }
        }
        appendLine()
        appendLine("Descarga la app SoporteGL para seguir tu orden en vivo:")
        append(downloadUrl)
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "SoporteGL - Orden ${order.orderCode}")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir Orden ${order.orderCode}"))
}

fun copyOrderCodeToClipboard(context: Context, orderCode: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Código de orden", orderCode))
}
