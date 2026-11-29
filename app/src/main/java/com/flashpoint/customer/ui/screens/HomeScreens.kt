package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.flashpoint.customer.AppState
import com.flashpoint.customer.core.BannerInfo
import com.flashpoint.customer.core.CartStore
import com.flashpoint.customer.core.Product
import com.flashpoint.customer.ui.*
import com.flashpoint.customer.ui.theme.Logo
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    s: AppState, onProduct: (Product) -> Unit, onSeller: (String) -> Unit, onCart: () -> Unit,
    onNotifications: () -> Unit, onRefresh: () -> Unit, onOpenBanner: (BannerInfo) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    val cart by CartStore.lines.collectAsStateWithLifecycle()

    Scaffold(topBar = {
        TopAppBar(title = { Text("flashpoint", fontWeight = androidx.compose.ui.text.font.FontWeight.Black, color = MaterialTheme.colorScheme.primary) }, actions = {
            IconButton(onNotifications) {
                BadgedBox(badge = { if (s.unread > 0) Badge { Text("${s.unread}") } }) { Icon(Icons.Default.Notifications, "Notifications") }
            }
            IconButton(onCart) {
                BadgedBox(badge = { if (cart.isNotEmpty()) Badge { Text("${cart.sumOf { it.qty }}") } }) { Icon(Icons.Default.ShoppingCart, "Cart") }
            }
        })
    }) { pad ->
        when {
            s.catalogLoading && s.products.isEmpty() -> Box(Modifier.padding(pad)) { Loading() }
            s.catalogError != null && s.products.isEmpty() -> Box(Modifier.padding(pad)) { ErrorState(s.catalogError, onRefresh) }
            else -> {
                val categories = remember(s.products) { categoriesOf(s.products) }
                val results = remember(s.products, category, query) { filterProducts(s.products, category, query) }
                val sellerHits = remember(s.sellers, query) {
                    if (query.isBlank()) emptyList() else s.sellers.filter { it.name.contains(query, true) || it.category.contains(query, true) }
                }
                LazyColumn(Modifier.padding(pad).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)) {
                    item {
                        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true,
                            label = { Text("Search products, categories, sellers") },
                            leadingIcon = { Icon(Icons.Default.Search, null) })
                    }
                    if (query.isNotBlank()) {
                        val sugg = s.products.map { it.name }.distinct().filter { it.contains(query, true) && !it.equals(query, true) }.take(4)
                        if (sugg.isNotEmpty()) item {
                            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                sugg.forEach { AssistChip({ query = it }, { Text(it) }) }
                            }
                        }
                    } else if (s.banners.isNotEmpty()) item { BannerPager(s.banners, onOpenBanner) }

                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { c -> FilterChip(category == c, { category = c }, { Text(c) }) }
                        }
                    }
                    if (sellerHits.isNotEmpty()) {
                        item { SectionTitle("Sellers") }
                        item { SellerRow(sellerHits, onSeller) }
                    }
                    if (query.isNotBlank() || category != "All") {
                        item { SectionTitle("Products (${results.size})") }
                        if (results.isEmpty()) item { EmptyState("No products found.") }
                        productRows(results, onProduct)
                    } else {
                        val latest = s.products.sortedByDescending { it.createdAt }
                        item { SectionTitle("Latest Products") }
                        if (latest.isEmpty()) item { EmptyState("No products yet. Check back soon!") }
                        else item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(latest.take(10)) { ProductCard(it, Modifier.width(160.dp)) { onProduct(it) } }
                            }
                        }
                        val ordered = s.orders.flatMap { it.items }
                        val orderedIds = ordered.map { it.productId }.toSet()
                        val orderedCats = ordered.map { it.categoryId }.filter { it.isNotBlank() }.toSet()
                        val recommended = s.products.filter { it.inStock && it.id !in orderedIds && it.categoryId in orderedCats }.take(10)
                        val popular = s.products.filter { it.salesCount > 0 }.sortedByDescending { it.salesCount }.take(10)
                        val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                        val recent = s.products.filter { it.createdAt > weekAgo }.sortedByDescending { it.createdAt }.take(10)
                        if (recommended.isNotEmpty()) { item { SectionTitle("Recommended for you") }; item { ProductStrip(recommended, onProduct) } }
                        if (popular.isNotEmpty()) { item { SectionTitle("Popular Products") }; item { ProductStrip(popular, onProduct) } }
                        if (recent.isNotEmpty()) { item { SectionTitle("Recently Added") }; item { ProductStrip(recent, onProduct) } }
                        if (s.sellers.isNotEmpty()) {
                            item { SectionTitle("Featured Sellers") }
                            item { SellerRow(s.sellers.take(10), onSeller) }
                        }
                        if (latest.isNotEmpty()) {
                            item { SectionTitle("All Products") }
                            productRows(latest, onProduct)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductStrip(list: List<Product>, onProduct: (Product) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(list) { ProductCard(it, Modifier.width(160.dp)) { onProduct(it) } }
    }
}

@Composable
fun SectionTitle(text: String) = Text(text, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium)

@Composable
private fun SellerRow(list: List<com.flashpoint.customer.core.SellerInfo>, onSeller: (String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(list) { sl ->
            Card(Modifier.width(220.dp).clickable { onSeller(sl.uid) }, shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SellerAvatar(sl.imageUrl, sl.name, 44.dp)
                    Column {
                        Text(sl.name.ifBlank { "Seller" }, style = MaterialTheme.typography.titleSmall)
                        Text(sl.category.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall)
                        if (sl.hours.isNotBlank()) Text(sl.hours, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BannerPager(banners: List<BannerInfo>, onOpen: (BannerInfo) -> Unit) {
    val state = rememberPagerState { banners.size }
    LaunchedEffect(banners.size) {
        while (banners.size > 1) {
            delay(4000)
            state.animateScrollToPage((state.currentPage + 1) % banners.size)
        }
    }
    Column {
        HorizontalPager(state, Modifier.fillMaxWidth().height(160.dp), contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 8.dp) { i ->
            val b = banners[i]
            AsyncImage(b.imageUrl, b.title, Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).clickable { onOpen(b) },
                contentScale = ContentScale.Crop)
        }
        if (banners.size > 1) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
            repeat(banners.size) { i ->
                Box(Modifier.padding(3.dp).size(if (state.currentPage == i) 9.dp else 6.dp).clip(CircleShape)
                    .background(if (state.currentPage == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(s: AppState, onProduct: (Product) -> Unit, onRefresh: () -> Unit, initialCategory: String = "All") {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    var sort by rememberSaveable { mutableStateOf("NEW") }
    Scaffold(topBar = { TopAppBar(title = { Text("Categories") }) }) { pad ->
        when {
            s.catalogLoading && s.products.isEmpty() -> Box(Modifier.padding(pad)) { Loading() }
            s.catalogError != null && s.products.isEmpty() -> Box(Modifier.padding(pad)) { ErrorState(s.catalogError, onRefresh) }
            else -> {
                val categories = remember(s.products) { categoriesOf(s.products) }
                val list = remember(s.products, category, query, sort) {
                    val f = filterProducts(s.products, category, query)
                    when (sort) {
                        "LOW" -> f.sortedBy { it.price }
                        "HIGH" -> f.sortedByDescending { it.price }
                        else -> f.sortedByDescending { it.createdAt }
                    }
                }
                LazyColumn(Modifier.padding(pad).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    item {
                        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true,
                            label = { Text("Search") }, leadingIcon = { Icon(Icons.Default.Search, null) })
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { c -> FilterChip(category == c, { category = c }, { Text(c) }) }
                        }
                    }
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("NEW" to "Newest", "LOW" to "Price: low to high", "HIGH" to "Price: high to low").forEach { (k, l) ->
                                FilterChip(sort == k, { sort = k }, { Text(l) })
                            }
                        }
                    }
                    if (list.isEmpty()) item { EmptyState("No products found.") }
                    productRows(list, onProduct)
                }
            }
        }
    }
}
