package com.shamar.adblocker

import android.content.Intent
import android.graphics.drawable.Icon
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile: one tap to turn protection ON / OFF. */
class QuickTile : TileService() {

    override fun onStartListening() {
        refresh()
    }

    override fun onClick() {
        if (AdVpnService.running) {
            startService(Intent(this, AdVpnService::class.java).setAction("STOP"))
        } else if (VpnService.prepare(this) != null) {
            // VPN permission not granted yet: open the app so the user can approve it
            val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            @Suppress("DEPRECATION")
            startActivityAndCollapse(i)
            return
        } else {
            val i = Intent(this, AdVpnService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        }
        // the service flips its state a moment later
        Handler(Looper.getMainLooper()).postDelayed({ refresh() }, 600)
    }

    private fun refresh() {
        val t = qsTile ?: return
        t.label = "AdBlocker"
        t.icon = Icon.createWithResource(this, android.R.drawable.ic_lock_lock)
        t.state = if (AdVpnService.running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.updateTile()
    }
}
