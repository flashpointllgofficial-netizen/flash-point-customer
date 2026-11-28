package com.flashpoint.customer.data

import com.flashpoint.customer.core.OrderInfo
import com.flashpoint.customer.core.OrderLine
import com.flashpoint.customer.core.ReviewInfo
import com.flashpoint.customer.core.ValidationException
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.tasks.await

/** Stored at /reviews/{sellerUid}/{productId}/{customerUid}_{orderId}: one review per product per order. */
class ReviewRepository {
    private val db = Db.db

    suspend fun reviews(sellerUid: String, productId: String): List<ReviewInfo> =
        db.getReference("reviews/$sellerUid/$productId").get().await().children.map {
            ReviewInfo(it.key.orEmpty(), it.s("customerName"), it.n("rating").toInt(), it.s("comment"), it.n("createdAt"))
        }.sortedByDescending { it.createdAt }

    suspend fun submit(uid: String, name: String, o: OrderInfo, item: OrderLine, rating: Int, comment: String) {
        if (rating !in 1..5) throw ValidationException("Please choose a rating from 1 to 5.")
        if (o.status != "DELIVERED") throw ValidationException("You can review items after they are delivered.")
        val ref = db.getReference("reviews/${o.sellerUid}/${item.productId}/${uid}_${o.id}")
        if (ref.get().await().exists()) throw ValidationException("You have already reviewed this product for this order.")
        ref.setValue(mapOf(
            "customerUid" to uid, "customerName" to name, "rating" to rating, "comment" to comment,
            "orderId" to o.id, "createdAt" to ServerValue.TIMESTAMP,
        )).await()
    }
}
