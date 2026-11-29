package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.flashpoint.customer.AppState
import com.flashpoint.customer.core.CartLine
import com.flashpoint.customer.core.CartStore
import com.flashpoint.customer.core.Product
import com.flashpoint.customer.ui.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProductScreen(
    s: AppState, sellerUid: String, productId: String, onBack: () -> Unit, onSeller: (String) -> Unit,
    onCart: () -> Unit, toast: (String) -> Unit, loadReviews: (String, String) -> Unit,
) {
    val p = s.products.firstOrNull { it.sellerUid == sellerUid && it.id == productId }
    Scaffold(topBar = {
        TopAppBar(title = { Text(p?.name ?: "Product") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        if (p == null) { Box(Modifier.padding(pad)) { EmptyState("This product is currently unavailable.") }; return@Scaffold }
        val selected = remember { mutableStateMapOf<String, String>() }
        var qty by remember { mutableIntStateOf(1) }
        var error by remember { mutableStateOf<String?>(null) }
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (p.images.isNotEmpty()) {
                val pager = rememberPagerState { p.images.size }
                HorizontalPager(pager, Modifier.fillMaxWidth().height(280.dp)) { i ->
                    AsyncImage(p.images[i], p.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                if (p.images.size > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(p.images.size) { i ->
                        Box(Modifier.padding(3.dp).size(if (pager.currentPage == i) 9.dp else 6.dp).clip(CircleShape)
                            .background(if (pager.currentPage == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline))
                    }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(p.name, style = MaterialTheme.typography.headlineSmall)
                Text(money(p.price), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Row(Modifier.clickable { onSeller(p.sellerUid) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SellerAvatar(s.sellers.firstOrNull { it.uid == p.sellerUid }?.imageUrl.orEmpty(), p.sellerName, 28.dp)
                    Text("Sold by ${p.sellerName.ifBlank { "Seller" }}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                }
                if (p.categoryName.isNotBlank()) Text("Category: ${p.categoryName}", style = MaterialTheme.typography.bodySmall)
                AssistChip({}, { Text(if (p.inStock) "In stock" else "Currently unavailable") })
                if (p.description.isNotBlank()) Text(p.description)
                LaunchedEffect(p.id) { loadReviews(p.sellerUid, p.id) }
                val reviews = s.reviews["${p.sellerUid}/${p.id}"].orEmpty()
                if (reviews.isEmpty()) Text("No reviews yet.", style = MaterialTheme.typography.bodySmall)
                else Text("★ ${"%.1f".format(reviews.map { it.rating }.average())} (${reviews.size} review${if (reviews.size == 1) "" else "s"})",
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                reviews.take(10).forEach { r ->
                    Column {
                        Text("${"★".repeat(r.rating)}${"☆".repeat(5 - r.rating)}  ${r.customerName}", style = MaterialTheme.typography.labelLarge)
                        if (r.comment.isNotBlank()) Text(r.comment, style = MaterialTheme.typography.bodySmall)
                    }
                }
                p.variants.forEach { (attr, options) ->
                    Text(attr, style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { o -> FilterChip(selected[attr] == o, { selected[attr] = o; error = null }, { Text(o) }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton({ if (qty > 1) qty-- }) { Text("−") }
                    Text("  $qty  ", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton({ if (qty < p.stock) qty++ }) { Text("+") }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button({
                    if (!p.inStock) { error = "This product is currently unavailable." }
                    else if (p.variants.keys.any { selected[it] == null }) { error = "Please choose ${p.variants.keys.first { selected[it] == null }}." }
                    else {
                        val variant = p.variants.keys.joinToString(", ") { "$it: ${selected[it]}" }
                        CartStore.add(CartLine(p.id, p.sellerUid, p.sellerName, p.name, p.price, p.images.firstOrNull().orEmpty(), p.categoryId, variant, qty))
                        toast("Added to cart.")
                    }
                }, Modifier.fillMaxWidth().height(52.dp), enabled = p.inStock) { Text("Add to cart") }
                OutlinedButton(onCart, Modifier.fillMaxWidth()) { Text("Go to cart") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerScreen(s: AppState, uid: String, onBack: () -> Unit, onProduct: (Product) -> Unit) {
    val seller = s.sellers.firstOrNull { it.uid == uid }
    val products = s.products.filter { it.sellerUid == uid }
    Scaffold(topBar = {
        TopAppBar(title = { Text(seller?.name ?: "Seller") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        if (seller == null) { Box(Modifier.padding(pad)) { EmptyState("Seller not found.") }; return@Scaffold }
        LazyColumn(Modifier.padding(pad).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SellerAvatar(seller.imageUrl, seller.name, 88.dp)
                    Text(seller.name, style = MaterialTheme.typography.headlineSmall)
                    if (seller.category.isNotBlank()) Text(seller.category)
                    if (seller.description.isNotBlank()) Text(seller.description)
                    if (seller.address.isNotBlank()) Text("Address: ${seller.address}", style = MaterialTheme.typography.bodySmall)
                    if (seller.hours.isNotBlank()) Text("Hours: ${seller.hours}", style = MaterialTheme.typography.bodySmall)
                }
            }
            item { SectionTitle("Products (${products.size})") }
            if (products.isEmpty()) item { EmptyState("This seller has no products yet.") }
            productRows(products, onProduct)
        }
    }
}
