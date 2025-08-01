package com.adso.estiloslili

import android.app.Application
import android.util.Log
import com.google.firebase.database.FirebaseDatabase

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(false)
        } catch (e: Exception) {
            Log.e("MyApplication", "Error setting persistence: ${e.message}")
        }
    }
}