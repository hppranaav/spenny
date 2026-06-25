package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val monthlyBudget: Double,
    val warnThreshold: Float = 0.8f, // range 0..1 (e.g., 0.8f is 80%)
    val colorHex: String, // Hex code (e.g. "#1DB954")
    val iconName: String = "category"
)
