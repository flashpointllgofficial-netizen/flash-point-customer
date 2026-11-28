package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.flashpoint.customer.AppState
import com.flashpoint.customer.core.OrderInfo
import com.flashpoint.customer.core.OrderLine
import com.flashpoint.customer.data.RETURN_WINDOW_MS
import com.flashpoint.customer.ui.*
import java.text.DateFormat
import java.util.Date

private fun stamp(ms: Long) = if (ms <= 0) "-" else DateFormat.getDateTimeInstance().format(Date(ms))
private val TIMELINE = listOf("PLACED", "ACCEPTED", "READY_FOR_PICKUP", "PICKED_UP", "OUT_FOR_DELIVERY", "DELIVERED")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    s: AppState, onSignIn: () -> Unit, onReorder: (OrderInfo) -> Unit,
    onRequest: (OrderInfo, OrderLine, String, String, String) -> Unit,
    onReview: (OrderInfo, OrderLine, Int, String) -> Unit,
) {
    var detail by remember { mutableStateOf<String?>(null) }
    var requestFor by remember { mutableStateOf<Triple<OrderInfo, OrderLine, String>?>(null) }
    var reviewFor by remember { mutableStateOf<Pair<OrderInfo, OrderLine>?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text("My orders") }) }) { pad ->
        when {
            s.user == null -> Column(Modifier.padding(pad).fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Text("Sign in to see and track your orders.")
                Spacer(Modifier.height(12.dp))
                Button(onSignIn) { Text("Sign in") }
            }
            s.orders.isEmpty() -> Box(Modifier.padding(pad)) { EmptyState("You have no orders yet.") }
            else -> LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(s.orders, key = { it.id }) { o ->
                    val seller = s.sellers.firstOrNull { it.uid == o.sellerUid }?.name.orEmpty()
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Order #${o.id}", style = MaterialTheme.typography.titleSmall)
                            if (seller.isNotBlank()) Text("Seller: $seller", style = MaterialTheme.typography.bodySmall)
                            o.items.forEach { Text("${it.qty} × ${it.name}${if (it.variant.isNotBlank()) " (${it.variant})" else ""}", style = MaterialTheme.typography.bodySmall) }
                            Text("Total (COD): ${money(o.total)}")
                            Text(stamp(o.createdAt), style = MaterialTheme.typography.labelSmall)
                            AssistChip({}, { Text(o.status) })
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button({ detail = o.id }) { Text("Track & details") }
                                OutlinedButton({ onReorder(o) }) { Text("Reorder") }
                            }
                        }
                    }
                }
            }
        }
    }

    val o = s.orders.firstOrNull { it.id == detail }
    if (o != null) {
        val ctx = LocalContext.current
        val reached = TIMELINE.indexOf(o.status)
        val windowEnd = o.deliveredAt + RETURN_WINDOW_MS
        val eligible = o.status == "DELIVERED" && o.deliveredAt > 0 && System.currentTimeMillis() < windowEnd
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text("Order #${o.id}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (o.status == "CANCELLED") Text("This order was cancelled.", color = MaterialTheme.colorScheme.error)
                    else TIMELINE.forEachIndexed { i, st ->
                        Text("${if (i <= reached) "●" else "○"}  ${st.replace('_', ' ')}",
                            fontWeight = if (i == reached) FontWeight.Bold else FontWeight.Normal)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Delivery address: ${o.address}", style = MaterialTheme.typography.bodySmall)
                    Text("Delivery charge: ${money(o.deliveryCharge)}", style = MaterialTheme.typography.bodySmall)
                    if (o.deliveryName.isNotBlank()) Text("Delivery partner: ${o.deliveryName} ${o.deliveryPhone}", style = MaterialTheme.typography.bodySmall)
                    if (o.deliveredAt > 0) Text("Delivered: ${stamp(o.deliveredAt)}", style = MaterialTheme.typography.bodySmall)
                    if (o.locationLink.isNotBlank()) TextButton({ openUrl(ctx, o.locationLink) }) { Text("Open delivery location") }
                    if (o.status == "DELIVERED") {
                        HorizontalDivider()
                        Text("Items", style = MaterialTheme.typography.titleSmall)
                        if (eligible) Text("Return or exchange available until ${stamp(windowEnd)}", style = MaterialTheme.typography.labelSmall)
                        o.items.forEach { item ->
                            val active = s.requests.any { it.orderId == o.id && it.orderItemId == item.itemId && !it.isTerminal }
                            Text("${item.qty} × ${item.name}${if (item.variant.isNotBlank()) " (${item.variant})" else ""}")
                            Row(Modifier.horizontalScroll(rememberScrollState())) {
                                TextButton({ reviewFor = o to item }) { Text("Rate & review") }
                                if (eligible && !active) {
                                    TextButton({ requestFor = Triple(o, item, "RETURN") }) { Text("Return") }
                                    TextButton({ requestFor = Triple(o, item, "EXCHANGE") }) { Text("Exchange") }
                                }
                                if (active) Text("Request in progress", Modifier.padding(12.dp), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ detail = null }) { Text("Close") } },
        )
    }

    requestFor?.let { (order, item, type) ->
        RequestDialog(s, type, order, item,
            onSubmit = { reason, variant -> onRequest(order, item, type, reason, variant); requestFor = null; detail = null },
            onClose = { requestFor = null })
    }
    reviewFor?.let { (order, item) ->
        ReviewDialog(item, onSubmit = { rating, comment -> onReview(order, item, rating, comment); reviewFor = null }, onClose = { reviewFor = null })
    }
}

@Composable
private fun RequestDialog(s: AppState, type: String, order: OrderInfo, item: OrderLine, onSubmit: (String, String) -> Unit, onClose: () -> Unit) {
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val selected = remember { mutableStateMapOf<String, String>() }
    val product = s.products.firstOrNull { it.sellerUid == order.sellerUid && it.id == item.productId }
    val variants = product?.variants.orEmpty()

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (type == "RETURN") "Return item" else "Exchange item") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${item.qty} × ${item.name}", style = MaterialTheme.typography.titleSmall)
                if (item.variant.isNotBlank()) Text("Current: ${item.variant}", style = MaterialTheme.typography.bodySmall)
                if (type == "EXCHANGE") {
                    if (variants.isEmpty()) Text("No other variants are available for this product.", style = MaterialTheme.typography.bodySmall)
                    variants.forEach { (attr, options) ->
                        Text(attr, style = MaterialTheme.typography.labelLarge)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            options.forEach { opt -> FilterChip(selected[attr] == opt, { selected[attr] = opt; error = null }, { Text(opt) }) }
                        }
                    }
                }
                OutlinedTextField(reason, { reason = it; error = null }, Modifier.fillMaxWidth(), minLines = 3, label = { Text("Reason *") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton({
                if (reason.isBlank()) error = "Please complete all required fields."
                else if (type == "EXCHANGE" && (variants.isEmpty() || variants.keys.any { selected[it] == null }))
                    error = "Please choose a replacement variant."
                else onSubmit(reason.trim(), if (type == "EXCHANGE") variants.keys.joinToString(", ") { "$it: ${selected[it]}" } else "")
            }) { Text("Submit request") }
        },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    )
}

@Composable
private fun ReviewDialog(item: OrderLine, onSubmit: (Int, String) -> Unit, onClose: () -> Unit) {
    var rating by remember { mutableIntStateOf(0) }
    var comment by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Rate ${item.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { n -> FilterChip(rating == n, { rating = n; error = null }, { Text("★ $n") }) }
                }
                OutlinedTextField(comment, { comment = it }, Modifier.fillMaxWidth(), minLines = 3, label = { Text("Your review (optional)") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton({ if (rating == 0) error = "Please choose a rating." else onSubmit(rating, comment.trim()) }) { Text("Submit") } },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    )
}
