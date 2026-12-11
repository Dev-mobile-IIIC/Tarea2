package com.example.myfi.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val isDefault: Boolean
)

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    type = CategoryType.valueOf(type),
    isDefault = isDefault
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    type = type.name,
    isDefault = isDefault
)
