package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberNeonGreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated

@Composable
fun SendQuoteDialog(
    isSending: Boolean,
    onDismiss: () -> Unit,
    onSendQuote: (description: String, amount: Double, itemsBreakdown: String) -> Unit
) {
    var description by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var itemsBreakdown by remember { mutableStateOf("") }

    val parsedAmount = amountInput.replace(',', '.').toDoubleOrNull()
    val isValid = description.isNotBlank() && parsedAmount != null && parsedAmount >= 0.0

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        containerColor = CyberSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.RequestQuote,
                    contentDescription = null,
                    tint = CyberNeonGreen
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enviar Cotización", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("Concepto principal") },
                    placeholder = { Text("Ej. Reemplazo de SSD NVMe 1TB y pasta térmica") },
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
                        .testTag("quote_description_input")
                )

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        amountInput = filtered.take(12)
                    },
                    label = { Text("Monto total") },
                    placeholder = { Text("1850.00") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AttachMoney,
                            contentDescription = null,
                            tint = CyberNeonGreen
                        )
                    },
                    singleLine = true,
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
                        .testTag("quote_amount_input")
                )

                OutlinedTextField(
                    value = itemsBreakdown,
                    onValueChange = { itemsBreakdown = it.take(500) },
                    label = { Text("Desglose de refacciones y garantía (opcional)") },
                    placeholder = { Text("Ej. SSD Kingston 1TB + respaldo + garantía 90 días") },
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
                        .testTag("quote_items_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedAmount != null) {
                        onSendQuote(description, parsedAmount, itemsBreakdown)
                    }
                },
                enabled = !isSending && isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberNeonGreen,
                    contentColor = CyberBackground
                ),
                modifier = Modifier.testTag("quote_send_confirm_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = CyberBackground,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Enviar Cotización", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSending
            ) {
                Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
