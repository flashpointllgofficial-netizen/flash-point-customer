package com.flashpoint.customer.core

data class SellerInfo(
    val uid: String, val name: String, val category: String, val description: String,
    val address: String, val hours: String, val imageUrl: String = "",
)

data class Product(
    val id: String, val sellerUid: String, val sellerName: String, val name: String,
    val description: String, val price: Double, val categoryId: String, val categoryName: String,
    val images: List<String>, val available: Boolean, val stock: Long,
    val variants: Map<String, List<String>>, val createdAt: Long, val salesCount: Long = 0,
) {
    val inStock: Boolean get() = available && stock > 0
}

data class BannerInfo(
    val id: String, val title: String, val imageUrl: String,
    val type: String, val value: String, val sortOrder: Long,
)

data class AppSettings(val deliveryCharge: Double = 0.0, val freeDeliveryAbove: Double = 0.0)

data class Profile(val name: String = "", val email: String = "", val phone: String = "", val address: String = "")

data class UserInfo(val uid: String, val email: String)

data class CartLine(
    val productId: String, val sellerUid: String, val sellerName: String, val name: String,
    val price: Double, val image: String, val categoryId: String, val variant: String, val qty: Int,
) {
    val key: String get() = "$sellerUid|$productId|$variant"
}

data class OrderLine(
    val productId: String, val name: String, val qty: Int, val price: Double,
    val image: String, val categoryId: String, val variant: String, val itemId: String = "",
)

data class OrderInfo(
    val id: String, val sellerUid: String, val items: List<OrderLine>, val total: Double,
    val deliveryCharge: Double, val status: String, val address: String, val createdAt: Long,
    val deliveryName: String, val deliveryPhone: String, val locationLink: String, val deliveredAt: Long,
)

data class NotificationInfo(
    val id: String, val title: String, val message: String, val imageUrl: String,
    val linkUrl: String, val buttonText: String, val read: Boolean, val createdAt: Long,
)

fun deliveryFor(subtotal: Double, s: AppSettings): Double =
    if (s.freeDeliveryAbove > 0 && subtotal >= s.freeDeliveryAbove) 0.0 else s.deliveryCharge

data class HistoryEntry(val status: String, val message: String, val updatedAt: Long)

private val TERMINAL = setOf(
    "REFUNDED", "RETURN_FAILED", "RETURN_REJECTED",
    "REPLACEMENT_DELIVERED", "EXCHANGE_FAILED", "EXCHANGE_REJECTED",
)

data class ReturnRequest(
    val id: String, val orderId: String, val orderItemId: String, val productId: String, val productName: String,
    val quantity: Long, val type: String, val reason: String, val originalVariant: String, val requestedVariant: String,
    val createdAt: Long, val status: String, val adminNote: String, val refundAmount: Double, val refundMethod: String,
    val refundReference: String, val refundDate: Long, val replacementProductId: String, val replacementVariant: String,
    val dispatchInfo: String, val completedAt: Long, val history: List<HistoryEntry>,
) {
    val isTerminal: Boolean get() = status in TERMINAL
}

data class ReviewInfo(val id: String, val customerName: String, val rating: Int, val comment: String, val createdAt: Long)
