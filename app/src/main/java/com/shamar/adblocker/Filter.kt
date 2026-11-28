package com.shamar.adblocker

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Filter {
    @Volatile var domains: HashSet<String> = HashSet()
    @Volatile var count = 0

    const val LEVEL_STANDARD = 0
    const val LEVEL_STRONG = 1

    private val BASE_SOURCES = listOf(
        "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
        "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt",
        "https://adaway.org/hosts.txt",
        "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext",
        // pop-up / redirect ad networks
        "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/hosts/popupads.txt"
    )

    // Extra, larger lists used by the "Strong" level
    private val STRONG_SOURCES = listOf(
        "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/hosts/pro.txt",
        "https://raw.githubusercontent.com/AdguardTeam/FiltersRegistry/master/filters/filter_11_Mobile/filter.txt"
    )

    // Extra lists used by "Family safe mode" (adult + gambling sites)
    private val FAMILY_SOURCES = listOf(
        "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts",
        "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/hosts/nsfw.txt",
        "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/hosts/gambling.txt",
        "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/gambling/hosts"
    )

    // Family safe mode: any domain containing one of these words is blocked, so new mirror
    // domains of betting / adult sites (1xbet changes domains constantly) are caught too.
    private val FAMILY_KEYWORDS = listOf(
        "1xbet", "1xbit", "1xslot", "xbet", "22bet", "melbet", "mostbet", "linebet", "betwinner",
        "megapari", "parimatch", "bet365", "betway", "betfair", "betano", "pin-up", "casino",
        "porn", "xvideos", "xnxx", "xhamster", "redtube", "youporn", "xxx", "hentai", "brazzers",
        "sexcam", "camgirl"
    )

    // DoH providers: blocking them forces browsers to fall back to the normal (filtered) DNS.
    // use-application-dns.net is Firefox's "canary" domain: NXDOMAIN makes Firefox turn DoH off.
    val DOH = hashSetOf(
        "dns.google", "dns.google.com", "cloudflare-dns.com", "mozilla.cloudflare-dns.com",
        "chrome.cloudflare-dns.com", "one.one.one.one", "dns.quad9.net", "doh.opendns.com",
        "dns.nextdns.io", "doh.dns.sb", "use-application-dns.net"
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
        "ads.twitter.com", "ads.tiktok.com", "analytics.tiktok.com",
        // extra banner / pop / native networks
        "adform.net", "adition.com", "bidswitch.net", "contextweb.com", "lijit.com",
        "sovrn.com", "teads.tv", "sharethrough.com", "3lift.com", "triplelift.com",
        "indexww.com", "33across.com", "adroll.com", "bidtheatre.com", "smartadserver.com",
        "adtech.com", "serving-sys.com", "richaudience.com", "gumgum.com", "media.net",
        "undertone.com", "yandexadexchange.net", "mc.yandex.ru", "ad.gt", "adskeeper.com",
        "clickadu.com", "hilltopads.net", "monetag.com", "a-ads.com", "coinzillatag.com",
        "bannerflow.com", "adbutler.com", "adspyglass.com", "admixer.net", "adsco.re",
        "onclickads.net", "onclkds.com", "profitablecpmrate.com", "highperformanceformat.com"
    )

    // ---- URL patterns (used by the in-app browser) ----
    private val PATTERNS_STANDARD = listOf(
        "/pagead/", "/adserver", "/adframe", "/adsbygoogle", "/doubleclick/", "/ads/banner",
        "/banner-ads/", "/ad-banner", "/advertising/", "/adview", "prebid", "/adsense/",
        "googleads.", "/gpt.js", "/show_ads", "/adx/"
    )
    private val PATTERNS_STRONG = listOf(
        "/ads/", "/ads.", "/ad.js", "/adv/", "/banners/", "/sponsor", "/popunder",
        "/popup.js", "/interstitial", "/adtech", "/adcode", "/ad-", "/_ad_", "/advert"
    )

    fun level(ctx: Context): Int =
        ctx.getSharedPreferences("ab", Context.MODE_PRIVATE).getInt("level", LEVEL_STANDARD)

    private fun sources(ctx: Context): List<String> {
        var l = BASE_SOURCES
        if (level(ctx) == LEVEL_STRONG) l = l + STRONG_SOURCES
        if (ctx.getSharedPreferences("ab", Context.MODE_PRIVATE).getBoolean("family", true)) {
            l = l + FAMILY_SOURCES
        }
        return l
    }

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

    /**
     * Decides whether a host (and optionally a full URL) should be blocked.
     * Shared by the VPN DNS filter and the in-app browser.
     */
    fun decide(ctx: Context, domain: String, url: String? = null): LogEntry {
        val prefs = ctx.getSharedPreferences("ab", Context.MODE_PRIVATE)
        val white = prefs.getStringSet("white", emptySet()) ?: emptySet()
        val custom = prefs.getStringSet("custom", emptySet()) ?: emptySet()
        val blockDoh = prefs.getBoolean("doh", true)
        val list = domains
        val now = System.currentTimeMillis()

        var x = domain
        while (true) {
            if (white.contains(x)) return LogEntry(now, domain, false, Reason.WHITE, x)
            val i = x.indexOf('.')
            if (i < 0) break
            x = x.substring(i + 1)
        }
        x = domain
        while (true) {
            if (custom.contains(x)) return LogEntry(now, domain, true, Reason.CUSTOM, x)
            if (blockDoh && DOH.contains(x)) return LogEntry(now, domain, true, Reason.DOH, x)
            if (list.contains(x)) return LogEntry(now, domain, true, Reason.LIST, x)
            val i = x.indexOf('.')
            if (i < 0) break
            x = x.substring(i + 1)
        }
        if (prefs.getBoolean("family", true)) {
            val lower = domain.lowercase()
            for (k in FAMILY_KEYWORDS) if (lower.contains(k)) return LogEntry(now, domain, true, Reason.KEYWORD, k)
        }
        if (url != null) {
            val hit = patternHit(url, prefs.getInt("level", LEVEL_STANDARD) == LEVEL_STRONG)
            if (hit != null) return LogEntry(now, domain, true, Reason.PATTERN, hit)
        }
        return LogEntry(now, domain, false, Reason.NONE, "")
    }

    private fun patternHit(url: String, strong: Boolean): String? {
        // Look only after the scheme so "https://" never matches
        val u = url.lowercase().substringAfter("://")
        for (p in PATTERNS_STANDARD) if (u.contains(p)) return p
        if (strong) for (p in PATTERNS_STRONG) if (u.contains(p)) return p
        return null
    }

    fun update(ctx: Context): Int {
        val all = HashSet<String>(250000)
        var ok = 0
        for (u in sources(ctx)) {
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
            // Only whole-domain rules: ignore rules limited by options such as $script, $domain=...
            val rest = l.substring(e + 1)
            if (rest.isNotEmpty() && rest != "\$important" && rest != "\$third-party" && rest != "\$all") return null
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
