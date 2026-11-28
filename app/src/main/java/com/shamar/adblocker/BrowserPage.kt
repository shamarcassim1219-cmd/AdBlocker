package com.shamar.adblocker

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger

/**
 * A small browser with ad blocking built in:
 *  - network level: ad hosts / ad URL patterns are answered with an empty "200 OK" stub
 *    (so anti-adblock scripts that probe ad URLs see them as loaded)
 *  - page level: adshield.js hides banner containers, fakes ad-block detectors and removes walls
 */
@SuppressLint("SetJavaScriptEnabled")
class BrowserPage(private val ctx: Context) : LinearLayout(ctx) {

    private val BG = 0xFF0B1220.toInt()
    private val CARD = 0xFF131C2E.toInt()
    private val TXT = 0xFFE5E7EB.toInt()
    private val MUTED = 0xFF94A3B8.toInt()
    private val SLATE = 0xFF334155.toInt()

    private val web = WebView(ctx)
    private val urlBox = EditText(ctx)
    private val info = TextView(ctx)
    private val pageBlocked = AtomicInteger(0)
    private val ui = Handler(Looper.getMainLooper())
    private var started = false

    private val prefs: SharedPreferences
        get() = ctx.getSharedPreferences("ab", Context.MODE_PRIVATE)

    private val shield: String by lazy {
        try {
            ctx.assets.open("adshield.js").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            ""
        }
    }

    private val gif: ByteArray by lazy {
        Base64.decode("R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7", Base64.DEFAULT)
    }

    private val infoRun = Runnable { updateInfo() }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun box(color: Int, radius: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(radius).toFloat()
        return g
    }

    private fun btn(text: String, onClick: () -> Unit): TextView {
        val t = TextView(ctx)
        t.text = text
        t.textSize = 18f
        t.setTextColor(TXT)
        t.gravity = Gravity.CENTER
        t.background = box(SLATE, 10)
        t.setPadding(dp(12), dp(8), dp(12), dp(8))
        t.setOnClickListener { onClick() }
        return t
    }

    init {
        orientation = VERTICAL
        setBackgroundColor(BG)

        val bar = LinearLayout(ctx)
        bar.orientation = HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(8), dp(10), dp(8), dp(8))

        val gap = { LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).also { it.leftMargin = dp(6) } }
        bar.addView(btn("←") { if (web.canGoBack()) web.goBack() })
        urlBox.hint = I18n.t("br_hint")
        urlBox.setHintTextColor(MUTED)
        urlBox.setTextColor(TXT)
        urlBox.textSize = 14f
        urlBox.setSingleLine()
        urlBox.background = box(CARD, 10)
        urlBox.setPadding(dp(12), dp(10), dp(12), dp(10))
        urlBox.imeOptions = EditorInfo.IME_ACTION_GO
        urlBox.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                go(urlBox.text.toString())
                true
            } else false
        }
        val up = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        up.leftMargin = dp(6)
        bar.addView(urlBox, up)
        bar.addView(btn("→") { go(urlBox.text.toString()) }, gap())
        bar.addView(btn("⟳") { web.reload() }, gap())
        addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setupWebView()
        addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        info.textSize = 12f
        info.setTextColor(MUTED)
        info.setPadding(dp(14), dp(6), dp(14), dp(6))
        info.setBackgroundColor(CARD)
        addView(info, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        updateInfo()
    }

    private fun flag(key: String): Boolean = prefs.getBoolean(key, true)

    private fun setupWebView() {
        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.setSupportMultipleWindows(false)
        s.javaScriptCanOpenWindowsAutomatically = false
        s.allowFileAccess = false
        s.allowContentAccess = false
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)

        web.setBackgroundColor(0xFFFFFFFF.toInt())
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                return intercept(request)
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val sc = request.url.scheme ?: return true
                // intent://, market://, custom app schemes etc. are never followed
                if (sc != "http" && sc != "https") return true
                if (flag("br_popup")) {
                    val host = request.url.host?.lowercase() ?: ""
                    Filter.ensureLoaded(ctx)
                    val e = Filter.decide(ctx, host)
                    if (e.blocked) {
                        countBlocked(e)
                        return true
                    }
                }
                return false
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                pageBlocked.set(0)
                updateInfo()
                if (url != null && !urlBox.hasFocus()) urlBox.setText(url)
                inject()
            }

            override fun onPageFinished(view: WebView, url: String?) {
                inject()
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                // the document may be replaced after onPageStarted, so inject again while it loads
                if (newProgress in 5..95) inject()
            }
        }
    }

    private fun inject() {
        if (shield.isEmpty()) return
        val cfg = "window.__abCfg={cosmetic:${flag("br_cosmetic")},anti:${flag("br_anti")}," +
            "popups:${flag("br_popup")},strong:${Filter.level(ctx) == Filter.LEVEL_STRONG}};"
        web.evaluateJavascript(cfg + shield, null)
    }

    private fun intercept(r: WebResourceRequest): WebResourceResponse? {
        val u = r.url ?: return null
        val sc = u.scheme ?: return null
        if (sc != "http" && sc != "https") return null
        if (r.isForMainFrame) return null
        val host = u.host?.lowercase() ?: return null
        Filter.ensureLoaded(ctx)
        val e = Filter.decide(ctx, host, u.toString())
        Stats.total.incrementAndGet()
        if (!e.blocked) {
            val accept = r.requestHeaders?.get("Accept") ?: ""
            if (prefs.getBoolean("br_saver", false) && isHeavy(u, accept)) return stub(u, accept)
            return null
        }
        Stats.blocked.incrementAndGet()
        Stats.add(e)
        pageBlocked.incrementAndGet()
        ui.removeCallbacks(infoRun)
        ui.postDelayed(infoRun, 300)
        return stub(u, r.requestHeaders?.get("Accept") ?: "")
    }

    // Images, video, audio and web fonts: the big data eaters on mobile
    private fun isHeavy(u: Uri, accept: String): Boolean {
        val a = accept.lowercase()
        if (a.contains("text/html")) return false // pages and iframes advertise image types too
        if (a.startsWith("image/") || a.contains("image/webp") || a.contains("image/apng") ||
            a.contains("image/*") || a.startsWith("video/") || a.startsWith("audio/")) return true
        val p = (u.path ?: "").lowercase()
        val exts = listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".mp4", ".webm", ".m3u8", ".mp3",
            ".woff", ".woff2", ".ttf", ".otf")
        return exts.any { p.endsWith(it) }
    }

    private fun countBlocked(e: LogEntry) {
        Stats.total.incrementAndGet()
        Stats.blocked.incrementAndGet()
        Stats.add(e)
        pageBlocked.incrementAndGet()
        ui.post(infoRun)
    }

    /** A harmless "200 OK" so that scripts probing ad URLs do not conclude that an ad blocker exists. */
    private fun stub(u: Uri, accept: String): WebResourceResponse {
        val p = (u.path ?: "").lowercase()
        val h = HashMap<String, String>()
        h["Access-Control-Allow-Origin"] = "*"
        h["Cache-Control"] = "no-store"
        return when {
            p.endsWith(".js") || p.endsWith(".mjs") ->
                WebResourceResponse("application/javascript", "UTF-8", 200, "OK", h, ByteArrayInputStream("//".toByteArray()))
            p.endsWith(".css") ->
                WebResourceResponse("text/css", "UTF-8", 200, "OK", h, ByteArrayInputStream(ByteArray(0)))
            p.endsWith(".gif") || p.endsWith(".png") || p.endsWith(".jpg") || p.endsWith(".jpeg") ||
                p.endsWith(".webp") || accept.contains("image/") ->
                WebResourceResponse("image/gif", null, 200, "OK", h, ByteArrayInputStream(gif))
            accept.contains("text/html") ->
                WebResourceResponse("text/html", "UTF-8", 200, "OK", h, ByteArrayInputStream(ByteArray(0)))
            else ->
                WebResourceResponse("text/plain", "UTF-8", 200, "OK", h, ByteArrayInputStream(ByteArray(0)))
        }
    }

    private fun updateInfo() {
        info.text = I18n.t("br_blocked_page").replace("{n}", pageBlocked.get().toString())
    }

    private fun go(raw: String) {
        val s = raw.trim()
        if (s.isEmpty()) return
        val u = if (s.startsWith("http://") || s.startsWith("https://")) s
        else if (!s.contains(' ') && s.contains('.')) "https://$s"
        else "https://duckduckgo.com/?q=" + Uri.encode(s)
        web.loadUrl(u)
        urlBox.clearFocus()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(urlBox.windowToken, 0)
    }

    // ---- called by MainActivity ----
    fun ensureStarted() {
        if (started) return
        started = true
        go("https://duckduckgo.com/")
    }

    fun goBackIfPossible(): Boolean {
        if (web.canGoBack()) {
            web.goBack()
            return true
        }
        return false
    }

    fun pause() = web.onPause()
    fun resume() = web.onResume()

    fun destroyBrowser() {
        ui.removeCallbacksAndMessages(null)
        try {
            removeView(web)
            web.destroy()
        } catch (e: Exception) {
        }
    }
}
