package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.flashpoint.customer.AppState
import com.flashpoint.customer.core.NotificationInfo
import com.flashpoint.customer.core.OrderInfo
import com.flashpoint.customer.ui.*
import com.flashpoint.customer.ui.theme.Logo
import java.text.DateFormat
import java.util.Date

private fun stamp(ms: Long) = if (ms <= 0) "-" else DateFormat.getDateTimeInstance().format(Date(ms))
private val TIMELINE = listOf("PLACED", "ACCEPTED", "READY_FOR_PICKUP", "PICKED_UP", "OUT_FOR_DELIVERY", "DELIVERED")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(s: AppState, onSignIn: () -> Unit, onReorder: (OrderInfo) -> Unit) {
    var detail by remember { mutableStateOf<String?>(null) }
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
                }
            },
            confirmButton = { TextButton({ detail = null }) { Text("Close") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    s: AppState, onSignIn: () -> Unit, onSignUp: () -> Unit, onNotifications: () -> Unit, onOrders: () -> Unit,
    onSave: (String, String, String) -> Unit, onLogout: () -> Unit,
) {
    val ctx = LocalContext.current
    var edit by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text("Profile") }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (s.user == null) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Logo(Modifier.size(100.dp))
                    Text("Welcome to FLASH POINT", style = MaterialTheme.typography.titleLarge)
                    Text("New to FLASH POINT?")
                    Button(onSignUp, Modifier.fillMaxWidth()) { Text("Sign Up") }
                    Text("Already have an account?")
                    OutlinedButton(onSignIn, Modifier.fillMaxWidth()) { Text("Sign In") }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), Alignment.Center) {
                        Text(s.profile.name.firstOrNull()?.uppercase() ?: "?", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge)
                    }
                    Column {
                        Text(s.profile.name.ifBlank { "Customer" }, style = MaterialTheme.typography.titleMedium)
                        Text(s.profile.email.ifBlank { s.user.email })
                    }
                }
                Text("Phone: ${s.profile.phone.ifBlank { "-" }}")
                Text("Address: ${s.profile.address.ifBlank { "-" }}")
                Button({ edit = true }, Modifier.fillMaxWidth()) { Text("Edit profile") }
                OutlinedButton(onOrders, Modifier.fillMaxWidth()) { Text("My orders") }
                OutlinedButton(onNotifications, Modifier.fillMaxWidth()) { Text("Notifications${if (s.unread > 0) " (${s.unread})" else ""}") }
            }
            HorizontalDivider()
            listOf("Privacy Policy" to "https://privacy.flashpoint.online", "Refund Policy" to "https://refund.flashpoint.online",
                "Exchange Policy" to "https://exchange.flashpoint.online", "About Us" to "https://aboutus.flashpoint.online").forEach { (l, u) ->
                Text(l, Modifier.fillMaxWidth().clickable { openUrl(ctx, u) }.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.primary)
            }
            if (s.user != null) {
                HorizontalDivider()
                OutlinedButton({ confirmLogout = true }, Modifier.fillMaxWidth()) { Text("Log out") }
            }
        }
    }

    if (edit) {
        var name by remember { mutableStateOf(s.profile.name) }
        var phone by remember { mutableStateOf(s.profile.phone) }
        var address by remember { mutableStateOf(s.profile.address) }
        AlertDialog(
            onDismissRequest = { edit = false },
            title = { Text("Edit profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name *") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(address, { address = it }, label = { Text("Address") }, minLines = 2)
                }
            },
            confirmButton = { TextButton({ onSave(name, phone, address); edit = false }) { Text("Save") } },
            dismissButton = { TextButton({ edit = false }) { Text("Cancel") } },
        )
    }
    if (confirmLogout) AlertDialog(
        onDismissRequest = { confirmLogout = false },
        title = { Text("Log out") }, text = { Text("Do you want to log out?") },
        confirmButton = { TextButton({ confirmLogout = false; onLogout() }) { Text("Log out") } },
        dismissButton = { TextButton({ confirmLogout = false }) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(s: AppState, onBack: () -> Unit, onRead: (NotificationInfo) -> Unit) {
    val ctx = LocalContext.current
    Scaffold(topBar = {
        TopAppBar(title = { Text("Notifications") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        if (s.notifications.isEmpty()) { Box(Modifier.padding(pad)) { EmptyState("No notifications yet.") }; return@Scaffold }
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(s.notifications, key = { it.id }) { n ->
                Card(Modifier.fillMaxWidth().clickable { onRead(n) }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!n.read) Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Text(if (n.read) n.title else "  ${n.title}", style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold)
                        }
                        if (n.imageUrl.isNotBlank()) AsyncImage(n.imageUrl, n.title, Modifier.fillMaxWidth().height(140.dp), contentScale = ContentScale.Crop)
                        Text(n.message)
                        if (n.linkUrl.isNotBlank()) Button({ onRead(n); openUrl(ctx, n.linkUrl) }) { Text(n.buttonText.ifBlank { "Open" }) }
                        Text(stamp(n.createdAt), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
