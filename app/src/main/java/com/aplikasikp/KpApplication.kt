package com.aplikasikp

import android.app.Application
import com.aplikasikp.data.firebase.FirebaseInitializer
import com.aplikasikp.di.appModule
import com.aplikasikp.di.repositoryModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class KpApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        

        startKoin {
            androidContext(this@KpApplication)
            modules(appModule, repositoryModule)
        }

        try {
            FirebaseInitializer.initialize(this)
        } catch (e: Exception) {
            // Log but don't crash — app can work with default settings
        }
        
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "kp_notifications",
                "Notifikasi KP",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi Sistem Pendaftaran KP"
            }
            val notificationManager = getSystemService(android.app.NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }
}