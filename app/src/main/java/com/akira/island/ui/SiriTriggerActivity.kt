package com.akira.island.ui

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import com.akira.island.core.IslandBus
import com.akira.island.core.Lang
import com.akira.island.core.siriTr
import com.akira.island.data.LauncherVisibility
import com.akira.island.data.SettingsRepo

/**
 * Transparent zero-flicker trigger activity for:
 * 1. Infinix Hot 60 Pro / XOS One-Tap AI Button (via the `.SiriLauncher` alias labeled "Siri Island")
 * 2. Android Default Digital Assistant (`android.intent.action.ASSIST`)
 *
 * Immediately invokes the Liquid Glass Siri AI overlay in Dynamic Island and finishes without animation.
 */
class SiriTriggerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsRepo.init(this)
        Lang.init(this)

        if (IslandBus.serviceRunning.value) {
            IslandBus.openSiriAi()
        } else {
            Toast.makeText(
                this,
                siriTr(
                    "Сначала включите службу Dynamic Island в настройках.",
                    "Enable the Dynamic Island service first.",
                    "Aktifkan layanan Dynamic Island terlebih dahulu.",
                ),
                Toast.LENGTH_SHORT,
            ).show()
            val intent = LauncherVisibility.settingsIntent(this).apply {
                putExtra(MainActivity.EXTRA_OPEN_SCREEN, MainActivity.EXTRA_SCREEN_SIRI_AI)
            }
            runCatching { startActivity(intent) }
        }

        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
