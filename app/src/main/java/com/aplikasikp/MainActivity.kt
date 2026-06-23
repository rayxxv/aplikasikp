package com.aplikasikp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.aplikasikp.databinding.ActivityMainBinding
import com.aplikasikp.ui.base.BaseActivity
import com.aplikasikp.domain.repository.AuthRepository
import org.koin.android.ext.android.inject
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : BaseActivity<ActivityMainBinding>() {

    private lateinit var navController: NavController
    private val authRepository: AuthRepository by inject()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            saveFcmTokenIfLoggedIn()
        } else {
            Toast.makeText(
                this,
                "Anda tidak akan menerima notifikasi status KP jika izin ditolak",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun getViewBinding(): ActivityMainBinding =
        ActivityMainBinding.inflate(layoutInflater)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        askNotificationPermission()
        checkBatteryOptimizations()
        saveFcmTokenIfLoggedIn()

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController
    }

    override fun onResume() {
        super.onResume()
        saveFcmTokenIfLoggedIn()
    }

    private fun saveFcmTokenIfLoggedIn() {
        lifecycleScope.launch {
            val uid = authRepository.getCurrentUserId()
            if (uid != null) {
                try {
                    val token = FirebaseMessaging.getInstance().token.await()
                    authRepository.saveFcmToken(uid, token)
                } catch (e: Throwable) {

                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }



    private fun checkBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                AlertDialog.Builder(this)
                    .setTitle("Optimasi Notifikasi")
                    .setMessage("Agar notifikasi push real-time dapat berjalan optimal dan tidak tertunda oleh sistem, silakan nonaktifkan optimasi baterai untuk aplikasi ini.")
                    .setPositiveButton("Nonaktifkan") { _, _ ->
                        try {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                android.net.Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        } catch (_: Exception) {
                            try {
                                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            } catch (_: Exception) {
                                startActivity(Intent(Settings.ACTION_SETTINGS))
                            }
                        }
                    }
                    .setNegativeButton("Nanti", null)
                    .show()
            }
        }
    }
}