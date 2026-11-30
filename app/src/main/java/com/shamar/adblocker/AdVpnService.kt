package com.shamar.adblocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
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
        // Fallback DNS servers; the DNS servers of the real network are tried first
        val FALLBACK = arrayOf("1.1.1.1", "8.8.8.8", "9.9.9.9")
        // Addresses from the TEST-NET-1 block (RFC 5737): they can never clash with a real network
        const val VPN_ADDR = "192.0.2.2"
        const val VPN_DNS = "192.0.2.1"
    }

    @Volatile private var dnsList: List<String> = emptyList()
    @Volatile private var dnsStamp = 0L

    /** DNS servers of the real (non-VPN) network. Some carriers block 1.1.1.1 / 8.8.8.8, their own DNS always works. */
    @Suppress("DEPRECATION")
    private fun refreshDns() {
        val out = ArrayList<String>()
        try {
            val cm = getSystemService(ConnectivityManager::class.java)
            for (n in cm.allNetworks) {
                val caps = cm.getNetworkCapabilities(n) ?: continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
                if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
                val lp = cm.getLinkProperties(n) ?: continue
                for (a in lp.dnsServers) {
                    val h = a.hostAddress ?: continue
                    if (!h.contains(':') && !out.contains(h)) out.add(h)
                }
            }
        } catch (e: Exception) {
        }
        for (f in FALLBACK) if (!out.contains(f)) out.add(f)
        dnsList = out
        dnsStamp = System.currentTimeMillis()
    }

    private fun servers(): List<String> {
        if (System.currentTimeMillis() - dnsStamp > 10_000) refreshDns()
        return dnsList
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
        refreshDns()
        val b = Builder()
            .setSession("AdBlocker")
            .setMtu(1500)
            .addAddress(VPN_ADDR, 32)
            .addDnsServer(VPN_DNS)
            .addRoute(VPN_DNS, 32)
        val prefs = getSharedPreferences("ab", MODE_PRIVATE)
        for (pkg in prefs.getStringSet("bypass", emptySet()) ?: emptySet()) {
            try { b.addDisallowedApplication(pkg) } catch (e: Exception) {}
        }
        tun = try { b.establish() } catch (e: Exception) { null }
        if (tun == null) {
            stopSelf()
            return
        }
        running = true
        // the block list loads in the background: DNS works at once, blocking starts when it is ready
        Thread { Filter.ensureLoaded(this) }.start()
        thread = Thread { loop() }.also { it.start() }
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
        val tunFd = fd.fileDescriptor
        val input = FileInputStream(tunFd)
        val output = FileOutputStream(tunFd)
        val buf = ByteArray(32767)
        val pfd = StructPollfd()
        pfd.fd = tunFd
        pfd.events = OsConstants.POLLIN.toShort()
        val arr = arrayOf(pfd)
        while (running && tun != null) {
            try {
                // wait for a packet (1 s at most, so "running" is checked): no busy loop, no stuck thread
                pfd.revents = 0
                if (Os.poll(arr, 1000) <= 0) continue
                val n = input.read(buf)
                if (n > 0) handle(buf.copyOf(n), output)
            } catch (e: Exception) {
                if (!running || tun == null) break
                try { Thread.sleep(100) } catch (x: InterruptedException) { break }
            }
        }
    }

    private fun handle(p: ByteArray, out: FileOutputStream) {
        if (p.size < 28) return
        if ((p[0].toInt() shr 4) != 4) return
        val ihl = (p[0].toInt() and 0x0F) * 4
        val proto = p[9].toInt() and 0xff
        if (proto == 6) {
            // nothing listens on TCP here (DNS-over-TLS probe of Android "Private DNS"): refuse at once so it falls back fast
            tcpReset(p, ihl, out)
            return
        }
        if (proto != 17) return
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
                var resp: ByteArray? = null
                var idx = 0
                for (up in servers()) {
                    try {
                        val s = DatagramSocket()
                        try {
                            protect(s)
                            s.soTimeout = if (idx == 0) 2500 else 2000
                            s.send(DatagramPacket(dns, dns.size, InetAddress.getByName(up), 53))
                            val rb = ByteArray(4096)
                            val rp = DatagramPacket(rb, rb.size)
                            s.receive(rp)
                            // answer must belong to this query
                            if (rp.length >= 12 && rb[0] == dns[0] && rb[1] == dns[1]) resp = rb.copyOf(rp.length)
                        } finally {
                            s.close()
                        }
                    } catch (e: Exception) {
                    }
                    idx++
                    if (resp != null) break
                }
                val r = resp ?: dns.copyOfRange(0, qEnd).also {
                    // nobody answered: tell the app now (SERVFAIL) instead of leaving it waiting
                    it[2] = 0x81.toByte(); it[3] = 0x82.toByte()
                    it[6] = 0; it[7] = 0; it[8] = 0; it[9] = 0; it[10] = 0; it[11] = 0
                }
                try { synchronized(out) { out.write(wrap(p, ihl, r)) } } catch (e: Exception) {}
            }
        }
    }

    private fun checksum(b: ByteArray, off: Int, len: Int, init: Int = 0): Int {
        var sum = init
        var i = off
        while (i + 1 < off + len) {
            sum += ((b[i].toInt() and 0xff) shl 8) or (b[i + 1].toInt() and 0xff)
            i += 2
        }
        if (len % 2 == 1) sum += (b[off + len - 1].toInt() and 0xff) shl 8
        while (sum shr 16 != 0) sum = (sum and 0xffff) + (sum shr 16)
        return sum.inv() and 0xffff
    }

    private fun u32(b: ByteArray, o: Int): Long =
        ((b[o].toLong() and 0xff) shl 24) or ((b[o + 1].toLong() and 0xff) shl 16) or
            ((b[o + 2].toLong() and 0xff) shl 8) or (b[o + 3].toLong() and 0xff)

    private fun put32(b: ByteArray, o: Int, v: Long) {
        b[o] = (v shr 24).toByte(); b[o + 1] = (v shr 16).toByte()
        b[o + 2] = (v shr 8).toByte(); b[o + 3] = v.toByte()
    }

    /** Answers a TCP packet with RST so the sender gives up immediately. */
    private fun tcpReset(p: ByteArray, ihl: Int, out: FileOutputStream) {
        if (p.size < ihl + 20) return
        val flags = p[ihl + 13].toInt() and 0xff
        if (flags and 0x04 != 0) return                       // already a RST
        val dataOff = ((p[ihl + 12].toInt() and 0xf0) shr 4) * 4
        val payload = (p.size - ihl - dataOff).coerceAtLeast(0)
        val r = ByteArray(40)
        r[0] = 0x45; r[3] = 40; r[8] = 64; r[9] = 6
        System.arraycopy(p, 16, r, 12, 4)
        System.arraycopy(p, 12, r, 16, 4)
        val ic = checksum(r, 0, 20)
        r[10] = (ic shr 8).toByte(); r[11] = ic.toByte()
        r[20] = p[ihl + 2]; r[21] = p[ihl + 3]
        r[22] = p[ihl]; r[23] = p[ihl + 1]
        if (flags and 0x10 != 0) {
            put32(r, 24, u32(p, ihl + 8))                     // seq = their ack
            r[33] = 0x04                                      // RST
        } else {
            val syn = if (flags and 0x03 != 0) 1 else 0
            put32(r, 28, (u32(p, ihl + 4) + payload + syn) and 0xffffffffL)
            r[33] = 0x14                                      // RST + ACK
        }
        r[32] = 0x50
        // TCP checksum with pseudo header
        var pseudo = 0
        for (k in 12 until 20 step 2) pseudo += ((r[k].toInt() and 0xff) shl 8) or (r[k + 1].toInt() and 0xff)
        pseudo += 6 + 20
        val tc = checksum(r, 20, 20, pseudo)
        r[36] = (tc shr 8).toByte(); r[37] = tc.toByte()
        try { synchronized(out) { out.write(r) } } catch (e: Exception) {}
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
