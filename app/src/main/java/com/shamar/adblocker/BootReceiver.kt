package com.shamar.adblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!c.getSharedPreferences("ab", Context.MODE_PRIVATE).getBoolean("boot", false)) return
        if (VpnService.prepare(c) != null) return
        try {
            val s = Intent(c, AdVpnService::class.java)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s) else c.startService(s)
        } catch (e: Exception) {
        }
    }
}
