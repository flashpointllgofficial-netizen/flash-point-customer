package com.flashpoint.customer

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flashpoint.customer.core.*
import com.flashpoint.customer.data.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppState(
    val user: UserInfo? = null,
    val profile: Profile = Profile(),
    val catalogLoading: Boolean = true,
    val catalogError: String? = null,
    val sellers: List<SellerInfo> = emptyList(),
    val products: List<Product> = emptyList(),
    val banners: List<BannerInfo> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val orders: List<OrderInfo> = emptyList(),
    val notifications: List<NotificationInfo> = emptyList(),
    val requests: List<ReturnRequest> = emptyList(),
    val reviews: Map<String, List<ReviewInfo>> = emptyMap(),
    val authLoading: Boolean = false,
    val authError: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
) {
    val unread: Int get() = notifications.count { !it.read }
}

class AppViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val authRepo = AuthRepository()
    private val catalogRepo = CatalogRepository()
    private val orderRepo = OrderRepository()
    private val notifRepo = NotificationRepository()
    private val returnRepo = ReturnRepository()
    private val reviewRepo = ReviewRepository()

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state
    private val userJobs = mutableListOf<Job>()

    private val listener = FirebaseAuth.AuthStateListener { onUser(it.currentUser) }

    init {
        auth.addAuthStateListener(listener)
        refreshCatalog()
        viewModelScope.launch {
            catalogRepo.banners().catch { }.collect { b -> _state.update { it.copy(banners = b) } }
        }
        viewModelScope.launch {
            runCatching { catalogRepo.settings() }.onSuccess { s -> _state.update { it.copy(settings = s) } }
        }
    }

    override fun onCleared() { auth.removeAuthStateListener(listener) }

    private fun onUser(u: FirebaseUser?) {
        userJobs.forEach { it.cancel() }; userJobs.clear()
        if (u == null) {
            _state.update { it.copy(user = null, profile = Profile(), orders = emptyList(), notifications = emptyList(), requests = emptyList()) }
            return
        }
        _state.update { it.copy(user = UserInfo(u.uid, u.email.orEmpty())) }
        userJobs += viewModelScope.launch { authRepo.profile(u.uid).catch { }.collect { p -> _state.update { it.copy(profile = p) } } }
        userJobs += viewModelScope.launch { orderRepo.orders(u.uid).catch { }.collect { o -> _state.update { it.copy(orders = o) } } }
        userJobs += viewModelScope.launch { notifRepo.notifications(u.uid).catch { }.collect { n -> _state.update { it.copy(notifications = n) } } }
        userJobs += viewModelScope.launch { returnRepo.requests(u.uid).catch { }.collect { r -> _state.update { it.copy(requests = r) } } }
        FirebaseMessaging.getInstance().token.addOnSuccessListener { t ->
            Db.db.getReference("customers/${u.uid}/fcmTokens/$t").setValue(true)
        }
    }

    fun refreshCatalog() {
        _state.update { it.copy(catalogLoading = true, catalogError = null) }
        viewModelScope.launch {
            try {
                val c = catalogRepo.loadCatalog()
                _state.update { it.copy(catalogLoading = false, sellers = c.sellers, products = c.products) }
            } catch (e: Exception) {
                _state.update { it.copy(catalogLoading = false, catalogError = e.toUserMessage()) }
            }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }
    fun clearAuthError() = _state.update { it.copy(authError = null) }
    fun toast(msg: String) = _state.update { it.copy(message = msg) }

    private fun authAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: GetCredentialCancellationException) { /* user closed the Google sheet */ }
            catch (e: Exception) { _state.update { it.copy(authError = e.toUserMessage()) } }
            finally { _state.update { it.copy(authLoading = false) } }
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) { _state.update { it.copy(authError = "Please complete all required fields.") }; return }
        authAction { authRepo.signIn(email.trim(), password) }
    }

    fun register(name: String, email: String, phone: String, password: String) {
        if (name.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank()) {
            _state.update { it.copy(authError = "Please complete all required fields.") }; return
        }
        if (password.length < 6) { _state.update { it.copy(authError = "Please choose a stronger password.") }; return }
        authAction { authRepo.register(name.trim(), email.trim(), phone.trim(), password) }
    }

    fun google(ctx: Context) = authAction { authRepo.signInWithGoogle(ctx) }

    fun signOut(ctx: Context) {
        viewModelScope.launch { authRepo.signOut(ctx) }
    }

    fun saveProfile(name: String, phone: String, address: String) {
        val uid = _state.value.user?.uid ?: return
        if (name.isBlank()) { toast("Please complete all required fields."); return }
        viewModelScope.launch {
            try { authRepo.updateProfile(uid, name.trim(), phone.trim(), address.trim()); toast("Profile updated.") }
            catch (e: Exception) { toast(e.toUserMessage()) }
        }
    }

    fun placeOrder(name: String, phone: String, address: String, notes: String, onSuccess: () -> Unit) {
        val uid = _state.value.user?.uid ?: return
        if (name.isBlank() || phone.isBlank() || address.isBlank()) { toast("Please complete all required fields."); return }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                orderRepo.placeOrder(uid, name.trim(), phone.trim(), address.trim(), notes.trim(),
                    CartStore.lines.value, _state.value.settings)
                CartStore.clear()
                onSuccess()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { toast(e.toUserMessage()) }
            finally { _state.update { it.copy(busy = false) } }
        }
    }

    fun reorder(o: OrderInfo) {
        val seller = _state.value.sellers.firstOrNull { it.uid == o.sellerUid }?.name.orEmpty()
        o.items.forEach { CartStore.add(CartLine(it.productId, o.sellerUid, seller, it.name, it.price, it.image, it.categoryId, it.variant, it.qty)) }
        toast("Items added to your cart.")
    }

    fun submitRequest(o: OrderInfo, item: OrderLine, type: String, reason: String, requestedVariant: String, onSuccess: () -> Unit) {
        val st = _state.value
        val uid = st.user?.uid ?: return
        if (st.requests.any { it.orderId == o.id && it.orderItemId == item.itemId && !it.isTerminal }) {
            toast("You already have an active request for this item."); return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                returnRepo.submit(uid, o, item, type, reason, requestedVariant)
                toast("Request submitted. You can track it here.")
                onSuccess()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { toast(e.toUserMessage()) }
            finally { _state.update { it.copy(busy = false) } }
        }
    }

    fun submitReview(o: OrderInfo, item: OrderLine, rating: Int, comment: String) {
        val uid = _state.value.user?.uid ?: return
        val name = _state.value.profile.name.ifBlank { "Customer" }
        viewModelScope.launch {
            try {
                reviewRepo.submit(uid, name, o, item, rating, comment)
                loadReviews(o.sellerUid, item.productId)
                toast("Thanks for your review!")
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { toast(e.toUserMessage()) }
        }
    }

    fun loadReviews(sellerUid: String, productId: String) {
        viewModelScope.launch {
            runCatching { reviewRepo.reviews(sellerUid, productId) }.onSuccess { list ->
                _state.update { it.copy(reviews = it.reviews + ("$sellerUid/$productId" to list)) }
            }
        }
    }

    fun markRead(n: NotificationInfo) {
        val uid = _state.value.user?.uid ?: return
        if (n.read) return
        viewModelScope.launch { runCatching { notifRepo.markRead(uid, n.id) } }
    }
}
