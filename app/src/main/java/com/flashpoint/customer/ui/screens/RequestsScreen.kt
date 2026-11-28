package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.flashpoint.customer.AppState
import com.flashpoint.customer.core.ReturnRequest
import com.flashpoint.customer.ui.*
import java.text.DateFormat
import java.util.Date

private fun stamp(ms: Long) = if (ms <= 0) "-" else DateFormat.getDateTimeInstance().format(Date(ms))

private val RETURN_STEPS = listOf(
    "RETURN_REQUESTED" to "Request submitted", "RETURN_APPROVED" to "Request approved",
    "PICKUP_PENDING" to "Pickup pending", "PRODUCT_PICKED_UP" to "Product picked up",
    "PRODUCT_RECEIVED" to "Product received", "REFUND_PROCESSING" to "Refund processing", "REFUNDED" to "Refunded",
)
private val EXCHANGE_STEPS = listOf(
    "EXCHANGE_REQUESTED" to "Request submitted", "EXCHANGE_APPROVED" to "Request approved",
    "PICKUP_PENDING" to "Pickup pending", "ORIGINAL_PRODUCT_PICKED_UP" to "Original product picked up",
    "ORIGINAL_PRODUCT_RECEIVED" to "Original product received", "REPLACEMENT_PROCESSING" to "Replacement processing",
    "REPLACEMENT_DISPATCHED" to "Replacement dispatched", "REPLACEMENT_DELIVERED" to "Replacement delivered",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestsScreen(s: AppState, onBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("Returns & Exchanges") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        if (s.requests.isEmpty()) { Box(Modifier.padding(pad)) { EmptyState("You have no return or exchange requests.") }; return@Scaffold }
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(s.requests, key = { it.id }) { r -> RequestCard(r) }
        }
    }
}

@Composable
private fun RequestCard(r: ReturnRequest) {
    val steps = if (r.type == "EXCHANGE") EXCHANGE_STEPS else RETURN_STEPS
    val reached = steps.indexOfFirst { it.first == r.status }
    val failed = r.status.endsWith("REJECTED") || r.status.endsWith("FAILED")
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("${if (r.type == "EXCHANGE") "Exchange" else "Return"}: ${r.productName} × ${r.quantity}", style = MaterialTheme.typography.titleSmall)
            Text("Order #${r.orderId} • ${stamp(r.createdAt)}", style = MaterialTheme.typography.bodySmall)
            Text("Reason: ${r.reason}", style = MaterialTheme.typography.bodySmall)
            if (r.type == "EXCHANGE" && r.requestedVariant.isNotBlank()) Text("Requested variant: ${r.requestedVariant}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            if (failed) Text(r.status.replace('_', ' '), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            else steps.forEachIndexed { i, (_, label) ->
                Text("${if (i <= reached) "●" else "○"}  $label", fontWeight = if (i == reached) FontWeight.Bold else FontWeight.Normal)
            }
            if (r.adminNote.isNotBlank()) Text("Message from support: ${r.adminNote}", style = MaterialTheme.typography.bodySmall)
            if (r.refundAmount > 0)
                Text("Refund: ${money(r.refundAmount)} • ${r.refundMethod} • Ref ${r.refundReference} • ${stamp(r.refundDate)}", style = MaterialTheme.typography.bodySmall)
            if (r.replacementProductId.isNotBlank() || r.replacementVariant.isNotBlank())
                Text("Replacement: ${r.replacementProductId} ${r.replacementVariant}".trim(), style = MaterialTheme.typography.bodySmall)
            if (r.dispatchInfo.isNotBlank()) Text("Dispatch: ${r.dispatchInfo}", style = MaterialTheme.typography.bodySmall)
            if (r.completedAt > 0) Text("Completed: ${stamp(r.completedAt)}", style = MaterialTheme.typography.bodySmall)
            if (r.history.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("History", style = MaterialTheme.typography.labelLarge)
                r.history.forEach {
                    Text("${stamp(it.updatedAt)} — ${it.status.replace('_', ' ')}${if (it.message.isNotBlank()) ": ${it.message}" else ""}",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
