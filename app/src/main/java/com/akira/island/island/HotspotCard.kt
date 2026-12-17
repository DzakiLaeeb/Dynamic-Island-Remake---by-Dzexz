package com.akira.island.island

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.service.HotspotStatus

@Composable
internal fun HotspotDetails(status: HotspotStatus) {
    val context = LocalContext.current
    val locked by IslandBus.locked.collectAsState()
    val haptic = rememberHaptic()
    val settingsLabel = tr("Настройки точки доступа", "Hotspot settings")
    val clientsText = status.clients?.let { trf("Подключено устройств: {0}", "Connected devices: {0}", it) }
        ?: tr("Число подключённых устройств недоступно", "Connected device count is unavailable")
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "hotspot-card" },
    ) {
        val narrow = maxWidth < 250.dp
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(IosGreen.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Ios.hotspot, null, tint = IosGreen, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    tr("Точка доступа", "Personal Hotspot"),
                    color = Color.White,
                    fontSize = 16.sp,
                    style = IslandType.titleStyle(16.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    clientsText,
                    color = IslandSecondaryInk,
                    fontSize = 13.sp,
                    style = IslandType.tabularStyle(13.sp, FontWeight.Medium),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!locked) {
                Spacer(Modifier.width(10.dp))
                Row(
                    Modifier
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(IosGreen.copy(alpha = 0.18f))
                        .clickable(role = Role.Button, onClickLabel = settingsLabel) {
                            haptic()
                            if (openHotspotSettings(context)) Controls.collapse()
                            else Toast.makeText(
                                context,
                                tr("Не удалось открыть настройки сети", "Couldn't open network settings"),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        .padding(horizontal = if (narrow) 10.dp else 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Ios.gear, if (narrow) settingsLabel else null, tint = IosGreen, modifier = Modifier.size(16.dp))
                    if (!narrow) {
                        Spacer(Modifier.width(6.dp))
                        FitText(
                            text = settingsLabel,
                            color = IosGreen,
                            max = 13.sp,
                            min = 11.sp,
                            weight = FontWeight.Medium.island,
                            modifier = Modifier.widthIn(max = 120.dp),
                            customizable = false,
                        )
                    }
                }
            }
        }
    }
}

private fun openHotspotSettings(context: Context): Boolean {
    // AOSP's optional settings route; fall back to the public wireless settings action on OEMs.
    for (action in listOf("android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val system = context.packageManager.resolveActivity(intent, PackageManager.MATCH_SYSTEM_ONLY) ?: continue
        intent.setClassName(system.activityInfo.packageName, system.activityInfo.name)
        if (runCatching { context.startActivity(intent) }.isSuccess) return true
    }
    return false
}
