package com.flashpoint.customer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.flashpoint.customer.AppViewModel
import com.flashpoint.customer.core.BannerInfo
import com.flashpoint.customer.ui.screens.*

@Composable
fun CustomerApp(vm: AppViewModel = viewModel(), startScreen: String? = null, onStartHandled: () -> Unit = {}) {
    val s by vm.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val snack = remember { SnackbarHostState() }
    val online by rememberIsOnline()
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var categoryArg by rememberSaveable { mutableStateOf("All") }

    LaunchedEffect(s.message) { s.message?.let { snack.showSnackbar(it); vm.messageShown() } }
    LaunchedEffect(startScreen) {
        when (startScreen) {
            "orders" -> tab = 2
            "notifications" -> nav.navigate("notifications")
            "requests" -> nav.navigate("requests")
            else -> return@LaunchedEffect
        }
        onStartHandled()
    }

    fun openProduct(sellerUid: String, id: String) = nav.navigate("product/$sellerUid/$id")
    fun openBanner(b: BannerInfo) {
        when (b.type) {
            "PRODUCT" -> b.value.split("/").takeIf { it.size == 2 }?.let { openProduct(it[0], it[1]) }
            "SELLER" -> nav.navigate("seller/${b.value}")
            "CATEGORY" -> { categoryArg = b.value; tab = 1 }
            else -> openUrl(ctx, b.value)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (!online) Text("No internet connection. Please check your network.",
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(8.dp),
                color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
            NavHost(nav, "main", Modifier.weight(1f)) {
                composable("main") {
                    MainScreen(tab, { tab = it }, categoryArg, nav, vm, ::openBanner)
                }
                composable("product/{sellerUid}/{productId}") { e ->
                    ProductScreen(s, e.arguments?.getString("sellerUid").orEmpty(), e.arguments?.getString("productId").orEmpty(),
                        { nav.popBackStack() }, { nav.navigate("seller/$it") }, { nav.navigate("cart") }, vm::toast, vm::loadReviews)
                }
                composable("seller/{uid}") { e ->
                    SellerScreen(s, e.arguments?.getString("uid").orEmpty(), { nav.popBackStack() }) { openProduct(it.sellerUid, it.id) }
                }
                composable("cart") {
                    CartScreen(s, { nav.popBackStack() }, { nav.navigate("checkout") }, { nav.navigate("login") },
                        { tab = 0; nav.popBackStack("main", false) })
                }
                composable("checkout") {
                    CheckoutScreen(s, { nav.popBackStack() }, vm::placeOrder) { tab = 2; nav.popBackStack("main", false) }
                }
                composable("notifications") { NotificationsScreen(s, { nav.popBackStack() }, vm::markRead) }
                composable("requests") { RequestsScreen(s) { nav.popBackStack() } }
                composable("policy/{id}") { e -> PolicyScreen(e.arguments?.getString("id").orEmpty()) { nav.popBackStack() } }
                composable("login") { AuthRoute(false, nav, vm) }
                composable("register") { AuthRoute(true, nav, vm) }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }
}

@Composable
private fun AuthRoute(register: Boolean, nav: NavHostController, vm: AppViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.clearAuthError() }
    LaunchedEffect(s.user) { if (s.user != null) nav.popBackStack() }
    AuthScreen(register, s, { nav.popBackStack() },
        { nav.navigate(if (register) "login" else "register") { popUpTo(if (register) "register" else "login") { inclusive = true } } },
        vm::signIn, vm::register, vm::google, { nav.navigate("policy/$it") })
}

@Composable
private fun MainScreen(
    tab: Int, onTab: (Int) -> Unit, categoryArg: String, nav: NavHostController, vm: AppViewModel,
    onBanner: (BannerInfo) -> Unit,
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
                listOf("Home" to Icons.Default.Home, "Categories" to Icons.Default.Category,
                    "Orders" to Icons.Default.ShoppingBag, "Profile" to Icons.Default.Person).forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(tab == i, { onTab(i) }, { Icon(icon, label) }, label = { Text(label) })
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad)) {
            val open = { p: com.flashpoint.customer.core.Product -> nav.navigate("product/${p.sellerUid}/${p.id}") }
            when (tab) {
                0 -> HomeScreen(s, open, { nav.navigate("seller/$it") }, { nav.navigate("cart") },
                    { if (s.user == null) nav.navigate("login") else nav.navigate("notifications") }, vm::refreshCatalog, onBanner)
                1 -> key(categoryArg) { CategoriesScreen(s, open, vm::refreshCatalog, categoryArg) }
                2 -> OrdersScreen(s, { nav.navigate("login") }, vm::reorder,
                    onRequest = { o, i, t, r, v -> vm.submitRequest(o, i, t, r, v) { nav.navigate("requests") } },
                    onReview = vm::submitReview)
                else -> ProfileScreen(s, { nav.navigate("login") }, { nav.navigate("register") },
                    { nav.navigate("notifications") }, { onTab(2) }, { nav.navigate("requests") }, vm::saveProfile, { vm.signOut(ctx) }, { nav.navigate("policy/$it") })
            }
        }
    }
}
