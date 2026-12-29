package com.example

import android.app.Application
import com.example.data.A1Database
import com.example.data.DocumentRepository

class AppContainer(application: Application) {
    private val database: A1Database = A1Database.getInstance(application)
    val repository: DocumentRepository = DocumentRepository(application, database.documentDao())
}

class A1ProApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
