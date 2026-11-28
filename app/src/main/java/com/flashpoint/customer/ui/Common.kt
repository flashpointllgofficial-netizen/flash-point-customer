package com.flashpoint.customer.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.flashpoint.customer.core.Product
import java.util.Locale

fun money(x: Double): String = String.format(Locale.US, "%.2f", x)

fun openUrl(ctx: Context, url: String) {
    val u = if (url.startsWith("http")) url else "https://$url"
    runCatching { CustomTabsIntent.Builder().build().launchUrl(ctx, Uri.parse(u)) }
}

@Composable
fun rememberIsOnline(): State<Boolean> {
    val ctx = LocalContext.current
    val cm = remember { ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    val online = remember { mutableStateOf(cm.activeNetwork != null) }
    DisposableEffect(cm) {
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online.value = true }
            override fun onLost(network: Network) { online.value = false }
        }
        cm.registerDefaultNetworkCallback(cb)
        onDispose { runCatching { cm.unregisterNetworkCallback(cb) } }
    }
    return online
}

@Composable
fun Loading() = Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) =
    Box(modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { Text(text, style = MaterialTheme.typography.bodyMedium) }

@Composable
fun ErrorState(text: String, onRetry: () -> Unit) =
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(text, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
        Button(onRetry) { Text("Retry") }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductCard(p: Product, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(onClick, modifier, shape = RoundedCornerShape(16.dp)) {
        Column {
            AsyncImage(p.images.firstOrNull(), p.name, Modifier.fillMaxWidth().height(120.dp), contentScale = ContentScale.Crop)
            Column(Modifier.padding(10.dp)) {
                Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text(money(p.price), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(p.sellerName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                Text(if (p.inStock) "In stock" else "Currently unavailable", style = MaterialTheme.typography.labelSmall,
                    color = if (p.inStock) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Two-column product grid rows inside a LazyColumn. */
fun LazyListScope.productRows(list: List<Product>, onClick: (Product) -> Unit) {
    items(list.chunked(2)) { row ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { ProductCard(it, Modifier.weight(1f)) { onClick(it) } }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

private val BASE_CATEGORIES = listOf("Electronics", "Handicrafts", "Fashion", "Groceries")

fun categoriesOf(products: List<Product>): List<String> {
    val extra = products.map { it.categoryName.trim() }
        .filter { it.isNotBlank() && BASE_CATEGORIES.none { b -> b.equals(it, true) } }
        .distinctBy { it.lowercase() }
    return listOf("All") + BASE_CATEGORIES + extra
}

fun filterProducts(list: List<Product>, category: String, query: String): List<Product> = list.filter {
    (category == "All" || it.categoryName.equals(category, true)) &&
        (query.isBlank() || it.name.contains(query, true) || it.sellerName.contains(query, true) ||
            it.categoryName.contains(query, true))
}
