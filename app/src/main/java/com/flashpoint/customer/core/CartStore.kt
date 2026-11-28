package com.flashpoint.customer.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Guest-friendly cart kept on the device, so it survives restarts and sign-in. */
object CartStore {
    private val _lines = MutableStateFlow<List<CartLine>>(emptyList())
    val lines: StateFlow<List<CartLine>> = _lines
    private var appContext: Context? = null

    fun init(ctx: Context) {
        appContext = ctx.applicationContext
        val raw = ctx.getSharedPreferences("cart", Context.MODE_PRIVATE).getString("lines", "[]") ?: "[]"
        _lines.value = runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                CartLine(o.getString("productId"), o.getString("sellerUid"), o.optString("sellerName"),
                    o.getString("name"), o.getDouble("price"), o.optString("image"),
                    o.optString("categoryId"), o.optString("variant"), o.getInt("qty"))
            }
        }.getOrDefault(emptyList())
    }

    private fun save(list: List<CartLine>) {
        _lines.value = list
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("productId", it.productId).put("sellerUid", it.sellerUid)
                .put("sellerName", it.sellerName).put("name", it.name).put("price", it.price)
                .put("image", it.image).put("categoryId", it.categoryId).put("variant", it.variant)
                .put("qty", it.qty))
        }
        appContext?.getSharedPreferences("cart", Context.MODE_PRIVATE)?.edit()?.putString("lines", a.toString())?.apply()
    }

    fun add(line: CartLine) {
        val cur = _lines.value
        val existing = cur.firstOrNull { it.key == line.key }
        save(if (existing == null) cur + line else cur.map { if (it.key == line.key) it.copy(qty = it.qty + line.qty) else it })
    }

    fun setQty(key: String, qty: Int) =
        save(if (qty <= 0) _lines.value.filter { it.key != key } else _lines.value.map { if (it.key == key) it.copy(qty = qty) else it })

    fun remove(key: String) = save(_lines.value.filter { it.key != key })
    fun clear() = save(emptyList())
}
