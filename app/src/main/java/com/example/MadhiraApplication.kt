package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class MadhiraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApplicationId("1:744765664693:android:89381c81119b59e7")
                    .setProjectId("madhira-one")
                    .setApiKey("AIzaSyB12345ExampleDummyKeyForClientAuthInit")
                    .setDatabaseUrl("https://madhira-one-default-rtdb.asia-southeast1.firebasedatabase.app")
                    .setStorageBucket("madhira-one.appspot.com")
                    .build()
                FirebaseApp.initializeApp(this, options)
                Log.i("MadhiraApplication", "FirebaseApp initialized programmatically")
            } else {
                Log.i("MadhiraApplication", "FirebaseApp auto-initialized from resources")
            }
        } catch (e: Exception) {
            Log.e("MadhiraApplication", "Firebase initialization error: ${e.message}")
        }
    }
}
