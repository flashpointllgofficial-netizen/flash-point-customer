package com.flashpoint.customer.data

import com.flashpoint.customer.core.AppSettings
import com.flashpoint.customer.core.CartLine
import com.flashpoint.customer.core.OrderInfo
import com.flashpoint.customer.core.OrderLine
import com.flashpoint.customer.core.ProductUnavailableException
import com.flashpoint.customer.core.ValidationException
import com.flashpoint.customer.core.deliveryFor
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OrderRepository {
    private val db = Db.db

    fun orders(uid: String): Flow<List<OrderInfo>> = callbackFlow {
        val q = db.getReference("orders").orderByChild("customerUid").equalTo(uid)
        val l = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                trySend(snap.children.map { o ->
                    OrderInfo(o.key.orEmpty(), o.s("sellerUid"),
                        o.child("items").children.map { i ->
                            OrderLine(i.s("productId"), i.s("productName"), i.n("quantity").toInt(), i.d("price"),
                                i.s("image"), i.s("categoryId"), i.s("selectedVariant"), i.key.orEmpty())
                        },
                        o.d("totalAmount"), o.d("deliveryCharge"), o.s("status"), o.s("address"), o.n("createdAt"),
                        o.s("deliveryName"), o.s("deliveryPhone"), o.s("locationLink"), o.n("deliveredAt"))
                }.sortedByDescending { it.createdAt })
            }
            override fun onCancelled(e: DatabaseError) { close(e.toException()) }
        }
        q.addValueEventListener(l)
        awaitClose { q.removeEventListener(l) }
    }

    /** One order per seller, written together in a single atomic update. COD only. */
    suspend fun placeOrder(
        uid: String, name: String, phone: String, address: String, notes: String,
        lines: List<CartLine>, settings: AppSettings,
    ): List<String> {
        if (lines.isEmpty()) throw ValidationException("Your cart is empty.")
        // Re-check availability against the live data right before ordering.
        for (l in lines) {
            val p = db.getReference("products/${l.sellerUid}/${l.productId}").get().await()
            if (!p.exists() || p.child("available").value != true || p.n("stock") < l.qty)
                throw ProductUnavailableException()
        }
        val updates = HashMap<String, Any>()
        val ids = mutableListOf<String>()
        lines.groupBy { it.sellerUid }.forEach { (sellerUid, group) ->
            val id = db.getReference("orders").push().key.orEmpty()
            val subtotal = group.sumOf { it.price * it.qty }
            val delivery = deliveryFor(subtotal, settings)
            val items = group.mapIndexed { i, l ->
                "item$i" to mapOf("productId" to l.productId, "productName" to l.name, "quantity" to l.qty,
                    "price" to l.price, "image" to l.image, "categoryId" to l.categoryId,
                    "selectedVariant" to l.variant)
            }.toMap()
            updates["orders/$id"] = mapOf(
                "customerUid" to uid, "customerName" to name, "sellerUid" to sellerUid, "items" to items,
                "totalAmount" to subtotal + delivery, "deliveryCharge" to delivery, "address" to address,
                "phone" to phone, "notes" to notes, "paymentMethod" to "COD", "paymentStatus" to "PENDING",
                "status" to "PLACED", "locationLink" to "",
                "createdAt" to ServerValue.TIMESTAMP, "updatedAt" to ServerValue.TIMESTAMP,
            )
            ids += id
        }
        db.reference.updateChildren(updates).await()
        return ids
    }
}
