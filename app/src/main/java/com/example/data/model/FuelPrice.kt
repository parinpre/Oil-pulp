package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fuel_prices")
data class FuelPrice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // "yyyy-MM-dd"
    val fuelType: String, // "Gasohol 95", etc.
    val price: Double,
    val updatedAt: Long = System.currentTimeMillis()
)
