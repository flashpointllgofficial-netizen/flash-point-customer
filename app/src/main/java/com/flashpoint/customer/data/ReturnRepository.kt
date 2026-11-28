package com.flashpoint.customer.data

import com.flashpoint.customer.core.HistoryEntry
import com.flashpoint.customer.core.OrderInfo
import com.flashpoint.customer.core.OrderLine
import com.flashpoint.customer.core.ReturnRequest
import com.flashpoint.customer.core.ValidationException
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

const val RETURN_WINDOW_MS = 72L * 60 * 60 * 1000

class ReturnRepository {
    private val db = Db.db

    fun requests(uid: String): Flow<List<ReturnRequest>> = callbackFlow {
        val q = db.getReference("returnExchangeRequests").orderByChild("customerUid").equalTo(uid)
        val l = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                trySend(snap.children.map { r ->
                    ReturnRequest(
                        r.key.orEmpty(), r.s("orderId"), r.s("orderItemId"), r.s("productId"), r.s("productName"),
                        r.n("quantity"), r.s("requestType").uppercase(), r.s("reason"), r.s("originalVariant"),
                        r.s("requestedVariant"), r.n("createdAt"), r.s("status"), r.s("adminNote"),
                        r.d("refundAmount"), r.s("refundMethod"), r.s("refundReference"), r.n("refundDate"),
                        r.s("replacementProductId"), r.s("replacementVariant"), r.s("dispatchInfo"), r.n("completedAt"),
                        r.child("statusHistory").children.map { h -> HistoryEntry(h.s("status"), h.s("message"), h.n("updatedAt")) }
                            .sortedBy { h -> h.updatedAt },
                    )
                }.sortedByDescending { it.createdAt })
            }
            override fun onCancelled(e: DatabaseError) { close(e.toException()) }
        }
        q.addValueEventListener(l)
        awaitClose { q.removeEventListener(l) }
    }

    /** The database rules repeat the 72-hour check on the server clock, so late requests are rejected there too. */
    suspend fun submit(uid: String, o: OrderInfo, item: OrderLine, type: String, reason: String, requestedVariant: String) {
        if (reason.isBlank()) throw ValidationException("Please complete all required fields.")
        if (o.status != "DELIVERED" || o.deliveredAt <= 0 || System.currentTimeMillis() > o.deliveredAt + RETURN_WINDOW_MS)
            throw ValidationException("The return and exchange period has ended for this item.")
        val id = db.getReference("returnExchangeRequests").push().key.orEmpty()
        val histId = db.getReference("returnExchangeRequests/$id/statusHistory").push().key.orEmpty()
        val status = if (type == "RETURN") "RETURN_REQUESTED" else "EXCHANGE_REQUESTED"
        db.getReference("returnExchangeRequests/$id").setValue(mapOf(
            "customerUid" to uid, "sellerUid" to o.sellerUid, "orderId" to o.id, "orderItemId" to item.itemId,
            "productId" to item.productId, "productName" to item.name, "quantity" to item.qty,
            "requestType" to type, "reason" to reason, "originalVariant" to item.variant,
            "requestedVariant" to requestedVariant, "deliveredAt" to o.deliveredAt,
            "createdAt" to ServerValue.TIMESTAMP, "updatedAt" to ServerValue.TIMESTAMP, "status" to status,
            "statusHistory" to mapOf(histId to mapOf(
                "status" to status, "message" to "Request submitted",
                "updatedAt" to ServerValue.TIMESTAMP, "updatedBy" to uid)),
        )).await()
    }
}
