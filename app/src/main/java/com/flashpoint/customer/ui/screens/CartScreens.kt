package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.flashpoint.customer.AppState
import com.flashpoint.customer.core.AppSettings
import com.flashpoint.customer.core.CartLine
import com.flashpoint.customer.core.CartStore
import com.flashpoint.customer.core.deliveryFor
import com.flashpoint.customer.ui.*

private fun totals(lines: List<CartLine>, st: AppSettings): Triple<Double, Double, Double> {
    val sub = lines.sumOf { it.price * it.qty }
    val delivery = lines.groupBy { it.sellerUid }.values.sumOf { g -> deliveryFor(g.sumOf { it.price * it.qty }, st) }
    return Triple(sub, delivery, sub + delivery)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(s: AppState, onBack: () -> Unit, onCheckout: () -> Unit, onSignIn: () -> Unit, onBrowse: () -> Unit) {
    val lines by CartStore.lines.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(title = { Text("My cart") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        if (lines.isEmpty()) {
            Column(Modifier.padding(pad).fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text("Your cart is empty.")
                Spacer(Modifier.height(12.dp))
                Button(onBrowse) { Text("Browse products") }
            }
            return@Scaffold
        }
        val (sub, delivery, total) = totals(lines, s.settings)
        Column(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(lines, key = { it.key }) { l ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(l.image.ifBlank { null }, l.name, Modifier.size(72.dp), contentScale = ContentScale.Crop)
                            Column(Modifier.weight(1f)) {
                                Text(l.name, style = MaterialTheme.typography.titleSmall)
                                if (l.variant.isNotBlank()) Text(l.variant, style = MaterialTheme.typography.bodySmall)
                                Text(money(l.price), color = MaterialTheme.colorScheme.primary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton({ CartStore.setQty(l.key, l.qty - 1) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("−") }
                                    Text("  ${l.qty}  ")
                                    OutlinedButton({ CartStore.setQty(l.key, l.qty + 1) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+") }
                                }
                            }
                            IconButton({ CartStore.remove(l.key) }) { Icon(Icons.Default.Delete, "Remove") }
                        }
                    }
                }
            }
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Subtotal"); Text(money(sub)) }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("Delivery charges"); Text(money(delivery)) }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Total payable (COD)", style = MaterialTheme.typography.titleMedium)
                        Text(money(total), style = MaterialTheme.typography.titleMedium)
                    }
                    Button(if (s.user == null) onSignIn else onCheckout, Modifier.fillMaxWidth().height(52.dp)) {
                        Text(if (s.user == null) "Sign in to checkout" else "Checkout")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(s: AppState, onBack: () -> Unit, onPlace: (String, String, String, String, () -> Unit) -> Unit, onDone: () -> Unit) {
    val lines by CartStore.lines.collectAsStateWithLifecycle()
    var name by remember(s.profile) { mutableStateOf(s.profile.name) }
    var phone by remember(s.profile) { mutableStateOf(s.profile.phone) }
    var address by remember(s.profile) { mutableStateOf(s.profile.address) }
    var notes by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val (sub, delivery, total) = totals(lines, s.settings)

    Scaffold(topBar = {
        TopAppBar(title = { Text("Checkout") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        if (lines.isEmpty() && !success) { Box(Modifier.padding(pad)) { EmptyState("Your cart is empty.") }; return@Scaffold }
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Full name *") }, singleLine = true)
            OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Phone number *") }, singleLine = true)
            OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Delivery address *") }, minLines = 2)
            OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Order notes (optional)") })
            Text("Payment method", style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(true, {}); Text("Cash on Delivery (COD)") }
            Text("Order summary", style = MaterialTheme.typography.titleSmall)
            lines.forEach { l ->
                Text("${l.qty} × ${l.name}${if (l.variant.isNotBlank()) " (${l.variant})" else ""} — ${money(l.price * l.qty)}", style = MaterialTheme.typography.bodySmall)
            }
            Text("Subtotal ${money(sub)} • Delivery ${money(delivery)}")
            Text("Total payable: ${money(total)}", style = MaterialTheme.typography.titleMedium)
            if (lines.map { it.sellerUid }.distinct().size > 1)
                Text("Your items come from several sellers, so they will be placed as separate orders.", style = MaterialTheme.typography.bodySmall)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button({
                error = if (name.isBlank() || phone.isBlank() || address.isBlank()) "Please complete all required fields." else null
                if (error == null) confirm = true
            }, Modifier.fillMaxWidth().height(52.dp), enabled = !s.busy) {
                if (s.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text("Place order")
            }
        }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Confirm order") },
        text = { Text("Place this order for ${money(total)}, to be paid in cash on delivery?") },
        confirmButton = { TextButton({ confirm = false; onPlace(name, phone, address, notes) { success = true } }) { Text("Confirm") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
    )
    if (success) AlertDialog(
        onDismissRequest = {},
        title = { Text("Order placed") },
        text = { Text("Thank you! Your order has been placed. You can track it under Orders.") },
        confirmButton = { TextButton({ success = false; onDone() }) { Text("View orders") } },
    )
}
