package com.example.myfi.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.myfi.domain.model.Transaction
import java.time.LocalDate

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId"), Index("date")]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val amount: Double,
    val categoryId: String,
    val date: LocalDate,
    val note: String?,
    val receiptUri: String?,
    val latitude: Double?,
    val longitude: Double?,
    val locationName: String?,
    val locationAddress: String?
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    amount = amount,
    categoryId = categoryId,
    date = date,
    note = note,
    receiptUri = receiptUri,
    latitude = latitude,
    longitude = longitude,
    locationName = locationName,
    locationAddress = locationAddress
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    amount = amount,
    categoryId = categoryId,
    date = date,
    note = note,
    receiptUri = receiptUri,
    latitude = latitude,
    longitude = longitude,
    locationName = locationName,
    locationAddress = locationAddress
)
