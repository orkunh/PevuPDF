package com.pevuPDF.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RecentFile(
    val uri: String,
    val name: String,
    val size: Long,
    val lastOpened: Long,
    val favorite: Boolean = false,
)

/** Son kullanılanlar, favoriler ve tema tercihi. Yalnızca URI ve meta veri saklanır, dosya içeriği saklanmaz. */
class RecentStore(context: Context) {
    private val prefs = context.getSharedPreferences("pevu_pdf", Context.MODE_PRIVATE)

    var themeMode: Int
        get() = prefs.getInt("theme", 0) // 0 sistem, 1 açık, 2 koyu
        set(value) { prefs.edit().putInt("theme", value).apply() }

    fun load(): List<RecentFile> = try {
        val arr = JSONArray(prefs.getString("recents", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            RecentFile(
                uri = o.getString("uri"),
                name = o.getString("name"),
                size = o.optLong("size", -1),
                lastOpened = o.optLong("last", 0),
                favorite = o.optBoolean("fav", false),
            )
        }.sortedByDescending { it.lastOpened }
    } catch (e: Exception) {
        emptyList()
    }

    fun save(list: List<RecentFile>) {
        val arr = JSONArray()
        list.take(200).forEach {
            arr.put(JSONObject().apply {
                put("uri", it.uri); put("name", it.name); put("size", it.size)
                put("last", it.lastOpened); put("fav", it.favorite)
            })
        }
        prefs.edit().putString("recents", arr.toString()).apply()
    }
}
