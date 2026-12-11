package com.example.myfi

import android.app.Application
import com.example.myfi.data.local.AppDatabase
import com.example.myfi.data.local.RoomDataRepository
import com.example.myfi.domain.repository.DataRepository

class MyFiApplication : Application() {
    val database by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppDatabase.getDatabase(this)
    }

    val repository: DataRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        RoomDataRepository(database)
    }
}
