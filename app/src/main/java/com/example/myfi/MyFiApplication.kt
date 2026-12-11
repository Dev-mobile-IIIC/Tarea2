package com.example.myfi

import android.app.Application
import com.example.myfi.data.memory.MemoryDataRepository
import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.domain.repository.DataRepository
import org.json.JSONArray

class MyFiApplication : Application() {
    val repository: DataRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        MemoryDataRepository(loadDefaultCategories())
    }

    private fun loadDefaultCategories(): List<Category> {
        val json = assets.open("default_categories.json").bufferedReader().use { it.readText() }
        val items = JSONArray(json)
        val language = resources.configuration.locales[0].language
        val ids = mutableSetOf<String>()
        return List(items.length()) { index ->
            val item = items.getJSONObject(index)
            val id = item.getString("id")
            val names = item.getJSONObject("names")
            val name = names.optString(language, names.getString("en"))
            require(id.isNotBlank() && ids.add(id)) { "Category IDs must be unique and nonblank." }
            require(name.isNotBlank()) { "Category names must not be blank." }
            Category(id, name, CategoryType.valueOf(item.getString("type")), isDefault = true)
        }
    }
}
