package com.shamar.adblocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.Executors

class AdVpnService : VpnService() {

    companion object {
        @Volatile var running = false
        // Selectable upstream resolvers (index saved in prefs "dns")
        val DNS_SETS = arrayOf(
            arrayOf("1.1.1.1", "1.0.0.1"),          // Cloudflare
            arrayOf("8.8.8.8", "8.8.4.4"),          // Google
            arrayOf("9.9.9.9", "149.112.112.112"),  // Quad9
            arrayOf("94.140.14.14", "94.140.15.15") // AdGuard
        )
    }

    private var tun: ParcelFileDescriptor? = null
    private var thread: Thread? = null
    private val pool = Executors.newFixedThreadPool(16)

    override fun onCreate() {
        super.onCreate()
        I18n.load(this)
        Stats.init(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopVpn()
            return START_NOT_STICKY
        }
        startVpn()
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel("ab", "AdBlocker", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "ab")
        else Notification.Builder(this)
        return b.setContentTitle(I18n.t("notif_title"))
            .setContentText(I18n.t("notif_text"))
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private fun startVpn() {
        try { startForeground(1, buildNotification()) } catch (e: Exception) {}
        if (running) return
        val b = Builder()
            .setSession("AdBlocker")
            .addAddress("10.0.0.2", 32)
            .addDnsServer("10.0.0.1")
            .addRoute("10.0.0.1", 32)
        val prefs = getSharedPreferences("ab", MODE_PRIVATE)
        for (pkg in prefs.getStringSet("bypass", emptySet()) ?: emptySet()) {
            try { b.addDisallowedApplication(pkg) } catch (e: Exception) {}
        }
        tun = b.establish()
        if (tun == null) {
            stopSelf()
            return
        }
        running = true
        thread = Thread {
            Filter.ensureLoaded(this)
            loop()
        }.also { it.start() }
    }

    private fun stopVpn() {
        running = false
        Stats.save(this)
        try { tun?.close() } catch (e: Exception) {}
        tun = null
        try { stopForeground(true) } catch (e: Exception) {}
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        try { tun?.close() } catch (e: Exception) {}
        super.onDestroy()
    }

    override fun onRevoke() {
        stopVpn()
    }

    private fun loop() {
        val fd = tun ?: return
        val input = FileInputStream(fd.fileDescriptor)
        val output = FileOutputStream(fd.fileDescriptor)
        val buf = ByteArray(32767)
        try {
            while (running) {
                val n = input.read(buf)
                if (n > 0) handle(buf.copyOf(n), output)
            }
        } catch (e: Exception) {
        }
    }

    private fun handle(p: ByteArray, out: FileOutputStream) {
        if (p.size < 28) return
        if ((p[0].toInt() shr 4) != 4) return
        val ihl = (p[0].toInt() and 0x0F) * 4
        if (p[9].toInt() != 17) return
        if (p.size < ihl + 8) return
        val dstPort = ((p[ihl + 2].toInt() and 0xff) shl 8) or (p[ihl + 3].toInt() and 0xff)
        if (dstPort != 53) return
        val dns = p.copyOfRange(ihl + 8, p.size)
        if (dns.size < 13) return

        val sb = StringBuilder()
        var i = 12
        while (i < dns.size && dns[i].toInt() != 0) {
            val len = dns[i].toInt() and 0xff
            if (i + 1 + len > dns.size) return
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(dns, i + 1, len, Charsets.US_ASCII))
            i += len + 1
        }
        val qEnd = i + 5
        if (qEnd > dns.size) return
        val domain = sb.toString().lowercase()

        val verdict = Filter.decide(this, domain)
        val t = Stats.total.incrementAndGet()
        if (verdict.blocked) Stats.blocked.incrementAndGet()
        Stats.add(verdict)
        if (t % 20 == 0) Stats.save(this)

        if (verdict.blocked) {
            val r = dns.copyOfRange(0, qEnd)
            r[2] = 0x81.toByte()
            r[3] = 0x83.toByte()
            r[6] = 0; r[7] = 0; r[8] = 0; r[9] = 0; r[10] = 0; r[11] = 0
            try { synchronized(out) { out.write(wrap(p, ihl, r)) } } catch (e: Exception) {}
        } else {
            pool.execute {
                val prefs = getSharedPreferences("ab", MODE_PRIVATE)
                val sel = prefs.getInt("dns", 0)
                // Try the user's chosen resolver first, then silently fall through the others
                // if it doesn't answer (bad network config, ISP interference, etc). This fixes
                // "this site can't be reached" without the user having to open Settings.
                val order = (listOf(sel) + DNS_SETS.indices.filter { it != sel }).filter { it in DNS_SETS.indices }
                var resp: ByteArray? = null
                var workingIdx = -1
                for (idx in order) {
                    for (up in DNS_SETS[idx]) {
                        try {
                            val s = DatagramSocket()
                            try {
                                protect(s)
                                s.soTimeout = 2500
                                s.send(DatagramPacket(dns, dns.size, InetAddress.getByName(up), 53))
                                val rb = ByteArray(4096)
                                val rp = DatagramPacket(rb, rb.size)
                                s.receive(rp)
                                resp = rb.copyOf(rp.length)
                            } finally {
                                s.close()
                            }
                        } catch (e: Exception) {
                        }
                        if (resp != null) { workingIdx = idx; break }
                    }
                    if (resp != null) break
                }
                // If a resolver other than the saved one answered, remember it so the app
                // keeps using a working DNS instead of failing again on the next request.
                if (workingIdx >= 0 && workingIdx != sel) {
                    prefs.edit().putInt("dns", workingIdx).apply()
                }
                val r = resp
                if (r != null) {
                    try { synchronized(out) { out.write(wrap(p, ihl, r)) } } catch (e: Exception) {}
                }
            }
        }
    }

    private fun wrap(req: ByteArray, ihl: Int, dns: ByteArray): ByteArray {
        val total = 28 + dns.size
        val r = ByteArray(total)
        r[0] = 0x45
        r[2] = (total shr 8).toByte(); r[3] = total.toByte()
        r[8] = 64; r[9] = 17
        System.arraycopy(req, 16, r, 12, 4)
        System.arraycopy(req, 12, r, 16, 4)
        var sum = 0
        for (k in 0 until 20 step 2) {
            sum += ((r[k].toInt() and 0xff) shl 8) or (r[k + 1].toInt() and 0xff)
        }
        while (sum shr 16 != 0) sum = (sum and 0xffff) + (sum shr 16)
        val c = sum.inv() and 0xffff
        r[10] = (c shr 8).toByte(); r[11] = c.toByte()
        r[20] = req[ihl + 2]; r[21] = req[ihl + 3]
        r[22] = req[ihl]; r[23] = req[ihl + 1]
        val ul = 8 + dns.size
        r[24] = (ul shr 8).toByte(); r[25] = ul.toByte()
        System.arraycopy(dns, 0, r, 28, dns.size)
        return r
    }
}
