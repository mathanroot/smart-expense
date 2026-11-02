package com.smartexpense.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartexpense.data.dao.CategoryDao
import com.smartexpense.data.dao.ExpenseDao
import com.smartexpense.data.dao.PaymentMethodDao
import com.smartexpense.data.entity.CategoryEntity
import com.smartexpense.data.entity.ExpenseEntity
import com.smartexpense.data.entity.PaymentMethodEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ExpenseEntity::class,
        CategoryEntity::class,
        PaymentMethodEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ExpenseDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun paymentMethodDao(): PaymentMethodDao

    companion object {
        const val DATABASE_NAME = "smart_expense_database"

        @Volatile
        private var INSTANCE: ExpenseDatabase? = null

        fun getInstance(context: Context): ExpenseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): ExpenseDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ExpenseDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed default categories and payment methods asynchronously
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultData(getInstance(context))
                        }
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
        }

        suspend fun seedDefaultData(database: ExpenseDatabase) {
            val categoryDao = database.categoryDao()
            val paymentMethodDao = database.paymentMethodDao()

            if (categoryDao.getCount() == 0) {
                val defaultCategories = listOf(
                    CategoryEntity(id = 1, name = "Food", icon = "restaurant", color = "#FF7043", isDefault = true),
                    CategoryEntity(id = 2, name = "Travel", icon = "directions_car", color = "#42A5F5", isDefault = false),
                    CategoryEntity(id = 3, name = "Fuel", icon = "local_gas_station", color = "#FFA726", isDefault = false),
                    CategoryEntity(id = 4, name = "Shopping", icon = "shopping_bag", color = "#AB47BC", isDefault = false),
                    CategoryEntity(id = 5, name = "Groceries", icon = "local_grocery_store", color = "#66BB6A", isDefault = false),
                    CategoryEntity(id = 6, name = "Medical", icon = "medical_services", color = "#EF5350", isDefault = false),
                    CategoryEntity(id = 7, name = "Electricity", icon = "bolt", color = "#FFEE58", isDefault = false),
                    CategoryEntity(id = 8, name = "Rent", icon = "home", color = "#26A69A", isDefault = false),
                    CategoryEntity(id = 9, name = "Entertainment", icon = "movie", color = "#EC407A", isDefault = false),
                    CategoryEntity(id = 10, name = "Education", icon = "school", color = "#5C6BC0", isDefault = false),
                    CategoryEntity(id = 11, name = "Bills", icon = "receipt_long", color = "#78909C", isDefault = false),
                    CategoryEntity(id = 12, name = "Personal", icon = "person", color = "#8D6E63", isDefault = false),
                    CategoryEntity(id = 13, name = "Other", icon = "category", color = "#7E57C2", isDefault = false)
                )
                categoryDao.insertCategories(defaultCategories)
            }

            if (paymentMethodDao.getCount() == 0) {
                val defaultMethods = listOf(
                    PaymentMethodEntity(id = 1, name = "UPI", isDefault = true),
                    PaymentMethodEntity(id = 2, name = "Cash", isDefault = false),
                    PaymentMethodEntity(id = 3, name = "Debit Card", isDefault = false),
                    PaymentMethodEntity(id = 4, name = "Credit Card", isDefault = false),
                    PaymentMethodEntity(id = 5, name = "Bank Transfer", isDefault = false),
                    PaymentMethodEntity(id = 6, name = "Other", isDefault = false)
                )
                paymentMethodDao.insertPaymentMethods(defaultMethods)
            }
        }
    }
}
