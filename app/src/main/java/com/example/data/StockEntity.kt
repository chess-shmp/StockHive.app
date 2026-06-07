package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watchlist")
data class StockEntity(
    @PrimaryKey val symbol: String,
    val companyName: String,
    val currentPrice: Double,
    val changePercent: Double,
    val isPositive: Boolean
)
