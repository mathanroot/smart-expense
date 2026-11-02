package com.smartexpense.data.repository

import com.smartexpense.data.dao.CategoryDao
import com.smartexpense.data.entity.CategoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface CategoryRepository {
    fun getAllCategories(): Flow<List<CategoryEntity>>
    suspend fun getAllCategoriesSync(): List<CategoryEntity>
    suspend fun getCategoryById(id: Long): CategoryEntity?
    suspend fun getDefaultCategory(): CategoryEntity?
    suspend fun insertCategory(category: CategoryEntity): Long
    suspend fun insertCategories(categories: List<CategoryEntity>)
    suspend fun updateCategory(category: CategoryEntity)
    suspend fun deleteCategory(category: CategoryEntity)
    suspend fun deleteAllCategories()
}

class CategoryRepositoryImpl(
    private val categoryDao: CategoryDao
) : CategoryRepository {
    override fun getAllCategories(): Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    override suspend fun getAllCategoriesSync(): List<CategoryEntity> = withContext(Dispatchers.IO) {
        categoryDao.getAllCategoriesSync()
    }

    override suspend fun getCategoryById(id: Long): CategoryEntity? = withContext(Dispatchers.IO) {
        categoryDao.getCategoryById(id)
    }

    override suspend fun getDefaultCategory(): CategoryEntity? = withContext(Dispatchers.IO) {
        categoryDao.getDefaultCategory()
    }

    override suspend fun insertCategory(category: CategoryEntity): Long = withContext(Dispatchers.IO) {
        categoryDao.insertCategory(category)
    }

    override suspend fun insertCategories(categories: List<CategoryEntity>) = withContext(Dispatchers.IO) {
        categoryDao.insertCategories(categories)
    }

    override suspend fun updateCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        categoryDao.updateCategory(category)
    }

    override suspend fun deleteCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        categoryDao.deleteCategory(category)
    }

    override suspend fun deleteAllCategories() = withContext(Dispatchers.IO) {
        categoryDao.deleteAllCategories()
    }
}
