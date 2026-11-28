package com.shamar.adblocker

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var stats: TextView
    private lateinit var toggle: Button
    private lateinit var whiteList: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(48, 96, 48, 48)
        root.gravity = Gravity.CENTER_HORIZONTAL

        val title = TextView(this)
        title.text = "AdBlocker"
        title.textSize = 30f
        root.addView(title)

        status = TextView(this)
        status.textSize = 18f
        status.setPadding(0, 32, 0, 16)
        root.addView(status)

        toggle = Button(this)
        toggle.setOnClickListener { onToggle() }
        root.addView(toggle)

        stats = TextView(this)
        stats.textSize = 16f
        stats.setPadding(0, 32, 0, 32)
        root.addView(stats)

        val input = EditText(this)
        input.hint = "Whitelist domain (example.com)"
        root.addView(input)

        val add = Button(this)
        add.text = "Add to whitelist"
        add.setOnClickListener {
            val d = input.text.toString().trim().lowercase()
            if (d.isNotEmpty()) {
                val prefs = getSharedPreferences("ab", MODE_PRIVATE)
                val set = HashSet(prefs.getStringSet("white", emptySet()) ?: emptySet())
                set.add(d)
                prefs.edit().putStringSet("white", set).apply()
                input.setText("")
                refresh()
            }
        }
        root.addView(add)

        val clear = Button(this)
        clear.text = "Clear whitelist"
        clear.setOnClickListener {
            getSharedPreferences("ab", MODE_PRIVATE).edit().remove("white").apply()
            refresh()
        }
        root.addView(clear)

        whiteList = TextView(this)
        whiteList.setPadding(0, 24, 0, 0)
        root.addView(whiteList)

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun onToggle() {
        if (AdVpnService.running) {
            startService(Intent(this, AdVpnService::class.java).setAction("STOP"))
        } else {
            val i = VpnService.prepare(this)
            if (i != null) startActivityForResult(i, 1) else startVpn()
        }
    }

    private fun startVpn() {
        startService(Intent(this, AdVpnService::class.java))
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1 && resultCode == RESULT_OK) startVpn()
    }

    private fun refresh() {
        val on = AdVpnService.running
        status.text = if (on) "Status: ON" else "Status: OFF"
        toggle.text = if (on) "Turn OFF" else "Turn ON"
        stats.text = "Blocked: ${AdVpnService.blocked.get()} / ${AdVpnService.total.get()} requests"
        val w = getSharedPreferences("ab", MODE_PRIVATE).getStringSet("white", emptySet()) ?: emptySet()
        whiteList.text = if (w.isEmpty()) "Whitelist: (empty)" else "Whitelist:\n" + w.joinToString("\n")
    }
}
