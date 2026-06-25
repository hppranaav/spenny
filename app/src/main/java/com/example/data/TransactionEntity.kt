package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val description: String,
    val categoryName: String,
    val dateTimestamp: Long, // Epoch millis for timeline trend
    val isRecurring: Boolean = false, // true list recurring costs, false list variable cost
    val label: String = "" // custom tag/label for subsets or searching
)
