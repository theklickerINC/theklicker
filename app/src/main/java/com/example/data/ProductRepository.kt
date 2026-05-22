package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first

class ProductRepository(
    private val productDao: ProductDao,
    private val wishlistDao: WishlistDao,
    private val searchHistoryDao: SearchHistoryDao
) {
    val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val wishlistProductIds: Flow<List<Int>> = wishlistDao.getWishlistProductIds()
    val recentSearches: Flow<List<SearchHistoryEntity>> = searchHistoryDao.getRecentSearches()

    suspend fun checkAndPopulateDatabase() {
        if (productDao.getProductsCount() == 0) {
            productDao.insertProducts(MockCatalog.items)
        }
    }

    fun getProductById(id: Int): Flow<ProductEntity?> {
        return productDao.getProductById(id)
    }

    suspend fun getProductByIdSuspend(id: Int): ProductEntity? {
        return productDao.getProductByIdSuspend(id)
    }

    fun getProductsByCategory(category: String): Flow<List<ProductEntity>> {
        return productDao.getProductsByCategory(category)
    }

    fun searchProducts(query: String): Flow<List<ProductEntity>> {
        return productDao.searchProducts(query)
    }

    suspend fun toggleWishlist(productId: Int) {
        val currentWishlist = wishlistProductIds.first()
        if (currentWishlist.contains(productId)) {
            wishlistDao.deleteWishlistItem(productId)
        } else {
            wishlistDao.insertWishlistItem(WishlistEntity(productId = productId))
        }
    }

    fun isProductInWishlist(productId: Int): Flow<Boolean> {
        return wishlistDao.isInWishlist(productId)
    }

    suspend fun addSearchQuery(query: String) {
        if (query.trim().isNotEmpty()) {
            searchHistoryDao.insertSearchQuery(SearchHistoryEntity(query = query.trim()))
        }
    }

    suspend fun clearHistory() {
        searchHistoryDao.clearSearchHistory()
    }
}
