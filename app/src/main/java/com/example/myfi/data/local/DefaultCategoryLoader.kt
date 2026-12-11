package com.example.myfi.data.local

import android.content.Context
import com.example.myfi.domain.model.CategoryType
import org.json.JSONArray
import java.util.Locale

class DefaultCategoryLoader(private val context: Context) {
    fun load(): List<CategoryEntity> {
        val json = context.assets.open("default_categories.json").bufferedReader().use { it.readText() }
        val items = JSONArray(json)
        val language = context.resources.configuration.locales
            .get(0)
            ?.language
            ?: Locale.getDefault().language
        val ids = mutableSetOf<String>()

        return List(items.length()) { index ->
            val item = items.getJSONObject(index)
            val id = item.getString("id")
            require(id.isNotBlank() && ids.add(id)) { "Category IDs must be unique and nonblank." }

            val names = item.getJSONObject("names")
            val name = names.optString(language).takeIf(String::isNotBlank)
                ?: names.getString("en")
            require(name.isNotBlank()) { "Category names must not be blank." }

            CategoryEntity(
                id = id,
                name = name,
                type = CategoryType.valueOf(item.getString("type")).name,
                isDefault = true
            )
        }
    }
}
