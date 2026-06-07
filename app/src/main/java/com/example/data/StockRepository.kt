package com.example.data

import kotlinx.coroutines.flow.Flow

class StockRepository(private val stockDao: StockDao) {
    val watchlist: Flow<List<StockEntity>> = stockDao.getWatchlist()

    suspend fun addStock(stock: StockEntity) {
        stockDao.insertStock(stock)
    }

    suspend fun removeStock(symbol: String) {
        stockDao.deleteStock(symbol)
    }
}
