package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val brand: String,
    val category: String,
    val imageUrl: String,
    val rating: Float,
    val reviewsCount: Int,
    val priceAmazon: Double,
    val priceBestBuy: Double,
    val priceWalmart: Double,
    val priceKlicker: Double,
    val description: String,
    val specs: String, // Semi-colon separated key-value specs: "CPU: Apple M3; RAM: 16GB"
    val pros: String, // Newline or comma separated
    val cons: String, // Newline or comma separated
    val priceHistoryCsv: String // Month-by-month historical prices: "1299,1249,1279,1250,1199,1149"
) {
    // Helper to find the lowest price and the retailer offering it
    fun getLowestPriceAndRetailer(): Pair<Double, String> {
        val prices = listOf(
            priceAmazon to "Amazon",
            priceBestBuy to "BestBuy",
            priceWalmart to "Walmart",
            priceKlicker to "Klicker Store"
        ).filter { it.first > 0.0 }
        
        if (prices.isEmpty()) return 0.0 to "None"
        return prices.minByOrNull { it.first } ?: (0.0 to "None")
    }

    // Helper to get all available prices
    fun getPricesList(): List<Pair<String, Double>> {
        return listOf(
            "Amazon" to priceAmazon,
            "BestBuy" to priceBestBuy,
            "Walmart" to priceWalmart,
            "Klicker Store" to priceKlicker
        ).filter { it.second > 0.0 }
    }
}

@Entity(tableName = "wishlist")
data class WishlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val query: String,
    val timestamp: Long = System.currentTimeMillis()
)
