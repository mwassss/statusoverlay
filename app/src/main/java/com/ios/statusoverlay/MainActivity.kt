package com.ios.statusoverlay

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var statusText: TextView
    private lateinit var toggleButton: Button

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            updateUi()
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            tryStartOverlay()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        toggleButton = findViewById(R.id.toggleButton)

        toggleButton.setOnClickListener {
            if (OverlayService.isRunning) {
                stopService(Intent(this, OverlayService::class.java))
                updateUi()
            } else {
                requestPermissionsAndStart()
            }
        }

        findViewById<Button>(R.id.permissionButton).setOnClickListener {
            openOverlayPermissionSettings()
        }
    }

    override fun onResume() {
        super.onResume()
        updateUi()
    }

    private fun requestPermissionsAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            openOverlayPermissionSettings()
            return
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            tryStartOverlay()
        }
    }

    private fun tryStartOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            updateUi()
            return
        }
        ContextCompat.startForegroundService(
            this,
            Intent(this, OverlayService::class.java)
        )
        updateUi()
    }

    private fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        overlayPermissionLauncher.launch(intent)
    }

    private fun updateUi() {
        val overlayAllowed = Settings.canDrawOverlays(this)
        findViewById<Button>(R.id.permissionButton).isEnabled = !overlayAllowed

        if (OverlayService.isRunning) {
            statusText.text = getString(R.string.status_active)
            toggleButton.text = getString(R.string.stop_overlay)
        } else if (!overlayAllowed) {
            statusText.text = getString(R.string.status_permission_needed)
            toggleButton.text = getString(R.string.allow_permission)
        } else {
            statusText.text = getString(R.string.status_ready)
            toggleButton.text = getString(R.string.start_overlay)
        }
    }
}
