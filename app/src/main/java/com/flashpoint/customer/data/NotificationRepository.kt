package com.flashpoint.customer.data

import com.flashpoint.customer.core.NotificationInfo
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotificationRepository {
    private val db = Db.db

    fun notifications(uid: String): Flow<List<NotificationInfo>> = callbackFlow {
        val ref = db.getReference("notifications/customers/$uid")
        val l = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                trySend(snap.children.map {
                    NotificationInfo(it.key.orEmpty(), it.s("title"), it.s("message"), it.s("imageUrl"),
                        it.s("linkUrl"), it.s("buttonText"), it.child("read").value == true, it.n("createdAt"))
                }.sortedByDescending { it.createdAt })
            }
            override fun onCancelled(e: DatabaseError) { close(e.toException()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    suspend fun markRead(uid: String, id: String) {
        db.getReference("notifications/customers/$uid/$id/read").setValue(true).await()
    }
}
