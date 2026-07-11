package com.local.tvweblauncher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class BookmarkStore(context: Context) {
    private val preferences = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)

    fun load(): List<Bookmark> {
        val raw = preferences.getString(KEY_BOOKMARKS, null) ?: return BookmarkDefaults.neutralBookmarks
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val title = item.optString("title").trim()
                    val url = item.optString("url").trim()
                    if (title.isNotEmpty() && url.isNotEmpty()) {
                        add(
                            Bookmark(
                                id = item.optString("id", UUID.randomUUID().toString()),
                                title = title,
                                url = url,
                            ),
                        )
                    }
                }
            }.ifEmpty { BookmarkDefaults.neutralBookmarks }
        }.getOrDefault(BookmarkDefaults.neutralBookmarks)
    }

    fun save(bookmarks: List<Bookmark>) {
        val array = JSONArray()
        bookmarks.forEach { bookmark ->
            array.put(
                JSONObject()
                    .put("id", bookmark.id)
                    .put("title", bookmark.title)
                    .put("url", bookmark.url),
            )
        }
        preferences.edit().putString(KEY_BOOKMARKS, array.toString()).apply()
    }

    companion object {
        private const val KEY_BOOKMARKS = "bookmarks"
    }
}
