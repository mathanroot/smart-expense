package com.smartexpense

import android.app.Application
import com.smartexpense.core.database.ExpenseDatabase
import com.smartexpense.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmartExpenseApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Ensure database default seed is initialized
        CoroutineScope(Dispatchers.IO).launch {
            ExpenseDatabase.seedDefaultData(container.database)
        }
    }
}
