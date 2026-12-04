package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ServiceOrder
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import kotlin.random.Random

@Composable
fun CreateOrderDialog(
    initialSuggestedCode: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (clientName: String, deviceModel: String, issueDescription: String, preferredCode: String) -> Unit
) {
    var clientName by remember { mutableStateOf("") }
    var deviceModel by remember { mutableStateOf("") }
    var issueDescription by remember { mutableStateOf("") }
    var orderCode by remember(initialSuggestedCode) { mutableStateOf(initialSuggestedCode) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = CyberSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = "Registrar Nueva Orden",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = orderCode,
                    onValueChange = { orderCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(20) },
                    label = { Text("Código único de orden") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    trailingIcon = {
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
                    onValueChange = { issueDescription = it.take(300) },
                    label = { Text("Falla o diagnóstico inicial (opcional)") },
                    placeholder = { Text("Ej. Pantalla sin imagen y ventilador ruidoso") },
                    maxLines = 3,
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(clientName, deviceModel, issueDescription, orderCode)
                },
                enabled = !isSubmitting &&
                    clientName.isNotBlank() &&
                    deviceModel.isNotBlank() &&
                    orderCode.length >= 4,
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
                    Text("Crear Orden", fontWeight = FontWeight.Bold)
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
fun OrderCreatedShareDialog(
    order: ServiceOrder,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onOpenChat: () -> Unit,
    onDismiss: () -> Unit
) {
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onShare,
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
