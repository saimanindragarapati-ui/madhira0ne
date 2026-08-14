package com.example.ui.customer

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MadhiraOrangePrimary
import com.example.viewmodel.MadhiraViewModel

@Composable
fun SupportTicketDialog(
    viewModel: MadhiraViewModel,
    orderId: String? = null,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf("Order Delay") }
    var subject by remember { mutableStateOf(if (orderId != null) "Query for Order #$orderId" else "Platform / Service Assistance") }
    var message by remember { mutableStateOf("") }

    val categories = listOf("Order Delay", "Missing Item", "Delivery Issue", "Refund / Payment", "General Feedback")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Madhira One Support Desk", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Query Category:")
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(category)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Explain your issue") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (message.isNotBlank()) {
                        viewModel.submitSupportTicket(subject, category, message, orderId)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary)
            ) {
                Text("Submit Ticket")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
