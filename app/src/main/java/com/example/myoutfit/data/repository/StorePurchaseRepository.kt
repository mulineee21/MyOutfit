package com.example.myoutfit.data.repository

import com.example.myoutfit.data.local.dao.StorePurchaseDao
import com.example.myoutfit.data.local.entity.StorePurchase
import kotlinx.coroutines.flow.Flow

interface StorePurchaseRepository {
    fun getAllPurchases(): Flow<List<StorePurchase>>
    suspend fun insertPurchase(purchase: StorePurchase): Long
    suspend fun updatePurchase(purchase: StorePurchase)
    suspend fun deletePurchase(purchase: StorePurchase)
}

class StorePurchaseRepositoryImpl(
    private val storePurchaseDao: StorePurchaseDao
) : StorePurchaseRepository {

    override fun getAllPurchases(): Flow<List<StorePurchase>> =
        storePurchaseDao.getAllPurchases()

    override suspend fun insertPurchase(purchase: StorePurchase): Long =
        storePurchaseDao.insertPurchase(purchase)

    override suspend fun updatePurchase(purchase: StorePurchase) {
        storePurchaseDao.updatePurchase(purchase)
    }

    override suspend fun deletePurchase(purchase: StorePurchase) {
        storePurchaseDao.deletePurchase(purchase)
    }
}
