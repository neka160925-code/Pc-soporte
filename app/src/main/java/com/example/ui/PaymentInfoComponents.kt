package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PaymentInfo
import com.example.data.ServiceOrder
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import kotlinx.coroutines.delay

@Composable
fun PaymentInfoConfigDialog(
    initialInfo: PaymentInfo?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (bankName: String, beneficiaryName: String, clabe: String, cardNumber: String) -> Unit
) {
    var bankName by remember(initialInfo) { mutableStateOf(initialInfo?.bankName.orEmpty()) }
    var beneficiaryName by remember(initialInfo) { mutableStateOf(initialInfo?.beneficiaryName.orEmpty()) }
    var clabe by remember(initialInfo) { mutableStateOf(initialInfo?.clabe.orEmpty()) }
    var cardNumber by remember(initialInfo) { mutableStateOf(initialInfo?.cardNumber.orEmpty()) }

    val clabeDigits = clabe.filter { it.isDigit() }.take(18)
    val isClabeValid = clabeDigits.isEmpty() || clabeDigits.length == 18
    val canSave = !isSaving &&
        bankName.isNotBlank() &&
        beneficiaryName.isNotBlank() &&
        isClabeValid &&
        (clabeDigits.length == 18 || cardNumber.trim().length >= 4)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CyberSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = CyberCyanContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Datos Bancarios (Transferencia)",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Visible para tus clientes al solicitar pago",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it.take(60) },
                        label = { Text("Banco") },
                        placeholder = { Text("Ej. BBVA / Santander / Nu / Mercado Pago") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = CyberCyan
                            )
                        },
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
                            .testTag("payment_bank_input")
                    )

                    OutlinedTextField(
                        value = beneficiaryName,
                        onValueChange = { beneficiaryName = it.take(80) },
                        label = { Text("Nombre del Beneficiario") },
                        placeholder = { Text("Ej. Gabriel López / TechSoporte Lab") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = CyberCyan
                            )
                        },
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
                            .testTag("payment_beneficiary_input")
                    )

                    OutlinedTextField(
                        value = clabeDigits,
                        onValueChange = { input ->
                            clabe = input.filter { it.isDigit() }.take(18)
                        },
                        label = { Text("CLABE Interbancaria (18 dígitos)") },
                        placeholder = { Text("012180001234567890") },
                        supportingText = {
                            Text(
                                text = "${clabeDigits.length}/18 dígitos",
                                color = if (clabeDigits.length == 18) {
                                    CyberNeonGreen
                                } else if (!isClabeValid) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        },
                        isError = !isClabeValid,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberNeonGreen,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_clabe_input")
                    )

                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { input ->
                            cardNumber = input.filter { it.isDigit() || it == ' ' }.take(24)
                        },
                        label = { Text("Número de Tarjeta (opcional)") },
                        placeholder = { Text("Ej. 4152 3134 5678 9012") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.CreditCard,
                                contentDescription = null,
                                tint = CyberNeonGreen
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder,
                            focusedContainerColor = CyberSurfaceElevated,
                            unfocusedContainerColor = CyberSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_card_input")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving
                    ) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(bankName, beneficiaryName, clabeDigits, cardNumber)
                        },
                        enabled = canSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberNeonGreen,
                            contentColor = CyberBackground
                        ),
                        modifier = Modifier.testTag("payment_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = CyberBackground,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Guardar Datos", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentTransferCard(
    bankName: String,
    beneficiaryName: String,
    clabe: String?,
    cardNumber: String?,
    senderLabel: String? = null,
    timestampLabel: String? = null,
    onClabeCopied: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var clabeJustCopied by remember { mutableStateOf(false) }
    var cardJustCopied by remember { mutableStateOf(false) }

    LaunchedEffect(clabeJustCopied) {
        if (clabeJustCopied) {
            delay(2200)
            clabeJustCopied = false
        }
    }
    LaunchedEffect(cardJustCopied) {
        if (cardJustCopied) {
            delay(2200)
            cardJustCopied = false
        }
    }

    val cleanClabe = clabe?.filter { it.isDigit() }.orEmpty()
    val cleanCard = cardNumber?.trim().orEmpty()

    Surface(
        color = CyberSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, CyberCyan.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = CyberCyanContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "DATOS PARA TRANSFERENCIA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberCyan
                        )
                        if (!senderLabel.isNullOrBlank()) {
                            Text(
                                text = "Enviado por $senderLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (!timestampLabel.isNullOrBlank()) {
                    Text(
                        text = timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = CyberSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyberBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentDetailRow(label = "Banco", value = bankName)
                    PaymentDetailRow(label = "Beneficiario", value = beneficiaryName)

                    if (cleanClabe.isNotEmpty()) {
                        HorizontalDivider(color = CyberBorder.copy(alpha = 0.6f))
                        Text(
                            text = "CLABE Interbancaria",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = cleanClabe.chunked(4).joinToString(" "),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CyberNeonGreen
                        )
                    }

                    if (cleanCard.isNotEmpty()) {
                        HorizontalDivider(color = CyberBorder.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Número de Tarjeta",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = cleanCard,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(cleanCard.replace(" ", "")))
                                    cardJustCopied = true
                                    onClabeCopied("Tarjeta copiada al portapapeles")
                                },
                                modifier = Modifier.testTag("copy_card_button")
                            ) {
                                Icon(
                                    imageVector = if (cardJustCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copiar número de tarjeta",
                                    tint = if (cardJustCopied) CyberNeonGreen else CyberCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (cleanClabe.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(cleanClabe))
                        clabeJustCopied = true
                        onClabeCopied("CLABE copiada al portapapeles")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (clabeJustCopied) CyberGreenContainer else CyberNeonGreen,
                        contentColor = if (clabeJustCopied) CyberNeonGreen else CyberBackground
                    ),
                    border = if (clabeJustCopied) BorderStroke(1.dp, CyberNeonGreen) else null,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_clabe_button")
                ) {
                    Icon(
                        imageVector = if (clabeJustCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (clabeJustCopied) "¡CLABE Copiada!" else "Copiar CLABE",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class ShareMode {
    TEXT_SUMMARY,
    VISUAL_RECEIPT
}

@Composable
fun ShareOrderOptionsDialog(
    order: ServiceOrder,
    paymentInfo: PaymentInfo,
    initialMode: ShareMode,
    onDismiss: () -> Unit,
    onShareText: (includePaymentInfo: Boolean) -> Unit,
    onShareVisualReceipt: (includePaymentInfo: Boolean) -> Unit
) {
    var includePaymentInfo by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (initialMode == ShareMode.VISUAL_RECEIPT) {
                        Icons.Filled.ReceiptLong
                    } else {
                        Icons.Filled.Share
                    },
                    contentDescription = null,
                    tint = CyberCyan
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (initialMode == ShareMode.VISUAL_RECEIPT) {
                        "Compartir Recibo Visual"
                    } else {
                        "Compartir Orden ${order.orderCode}"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = CyberSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (includePaymentInfo) CyberNeonGreen.copy(alpha = 0.5f) else CyberBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Incluir datos de transferencia",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${paymentInfo.bankName} · ${paymentInfo.beneficiaryName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = includePaymentInfo,
                            onCheckedChange = { includePaymentInfo = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyberBackground,
                                checkedTrackColor = CyberNeonGreen
                            ),
                            modifier = Modifier.testTag("share_include_payment_switch")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onShareText(includePaymentInfo)
                        },
                        border = BorderStroke(1.dp, CyberCyan),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_option_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = CyberCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Texto", color = CyberCyan, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onShareVisualReceipt(includePaymentInfo)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberNeonGreen,
                            contentColor = CyberBackground
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("share_option_receipt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Recibo PNG", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
