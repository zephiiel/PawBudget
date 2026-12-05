package com.zephiiel.zeplauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import android.widget.Toast

class UpdateInstallReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "ZepUpdater"
        const val ACTION_INSTALL_STATUS = "com.zephiiel.zeplauncher.UPDATE_INSTALL_STATUS"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmationIntent =
                    intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirmationIntent == null) {
                    Log.e(TAG, "Package installer did not provide its confirmation screen.")
                    Toast.makeText(context, "Could not open the installer confirmation.", Toast.LENGTH_LONG)
                        .show()
                } else {
                    confirmationIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirmationIntent)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Toast.makeText(context, "Zep Launcher updated.", Toast.LENGTH_LONG).show()
            }
            else -> {
                val status = intent.getIntExtra(
                    PackageInstaller.EXTRA_STATUS,
                    PackageInstaller.STATUS_FAILURE
                )
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                Log.e(TAG, "Update installation failed ($status): $detail")
                val message = if (status == PackageInstaller.STATUS_FAILURE_BLOCKED) {
                    "Android blocked installation. Allow Zep Launcher to install apps in Settings."
                } else {
                    "Update installation failed: ${detail.ifBlank { "Android rejected the APK." }}"
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }
}
