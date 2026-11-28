package com.shamar.adblocker

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class AdVpnService : VpnService() {

    companion object {
        @Volatile var running = false
        val blocked = AtomicInteger(0)
        val total = AtomicInteger(0)

        val BLOCK = hashSetOf(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "google-analytics.com", "googletagmanager.com", "googletagservices.com",
            "adservice.google.com", "pagead2.googlesyndication.com", "admob.com",
            "adsense.com", "adnxs.com", "adsrvr.org", "advertising.com", "adcolony.com",
            "applovin.com", "unity3d.com", "unityads.unity3d.com", "ironsrc.com",
            "supersonicads.com", "vungle.com", "chartboost.com", "inmobi.com",
            "mopub.com", "smaato.net", "startapp.com", "tapjoy.com", "moatads.com",
            "taboola.com", "outbrain.com", "criteo.com", "criteo.net", "pubmatic.com",
            "rubiconproject.com", "openx.net", "casalemedia.com", "amazon-adsystem.com",
            "facebook.net", "an.facebook.com", "scorecardresearch.com", "quantserve.com",
            "hotjar.com", "mixpanel.com", "flurry.com", "appsflyer.com", "adjust.com",
            "branch.io", "kochava.com", "popads.net", "propellerads.com",
            "popcash.net", "exoclick.com", "juicyads.com", "trafficjunky.net",
            "adsterra.com", "revcontent.com", "mgid.com", "zedo.com", "yieldmo.com",
            "ads.yahoo.com", "ads.twitter.com", "ads.tiktok.com", "analytics.tiktok.com"
        )
    }

    private var tun: ParcelFileDescriptor? = null
    private var thread: Thread? = null
    private val pool = Executors.newFixedThreadPool(8)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopVpn()
            return START_NOT_STICKY
        }
        startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        if (running) return
        tun = Builder()
            .setSession("AdBlocker")
            .addAddress("10.0.0.2", 32)
            .addDnsServer("10.0.0.1")
            .addRoute("10.0.0.1", 32)
            .establish() ?: return
        running = true
        thread = Thread { loop() }.also { it.start() }
    }

    private fun stopVpn() {
        running = false
        try { tun?.close() } catch (e: Exception) {}
        tun = null
        stopSelf()
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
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
        total.incrementAndGet()

        if (isBlocked(domain)) {
            blocked.incrementAndGet()
            val r = dns.copyOfRange(0, qEnd)
            r[2] = 0x81.toByte()
            r[3] = 0x83.toByte()
            r[6] = 0; r[7] = 0; r[8] = 0; r[9] = 0; r[10] = 0; r[11] = 0
            synchronized(out) { out.write(wrap(p, ihl, r)) }
        } else {
            pool.execute {
                try {
                    val s = DatagramSocket()
                    protect(s)
                    s.soTimeout = 4000
                    s.send(DatagramPacket(dns, dns.size, InetAddress.getByName("8.8.8.8"), 53))
                    val rb = ByteArray(4096)
                    val rp = DatagramPacket(rb, rb.size)
                    s.receive(rp)
                    s.close()
                    val resp = rb.copyOf(rp.length)
                    synchronized(out) { out.write(wrap(p, ihl, resp)) }
                } catch (e: Exception) {
                }
            }
        }
    }

    private fun isBlocked(domain: String): Boolean {
        val white = getSharedPreferences("ab", MODE_PRIVATE)
            .getStringSet("white", emptySet()) ?: emptySet()
        var x = domain
        while (true) {
            if (white.contains(x)) return false
            if (BLOCK.contains(x)) return true
            val i = x.indexOf('.')
            if (i < 0) return false
            x = x.substring(i + 1)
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
