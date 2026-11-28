package com.shamar.adblocker

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/** Device-admin receiver. While active, the app cannot be uninstalled until admin is turned off. */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        I18n.t("lock_disable_warn")
}
