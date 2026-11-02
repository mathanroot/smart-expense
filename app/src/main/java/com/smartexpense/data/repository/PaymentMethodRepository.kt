package com.smartexpense.data.repository

import com.smartexpense.data.dao.PaymentMethodDao
import com.smartexpense.data.entity.PaymentMethodEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface PaymentMethodRepository {
    fun getAllPaymentMethods(): Flow<List<PaymentMethodEntity>>
    suspend fun getAllPaymentMethodsSync(): List<PaymentMethodEntity>
    suspend fun getPaymentMethodById(id: Long): PaymentMethodEntity?
    suspend fun getDefaultPaymentMethod(): PaymentMethodEntity?
    suspend fun insertPaymentMethod(method: PaymentMethodEntity): Long
    suspend fun insertPaymentMethods(methods: List<PaymentMethodEntity>)
    suspend fun updatePaymentMethod(method: PaymentMethodEntity)
    suspend fun deletePaymentMethod(method: PaymentMethodEntity)
    suspend fun deleteAllPaymentMethods()
}

class PaymentMethodRepositoryImpl(
    private val paymentMethodDao: PaymentMethodDao
) : PaymentMethodRepository {
    override fun getAllPaymentMethods(): Flow<List<PaymentMethodEntity>> = paymentMethodDao.getAllPaymentMethods()

    override suspend fun getAllPaymentMethodsSync(): List<PaymentMethodEntity> = withContext(Dispatchers.IO) {
        paymentMethodDao.getAllPaymentMethodsSync()
    }

    override suspend fun getPaymentMethodById(id: Long): PaymentMethodEntity? = withContext(Dispatchers.IO) {
        paymentMethodDao.getPaymentMethodById(id)
    }

    override suspend fun getDefaultPaymentMethod(): PaymentMethodEntity? = withContext(Dispatchers.IO) {
        paymentMethodDao.getDefaultPaymentMethod()
    }

    override suspend fun insertPaymentMethod(method: PaymentMethodEntity): Long = withContext(Dispatchers.IO) {
        paymentMethodDao.insertPaymentMethod(method)
    }

    override suspend fun insertPaymentMethods(methods: List<PaymentMethodEntity>) = withContext(Dispatchers.IO) {
        paymentMethodDao.insertPaymentMethods(methods)
    }

    override suspend fun updatePaymentMethod(method: PaymentMethodEntity) = withContext(Dispatchers.IO) {
        paymentMethodDao.updatePaymentMethod(method)
    }

    override suspend fun deletePaymentMethod(method: PaymentMethodEntity) = withContext(Dispatchers.IO) {
        paymentMethodDao.deletePaymentMethod(method)
    }

    override suspend fun deleteAllPaymentMethods() = withContext(Dispatchers.IO) {
        paymentMethodDao.deleteAllPaymentMethods()
    }
}
