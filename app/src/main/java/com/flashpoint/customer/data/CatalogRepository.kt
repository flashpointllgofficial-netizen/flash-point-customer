package com.flashpoint.customer.data

import com.flashpoint.customer.core.AppSettings
import com.flashpoint.customer.core.BannerInfo
import com.flashpoint.customer.core.Product
import com.flashpoint.customer.core.SellerInfo
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class Catalog(val sellers: List<SellerInfo>, val products: List<Product>)

internal fun DataSnapshot.s(k: String) = child(k).value?.toString().orEmpty()
internal fun DataSnapshot.n(k: String) = (child(k).value as? Number)?.toLong() ?: 0L
internal fun DataSnapshot.d(k: String) = (child(k).value as? Number)?.toDouble() ?: 0.0

class CatalogRepository {
    private val db = Db.db

    /** Only approved sellers (listed in /appConfig/approvedSellers) are shown publicly. */
    suspend fun loadCatalog(): Catalog = coroutineScope {
        val ids = db.getReference("appConfig/approvedSellers").get().await().children.mapNotNull { it.key }
        val parts = ids.map { id ->
            async {
                runCatching {
                    val sd = db.getReference("sellers/$id").get().await()
                    val seller = SellerInfo(id, sd.s("name"), sd.s("category"), sd.s("description"), sd.s("address"),
                        listOf(sd.s("openingHours"), sd.s("closingHours")).filter { it.isNotBlank() }.joinToString(" - "), sd.s("profileImage"))
                    val products = db.getReference("products/$id").get().await().children.map { parseProduct(id, seller.name, it) }
                    seller to products
                }.getOrNull()
            }
        }.awaitAll().filterNotNull()
        Catalog(parts.map { it.first }, parts.flatMap { it.second })
    }

    private fun parseProduct(sellerUid: String, sellerName: String, p: DataSnapshot): Product {
        val images = p.child("images").children.mapNotNull {
            (it.child("url").value ?: it.value)?.toString()?.takeIf { u -> u.startsWith("http") }
        }
        val variants = p.child("variants").children.associate { attr ->
            attr.key.orEmpty() to attr.children.mapNotNull { it.value?.toString() }
        }.filterValues { it.isNotEmpty() }
        return Product(p.key.orEmpty(), sellerUid, sellerName, p.s("name"), p.s("description"), p.d("price"),
            p.s("categoryId"), p.s("categoryName"), images, p.child("available").value == true,
            p.n("stock"), variants, p.n("createdAt"), p.n("salesCount"))
    }

    fun banners(): Flow<List<BannerInfo>> = callbackFlow {
        val ref = db.getReference("admin/banners")
        val l = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                val now = System.currentTimeMillis()
                trySend(snap.children.filter {
                    it.child("enabled").value == true && it.n("startAt") <= now &&
                        (it.n("expiresAt") == 0L || it.n("expiresAt") >= now) && it.s("imageUrl").isNotBlank()
                }.map {
                    BannerInfo(it.key.orEmpty(), it.s("title"), it.s("imageUrl"), it.s("destinationType"),
                        it.s("destinationValue"), it.n("sortOrder"))
                }.sortedBy { it.sortOrder })
            }
            override fun onCancelled(e: DatabaseError) { close(e.toException()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    suspend fun settings(): AppSettings {
        val s = db.getReference("appConfig").get().await()
        return AppSettings(s.d("deliveryCharge"), s.d("freeDeliveryAbove"))
    }
}
