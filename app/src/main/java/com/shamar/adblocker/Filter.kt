package com.shamar.adblocker

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Filter {
    @Volatile var domains: HashSet<String> = HashSet()
    @Volatile var count = 0

    val SOURCES = listOf(
        "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
        "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt",
        "https://adaway.org/hosts.txt",
        "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext"
    )

    // DoH providers: blocking them forces browsers to fall back to the normal (filtered) DNS
    val DOH = hashSetOf(
        "dns.google", "dns.google.com", "cloudflare-dns.com", "mozilla.cloudflare-dns.com",
        "chrome.cloudflare-dns.com", "one.one.one.one", "dns.quad9.net", "doh.opendns.com",
        "dns.nextdns.io", "doh.dns.sb"
    )

    val BUILTIN = hashSetOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "googletagservices.com", "adservice.google.com", "pagead2.googlesyndication.com",
        "admob.com", "adsense.com", "adnxs.com", "adsrvr.org", "advertising.com",
        "adcolony.com", "applovin.com", "unityads.unity3d.com", "ironsrc.com",
        "supersonicads.com", "vungle.com", "chartboost.com", "inmobi.com", "mopub.com",
        "smaato.net", "startapp.com", "tapjoy.com", "moatads.com", "taboola.com",
        "outbrain.com", "criteo.com", "criteo.net", "pubmatic.com", "rubiconproject.com",
        "openx.net", "casalemedia.com", "amazon-adsystem.com", "an.facebook.com",
        "scorecardresearch.com", "quantserve.com", "popads.net", "propellerads.com",
        "popcash.net", "exoclick.com", "juicyads.com", "trafficjunky.net", "adsterra.com",
        "revcontent.com", "mgid.com", "zedo.com", "yieldmo.com", "ads.yahoo.com",
        "ads.twitter.com", "ads.tiktok.com", "analytics.tiktok.com"
    )

    @Synchronized
    fun ensureLoaded(ctx: Context) {
        if (count == 0) load(ctx)
    }

    @Synchronized
    fun load(ctx: Context) {
        val s = HashSet<String>(250000)
        s.addAll(BUILTIN)
        val f = File(ctx.filesDir, "blocklist.txt")
        if (f.exists()) {
            try {
                f.forEachLine { if (it.isNotEmpty()) s.add(it) }
            } catch (e: Exception) {
            }
        }
        domains = s
        count = s.size
    }

    fun update(ctx: Context): Int {
        val all = HashSet<String>(250000)
        var ok = 0
        for (u in SOURCES) {
            try {
                val c = URL(u).openConnection() as HttpURLConnection
                c.connectTimeout = 15000
                c.readTimeout = 30000
                c.instanceFollowRedirects = true
                c.inputStream.bufferedReader().useLines { lines ->
                    for (line in lines) {
                        val d = parse(line)
                        if (d != null) all.add(d)
                    }
                }
                c.disconnect()
                ok++
            } catch (e: Exception) {
            }
        }
        if (ok == 0 || all.size < 1000) return 0
        val tmp = File(ctx.filesDir, "blocklist.tmp")
        tmp.bufferedWriter().use { w ->
            for (d in all) {
                w.write(d)
                w.write("\n")
            }
        }
        tmp.renameTo(File(ctx.filesDir, "blocklist.txt"))
        ctx.getSharedPreferences("ab", Context.MODE_PRIVATE).edit()
            .putLong("updated", System.currentTimeMillis()).apply()
        load(ctx)
        return count
    }

    private fun parse(raw: String): String? {
        var l = raw.trim()
        if (l.isEmpty() || l.startsWith("#") || l.startsWith("!") || l.startsWith("@@")) return null
        val h = l.indexOf('#')
        if (h > 0) l = l.substring(0, h).trim()
        if (l.startsWith("||")) {
            l = l.substring(2)
            val e = l.indexOf('^')
            if (e < 0) return null
            return valid(l.substring(0, e))
        }
        val parts = l.split("\\s+".toRegex())
        val d = if (parts.size >= 2 && (parts[0] == "0.0.0.0" || parts[0] == "127.0.0.1")) {
            parts[1]
        } else if (parts.size == 1) {
            parts[0]
        } else {
            return null
        }
        return valid(d)
    }

    private fun valid(d: String): String? {
        val x = d.lowercase()
        if (x == "localhost" || !x.contains('.')) return null
        if (x.all { it.isDigit() || it == '.' }) return null
        if (x.any { !(it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') }) return null
        return x
    }
}
