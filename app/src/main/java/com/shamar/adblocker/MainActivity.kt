package com.shamar.adblocker

import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val BG = 0xFF0B1220.toInt()
    private val CARD = 0xFF131C2E.toInt()
    private val FIELD = 0xFF0B1220.toInt()
    private val GREEN = 0xFF22C55E.toInt()
    private val GREEN_DARK = 0xFF15803D.toInt()
    private val RED = 0xFFEF4444.toInt()
    private val SLATE = 0xFF334155.toInt()
    private val TXT = 0xFFE5E7EB.toInt()
    private val MUTED = 0xFF94A3B8.toInt()
    private val WHITE = 0xFFFFFFFF.toInt()
    private val GLASS_BLOB_1 = 0xFF22C55E.toInt()
    private val GLASS_BLOB_2 = 0xFF6366F1.toInt()
    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private val handler = Handler(Looper.getMainLooper())
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val renderers = ArrayList<() -> Unit>()
    private val navItems = ArrayList<TextView>()
    private val chipViews = ArrayList<TextView>()
    private lateinit var pages: List<View>

    private lateinit var power: PowerButton
    private lateinit var status: TextView
    private lateinit var hint: TextView
    private lateinit var bigNum: TextView
    private lateinit var allowedNum: TextView
    private lateinit var totalNum: TextView
    private lateinit var pctNum: TextView
    private lateinit var savedNum: TextView
    private lateinit var listInfo: TextView
    private lateinit var barRed: View
    private lateinit var barGreen: View
    private lateinit var list: ListView
    private lateinit var browser: BrowserPage

    private var page = 0
    private var filter = 0
    private var seenVersion = -1
    private var shown: List<LogEntry> = emptyList()
    @Volatile private var updating = false

    private val adapter = object : BaseAdapter() {
        override fun getCount(): Int = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View =
            rowView(shown[position])
    }

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000)
        }
    }

    // ---------- helpers ----------
    private fun prefs() = getSharedPreferences("ab", MODE_PRIVATE)

    private fun t(key: String): String = I18n.t(key)

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun shape(color: Int, radius: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(radius).toFloat()
        return g
    }

    /** Frosted-glass surface: translucent fill + soft light border, used for cards/pills. */
    private fun glass(radius: Int, tint: Int = WHITE, fillAlpha: Int = 0x24, strokeAlpha: Int = 0x40): GradientDrawable {
        val g = GradientDrawable()
        g.setColor((tint and 0x00FFFFFF) or (fillAlpha shl 24))
        g.cornerRadius = dp(radius).toFloat()
        g.setStroke(dp(1), (0xFFFFFF and 0x00FFFFFF) or (strokeAlpha shl 24))
        return g
    }

    /** A soft radial glow used behind content to give the frosted background depth. */
    private fun blob(color: Int): GradientDrawable {
        val g = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf((color and 0x00FFFFFF) or (0x55 shl 24), (color and 0x00FFFFFF) or 0x00000000)
        )
        g.gradientType = GradientDrawable.RADIAL_GRADIENT
        g.gradientRadius = dp(220).toFloat()
        g.shape = GradientDrawable.OVAL
        return g
    }

    private fun label(s: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        return t
    }

    private fun lp(top: Int = 0, w: Int = MATCH, h: Int = WRAP, weight: Float = 0f): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(w, h, weight)
        p.topMargin = dp(top)
        return p
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = glass(20)
        c.setPadding(dp(18), dp(16), dp(18), dp(16))
        return c
    }

    private fun pill(text: String, color: Int, onClick: () -> Unit): TextView {
        val t = label(text, 14f, WHITE, true)
        t.gravity = Gravity.CENTER
        t.background = glass(16, color, fillAlpha = 0x55, strokeAlpha = 0x70)
        t.setPadding(dp(16), dp(12), dp(16), dp(12))
        t.setOnClickListener { onClick() }
        return t
    }

    private fun scrollPage(content: LinearLayout): ScrollView {
        val s = ScrollView(this)
        content.setPadding(dp(16), dp(20), dp(16), dp(24))
        s.addView(content, ViewGroup.LayoutParams(MATCH, WRAP))
        return s
    }

    private fun miniStat(caption: String, value: TextView): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.addView(label(caption, 12f, MUTED))
        c.addView(value, lp(2))
        return c
    }

    // ---------- lifecycle ----------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        I18n.load(this)
        Stats.init(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFF0B1220.toInt(), 0xFF151033.toInt(), 0xFF0B1220.toInt())
        )

        val frame = FrameLayout(this)
        root.addView(frame, lp(0, MATCH, 0, 1f))

        // decorative glow blobs behind the pages, for a frosted-glass look
        val blobTop = View(this)
        blobTop.background = blob(GLASS_BLOB_1)
        frame.addView(blobTop, FrameLayout.LayoutParams(dp(300), dp(300)).also {
            it.topMargin = dp(-80); it.marginStart = dp(-60)
        })
        val blobBottom = View(this)
        blobBottom.background = blob(GLASS_BLOB_2)
        frame.addView(blobBottom, FrameLayout.LayoutParams(dp(300), dp(300)).also {
            it.gravity = Gravity.BOTTOM or Gravity.END
            it.bottomMargin = dp(-100); it.marginEnd = dp(-80)
        })

        browser = BrowserPage(this)
        pages = listOf(buildHome(), buildLog(), browser, buildSettings())
        for (p in pages) frame.addView(p, FrameLayout.LayoutParams(MATCH, MATCH))

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.background = glass(0, fillAlpha = 0xB0, strokeAlpha = 0x30)
        val names = listOf(t("nav_home"), t("nav_activity"), t("nav_browser"), t("nav_settings"))
        for (i in names.indices) {
            val nt = label(names[i], 12f, MUTED, true)
            nt.gravity = Gravity.CENTER
            nt.setPadding(0, dp(14), 0, dp(14))
            nt.setOnClickListener { showPage(i) }
            navItems.add(nt)
            nav.addView(nt, lp(0, 0, WRAP, 1f))
        }
        root.addView(nav, lp(0, MATCH, WRAP))

        setContentView(root)
        if (!License.isLicensed(this)) {
            setContentView(buildLicenseGate())
        } else {
            showPage(0)
        }

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 2)
        }
        Thread { Filter.ensureLoaded(this) }.start()
        val last = prefs().getLong("updated", 0L)
        if (System.currentTimeMillis() - last > 3 * 24 * 3600 * 1000L) updateLists()
    }

    override fun onResume() {
        super.onResume()
        syncLockSwitch()
        browser.resume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        browser.pause()
        handler.removeCallbacks(ticker)
        Stats.save(this)
    }

    override fun onDestroy() {
        browser.destroyBrowser()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (page == 2 && browser.goBackIfPossible()) return
        super.onBackPressed()
    }

    private fun showPage(n: Int) {
        page = n
        for (i in pages.indices) pages[i].visibility = if (i == n) View.VISIBLE else View.GONE
        for (i in navItems.indices) navItems[i].setTextColor(if (i == n) GREEN else MUTED)
        seenVersion = -1
        if (n == 2) browser.ensureStarted()
    }

    // ---------- license gate ----------
    private fun buildLicenseGate(): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setBackgroundColor(BG)
        c.gravity = Gravity.CENTER

        val inner = LinearLayout(this)
        inner.orientation = LinearLayout.VERTICAL
        inner.background = glass(20)
        inner.setPadding(dp(24), dp(24), dp(24), dp(24))

        inner.addView(label("AdBlocker", 26f, TXT, true))
        inner.addView(label(t("lic_title"), 14f, MUTED), lp(6))

        val input = EditText(this)
        input.hint = t("lic_hint")
        input.setHintTextColor(MUTED)
        input.setTextColor(TXT)
        input.background = shape(FIELD, 10)
        input.setPadding(dp(14), dp(12), dp(14), dp(12))
        inner.addView(input, lp(18))

        val status = label("", 12f, RED)
        inner.addView(status, lp(8))

        val btn = pill(t("lic_activate"), GREEN_DARK) {}
        btn.gravity = Gravity.CENTER
        inner.addView(btn, lp(14))

        btn.setOnClickListener {
            val key = input.text.toString()
            if (key.isBlank()) {
                status.text = t("lic_empty")
                return@setOnClickListener
            }
            btn.isEnabled = false
            status.setTextColor(MUTED)
            status.text = t("lic_checking")
            Thread {
                val ok = License.check(this, key)
                handler.post {
                    btn.isEnabled = true
                    if (ok) {
                        recreate()
                    } else {
                        status.setTextColor(RED)
                        status.text = t("lic_invalid")
                    }
                }
            }.start()
        }

        c.addView(inner, lp(0, dp(320), WRAP).also { it.gravity = Gravity.CENTER })
        return c
    }

    // ---------- pages ----------
    private fun buildHome(): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.addView(label("AdBlocker", 28f, TXT, true))
        c.addView(label(t("home_sub"), 14f, MUTED), lp(2))

        power = PowerButton(this)
        power.setOnClickListener { onToggle() }
        val pw = LinearLayout.LayoutParams(dp(170), dp(170))
        pw.gravity = Gravity.CENTER_HORIZONTAL
        pw.topMargin = dp(28)
        c.addView(power, pw)

        status = label("", 18f, TXT, true)
        status.gravity = Gravity.CENTER
        c.addView(status, lp(16))
        hint = label("", 13f, MUTED)
        hint.gravity = Gravity.CENTER
        c.addView(hint, lp(2))

        val s = card()
        s.addView(label(t("blocked_req"), 13f, MUTED))
        bigNum = label("0", 40f, RED, true)
        s.addView(bigNum, lp(2))
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.background = shape(SLATE, 6)
        bar.clipToOutline = true
        barRed = View(this)
        barRed.setBackgroundColor(RED)
        barGreen = View(this)
        barGreen.setBackgroundColor(GREEN)
        bar.addView(barRed, LinearLayout.LayoutParams(0, dp(10), 0f))
        bar.addView(barGreen, LinearLayout.LayoutParams(0, dp(10), 0f))
        s.addView(bar, lp(12, MATCH, dp(10)))
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        allowedNum = label("0", 20f, GREEN, true)
        totalNum = label("0", 20f, TXT, true)
        pctNum = label("0%", 20f, RED, true)
        row.addView(miniStat(t("allowed"), allowedNum), lp(0, 0, WRAP, 1f))
        row.addView(miniStat(t("total_req"), totalNum), lp(0, 0, WRAP, 1f))
        row.addView(miniStat(t("block_rate"), pctNum), lp(0, 0, WRAP, 1f))
        s.addView(row, lp(16))
        s.addView(label(t("data_saved"), 13f, MUTED), lp(18))
        savedNum = label("0 KB", 22f, GREEN, true)
        s.addView(savedNum, lp(2))
        s.addView(label(t("data_saved_note"), 11f, MUTED), lp(2))
        c.addView(s, lp(24))

        val l = card()
        l.addView(label(t("ad_list"), 16f, TXT, true))
        listInfo = label("", 13f, MUTED)
        l.addView(listInfo, lp(6))
        l.addView(pill(t("update_now"), SLATE) { updateLists() }, lp(12))
        c.addView(l, lp(12))

        val tip = card()
        tip.addView(label(t("tip_title"), 15f, TXT, true))
        tip.addView(
            label(t("tip_body"), 13f, MUTED), lp(6)
        )
        c.addView(tip, lp(12))
        return scrollPage(c)
    }

    private fun buildLog(): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(16), dp(20), dp(16), 0)
        c.addView(label(t("act_title"), 24f, TXT, true))
        c.addView(label(t("act_sub"), 13f, MUTED), lp(2))

        val chips = LinearLayout(this)
        chips.orientation = LinearLayout.HORIZONTAL
        val names = listOf(t("chip_all"), t("chip_blocked"), t("chip_allowed"))
        for (i in names.indices) {
            val ct = label(names[i], 13f, TXT, true)
            ct.gravity = Gravity.CENTER
            ct.setPadding(dp(14), dp(8), dp(14), dp(8))
            ct.setOnClickListener {
                filter = i
                styleChips()
                reloadLog()
            }
            chipViews.add(ct)
            val p = LinearLayout.LayoutParams(WRAP, WRAP)
            p.rightMargin = dp(8)
            chips.addView(ct, p)
        }
        c.addView(chips, lp(12))
        styleChips()

        list = ListView(this)
        list.divider = ColorDrawable(0)
        list.dividerHeight = dp(8)
        list.clipToPadding = false
        list.setPadding(0, 0, 0, dp(16))
        list.adapter = adapter
        list.setOnItemClickListener { _, _, pos, _ -> showEntry(shown[pos]) }

        val empty = label(t("log_empty"), 14f, MUTED)
        empty.gravity = Gravity.CENTER
        val holder = FrameLayout(this)
        holder.addView(list, FrameLayout.LayoutParams(MATCH, MATCH))
        holder.addView(empty, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.CENTER))
        list.emptyView = empty
        c.addView(holder, lp(12, MATCH, 0, 1f))
        return c
    }

    private fun buildSettings(): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.addView(label(t("set_title"), 24f, TXT, true))

        // language
        val lg = card()
        lg.addView(label(t("lang_title"), 16f, TXT, true))
        lg.addView(label(t("lang_desc"), 12f, MUTED), lp(4))
        val langAdapter = object : android.widget.ArrayAdapter<String>(
            this, android.R.layout.simple_spinner_item, I18n.NAMES
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.setTextColor(TXT)
                v.textSize = 16f
                return v
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getDropDownView(position, convertView, parent) as TextView
                v.setTextColor(TXT)
                v.textSize = 16f
                v.setPadding(dp(16), dp(14), dp(16), dp(14))
                return v
            }
        }
        langAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        val langSpinner = android.widget.Spinner(this)
        langSpinner.adapter = langAdapter
        langSpinner.setSelection(I18n.lang)
        langSpinner.background = shape(SLATE, 12)
        langSpinner.setPopupBackgroundDrawable(shape(CARD, 12))
        langSpinner.setPadding(dp(8), dp(8), dp(8), dp(8))
        langSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, pos: Int, id: Long) {
                if (pos != I18n.lang) {
                    I18n.save(this@MainActivity, pos)
                    recreate()
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        lg.addView(langSpinner, lp(10))
        c.addView(lg, lp(16))

        // protection level
        val lv = card()
        lv.addView(label(t("level_title"), 16f, TXT, true))
        lv.addView(label(t("level_desc"), 12f, MUTED), lp(4))
        lv.addView(
            choiceRow(listOf(t("level_std"), t("level_strong")), Filter.level(this)) { i ->
                if (i != Filter.level(this)) {
                    prefs().edit().putInt("level", i).apply()
                    refreshChoices()
                    updateLists()
                }
            }.also { levelRow = it }, lp(10)
        )
        val doh = Switch(this)
        doh.text = t("doh_switch")
        doh.setTextColor(TXT)
        doh.isChecked = prefs().getBoolean("doh", true)
        doh.setOnCheckedChangeListener { _, ch -> prefs().edit().putBoolean("doh", ch).apply() }
        lv.addView(doh, lp(12))
        c.addView(lv, lp(12))

        // family safe mode + upstream DNS
        val ex = card()
        ex.addView(label(t("extra_title"), 16f, TXT, true))
        val fam = Switch(this)
        fam.text = t("family_switch")
        fam.setTextColor(TXT)
        fam.isChecked = prefs().getBoolean("family", true)
        fam.setOnCheckedChangeListener { _, ch ->
            prefs().edit().putBoolean("family", ch).apply()
            updateLists()
        }
        ex.addView(fam, lp(10))
        ex.addView(label(t("family_desc"), 12f, MUTED), lp(4))
        ex.addView(pill(t("clear_dns_btn"), SLATE) { openChromeDns() }, lp(10))
        ex.addView(label(t("clear_dns_desc"), 12f, MUTED), lp(4))
        ex.addView(label(t("dns_title"), 14f, TXT, true), lp(14))
        ex.addView(label(t("dns_desc"), 12f, MUTED), lp(4))
        ex.addView(
            choiceRow(listOf("Cloudflare", "Google", "Quad9", "AdGuard"), prefs().getInt("dns", 0)) { i ->
                prefs().edit().putInt("dns", i).apply()
                dnsRow?.let { styleChoice(it, i) }
            }.also { dnsRow = it }, lp(8)
        )
        c.addView(ex, lp(12))

        // data saver
        val dsv = card()
        dsv.addView(label(t("ds_title"), 16f, TXT, true))
        dsv.addView(label(t("ds_desc"), 12f, MUTED), lp(4))
        dsv.addView(prefSwitch("br_saver", t("ds_browser"), false), lp(10))
        c.addView(dsv, lp(12))

        // browser shield
        val bs = card()
        bs.addView(label(t("shield_title"), 16f, TXT, true))
        bs.addView(label(t("shield_desc"), 12f, MUTED), lp(4))
        bs.addView(prefSwitch("br_cosmetic", t("br_cosmetic")), lp(10))
        bs.addView(prefSwitch("br_anti", t("br_anti")), lp(8))
        bs.addView(prefSwitch("br_popup", t("br_popup")), lp(8))
        c.addView(bs, lp(12))

        c.addView(domainCard(t("white_title"), t("white_desc"), "white"), lp(12))
        c.addView(domainCard(t("custom_title"), t("custom_desc"), "custom"), lp(12))

        // uninstall protection (device admin)
        val lk = card()
        lk.addView(label(t("lock_title"), 16f, TXT, true))
        lockSwitch.text = t("lock_switch")
        lockSwitch.setTextColor(TXT)
        lockSwitch.setOnCheckedChangeListener(null)
        lockSwitch.isChecked = isAdminOn()
        syncLockSwitch()
        (lockSwitch.parent as? ViewGroup)?.removeView(lockSwitch)
        lk.addView(lockSwitch, lp(10))
        lk.addView(label(t("lock_desc"), 12f, MUTED), lp(4))
        (lockNote.parent as? ViewGroup)?.removeView(lockNote)
        lk.addView(lockNote, lp(8))
        syncLockSwitch()
        c.addView(lk, lp(12))

        val g = card()
        g.addView(label(t("startup_title"), 16f, TXT, true))
        val sw = Switch(this)
        sw.text = t("boot_switch")
        sw.setTextColor(TXT)
        sw.isChecked = prefs().getBoolean("boot", false)
        sw.setOnCheckedChangeListener { _, ch -> prefs().edit().putBoolean("boot", ch).apply() }
        g.addView(sw, lp(12))
        g.addView(pill(t("pick_apps_btn"), SLATE) { pickApps() }, lp(12))
        g.addView(pill(t("reset_btn"), SLATE) { confirmReset() }, lp(8))
        c.addView(g, lp(12))

        val tip = card()
        tip.addView(label(t("nw_title"), 16f, TXT, true))
        tip.addView(label(t("nw_body"), 13f, MUTED), lp(8))
        c.addView(tip, lp(12))
        return scrollPage(c)
    }

    private val lockSwitch by lazy { Switch(this) }

    private val lockNote by lazy { label(t("lock_on_note"), 12f, MUTED) }

    private fun syncLockSwitch() {
        val on = isAdminOn()
        lockSwitch.setOnCheckedChangeListener(null)
        lockSwitch.isChecked = on
        // Once protection is on, the in-app switch is greyed out and cannot be turned off here.
        lockSwitch.isEnabled = !on
        lockSwitch.alpha = if (on) 0.4f else 1f
        lockNote.visibility = if (on) View.VISIBLE else View.GONE
        lockSwitch.setOnCheckedChangeListener { _, ch ->
            if (ch && !isAdminOn()) {
                val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent())
                i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, t("lock_why"))
                startActivity(i)
            } else if (!ch && isAdminOn()) {
                (getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager)
                    .removeActiveAdmin(adminComponent())
            }
        }
    }

    /** Finds whichever app currently handles web links, regardless of which browser the phone uses. */
    private fun defaultBrowserPackage(): String? {
        return try {
            val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            val info = packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)
            info?.activityInfo?.packageName
        } catch (e: Exception) {
            null
        }
    }

    private fun openChromeDns() {
        val pkg = defaultBrowserPackage()
        if (pkg == null) {
            toast(t("clear_dns_fail"))
            return
        }
        // chrome://net-internals only exists in real Chrome, and other Chromium browsers
        // (Brave, UC, Via, etc) reject it with ERR_FAILED - so instead this opens that
        // browser's own "App info" screen, where Storage > Clear cache works the same way
        // on every browser without needing to know which one is installed.
        try {
            val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            i.data = Uri.parse("package:$pkg")
            startActivity(i)
            toast(t("clear_dns_toast"))
        } catch (e: Exception) {
            toast(t("clear_dns_fail"))
        }
    }

    private fun adminComponent() = ComponentName(this, AdminReceiver::class.java)

    private fun isAdminOn(): Boolean =
        (getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager).isAdminActive(adminComponent())

    private var levelRow: LinearLayout? = null
    private var dnsRow: LinearLayout? = null

    private fun refreshChoices() {
        val r = levelRow ?: return
        styleChoice(r, Filter.level(this))
    }

    private fun styleChoice(row: LinearLayout, selected: Int) {
        for (i in 0 until row.childCount) {
            val v = row.getChildAt(i) as TextView
            v.background = shape(if (i == selected) GREEN_DARK else SLATE, 12)
        }
    }

    private fun choiceRow(labels: List<String>, selected: Int, onPick: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        for (i in labels.indices) {
            val p = pill(labels[i], SLATE) { onPick(i) }
            val q = LinearLayout.LayoutParams(0, WRAP, 1f)
            if (i > 0) q.leftMargin = dp(8)
            row.addView(p, q)
        }
        styleChoice(row, selected)
        return row
    }

    private fun prefSwitch(key: String, text: String, def: Boolean = true): Switch {
        val sw = Switch(this)
        sw.text = text
        sw.setTextColor(TXT)
        sw.isChecked = prefs().getBoolean(key, def)
        sw.setOnCheckedChangeListener { _, ch -> prefs().edit().putBoolean(key, ch).apply() }
        return sw
    }

    private fun domainCard(title: String, desc: String, key: String): LinearLayout {
        val c = card()
        c.addView(label(title, 16f, TXT, true))
        c.addView(label(desc, 12f, MUTED), lp(4))
        val holder = LinearLayout(this)
        holder.orientation = LinearLayout.VERTICAL
        c.addView(holder, lp(8))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val input = EditText(this)
        input.hint = "example.com"
        input.setHintTextColor(MUTED)
        input.setTextColor(TXT)
        input.setSingleLine()
        input.background = shape(FIELD, 10)
        input.setPadding(dp(12), dp(10), dp(12), dp(10))
        row.addView(input, LinearLayout.LayoutParams(0, WRAP, 1f))
        val add = pill(t("add_btn"), GREEN_DARK) {
            val d = input.text.toString().trim().lowercase()
            if (d.isNotEmpty()) {
                modify(key, d, true)
                input.setText("")
            }
        }
        val ap = LinearLayout.LayoutParams(WRAP, WRAP)
        ap.leftMargin = dp(8)
        row.addView(add, ap)
        c.addView(row, lp(8))

        renderers.add { renderDomains(key, holder) }
        renderDomains(key, holder)
        return c
    }

    private fun renderDomains(key: String, holder: LinearLayout) {
        holder.removeAllViews()
        val s = prefs().getStringSet(key, emptySet()) ?: emptySet()
        if (s.isEmpty()) {
            holder.addView(label(t("empty"), 13f, MUTED))
            return
        }
        for (d in s.sorted()) {
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.addView(label(d, 14f, TXT), LinearLayout.LayoutParams(0, WRAP, 1f))
            val x = label(t("remove"), 12f, RED, true)
            x.setPadding(dp(8), dp(8), 0, dp(8))
            x.setOnClickListener { modify(key, d, false) }
            r.addView(x)
            holder.addView(r)
        }
    }

    private fun modify(key: String, d: String, add: Boolean) {
        val set = HashSet<String>(prefs().getStringSet(key, emptySet()) ?: emptySet())
        if (add) set.add(d) else set.remove(d)
        prefs().edit().putStringSet(key, set).apply()
        for (r in renderers) r()
    }

    // ---------- activity log ----------
    private fun styleChips() {
        for (i in chipViews.indices) {
            val sel = i == filter
            chipViews[i].background = shape(if (sel) GREEN_DARK else CARD, 20)
            chipViews[i].setTextColor(if (sel) WHITE else MUTED)
        }
    }

    private fun reloadLog() {
        val all = Stats.snapshot()
        shown = when (filter) {
            1 -> all.filter { it.blocked }
            2 -> all.filter { !it.blocked }
            else -> all
        }
        adapter.notifyDataSetChanged()
    }

    private fun rowView(e: LogEntry): View {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.background = shape(CARD, 14)
        r.setPadding(dp(14), dp(12), dp(14), dp(12))

        val badge = label(if (e.blocked) t("badge_block") else t("badge_allow"), 11f, WHITE, true)
        badge.background = shape(if (e.blocked) RED else GREEN_DARK, 8)
        badge.setPadding(dp(8), dp(4), dp(8), dp(4))
        r.addView(badge)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val name = if (e.count > 1) e.domain + "  ×" + e.count else e.domain
        col.addView(label(name, 14f, TXT, true))
        col.addView(label(t(e.reason), 12f, MUTED), lp(2))
        val cp = LinearLayout.LayoutParams(0, WRAP, 1f)
        cp.leftMargin = dp(12)
        cp.rightMargin = dp(8)
        r.addView(col, cp)

        r.addView(label(fmt.format(Date(e.time)), 11f, MUTED))
        return r
    }

    private fun showEntry(e: LogEntry) {
        val sb = StringBuilder()
        sb.append(t("status_label")).append(": ")
            .append(if (e.blocked) t("blocked_word") else t("allowed_word")).append("\n")
        sb.append(t("reason_label")).append(": ").append(t(e.reason)).append("\n")
        if (e.rule.isNotEmpty()) sb.append(t("rule_label")).append(": ").append(e.rule).append("\n")
        sb.append("\n")
        when (e.reason) {
            Reason.NONE -> sb.append(t("d_none"))
            Reason.WHITE -> sb.append(t("d_white"))
            Reason.CUSTOM -> sb.append(t("d_custom"))
            Reason.DOH -> sb.append(t("d_doh"))
            Reason.PATTERN -> sb.append(t("d_pattern"))
            Reason.KEYWORD -> sb.append(t("d_keyword"))
            else -> sb.append(t("d_list"))
        }
        val b = AlertDialog.Builder(this)
            .setTitle(e.domain)
            .setMessage(sb.toString())
            .setNegativeButton(t("close"), null)
        if (e.blocked) {
            if (e.reason == Reason.CUSTOM) {
                b.setPositiveButton(t("btn_unlist")) { _, _ ->
                    modify("custom", e.rule, false)
                    toast(t("saved"))
                }
            } else {
                b.setPositiveButton(t("btn_allow")) { _, _ ->
                    modify("white", e.domain, true)
                    toast(t("saved"))
                }
            }
        } else {
            if (e.reason == Reason.WHITE) {
                b.setPositiveButton(t("btn_unallow")) { _, _ ->
                    modify("white", e.rule, false)
                    toast(t("saved"))
                }
            } else {
                b.setPositiveButton(t("btn_block")) { _, _ ->
                    modify("custom", e.domain, true)
                    toast(t("saved"))
                }
            }
        }
        b.show()
    }

    // ---------- actions ----------
    private fun onToggle() {
        if (AdVpnService.running) {
            startService(Intent(this, AdVpnService::class.java).setAction("STOP"))
        } else {
            val i = VpnService.prepare(this)
            if (i != null) startActivityForResult(i, 1) else startVpn()
        }
    }

    private fun startVpn() {
        val i = Intent(this, AdVpnService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1 && resultCode == RESULT_OK) startVpn()
    }

    private fun updateLists() {
        if (updating) return
        updating = true
        toast(t("updating"))
        Thread {
            val n = Filter.update(this)
            updating = false
            runOnUiThread {
                toast(if (n > 0) t("updated").replace("{n}", n.toString()) else t("update_fail"))
            }
        }.start()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setMessage(t("reset_confirm"))
            .setPositiveButton(t("yes")) { _, _ -> Stats.reset(this) }
            .setNegativeButton(t("no"), null)
            .show()
    }

    private fun pickApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .filter { it.first != packageName }
            .sortedBy { it.second.lowercase() }
        val cur = HashSet<String>(prefs().getStringSet("bypass", emptySet()) ?: emptySet())
        val names = apps.map { it.second }.toTypedArray()
        val checked = BooleanArray(apps.size) { cur.contains(apps[it].first) }
        AlertDialog.Builder(this)
            .setTitle(t("pick_title"))
            .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                if (isChecked) cur.add(apps[which].first) else cur.remove(apps[which].first)
            }
            .setPositiveButton(t("save")) { _, _ ->
                prefs().edit().putStringSet("bypass", cur).apply()
                toast(t("restart_toast"))
            }
            .setNegativeButton(t("cancel"), null)
            .show()
    }

    private fun setWeight(v: View, w: Float) {
        val p = v.layoutParams as LinearLayout.LayoutParams
        if (p.weight != w) {
            p.weight = w
            v.layoutParams = p
        }
    }

    // Rough average size of what one blocked ad/tracker request would have downloaded.
    private val AVG_BLOCKED_BYTES = 20_000L

    private fun fmtBytes(n: Long): String = when {
        n >= 1_000_000_000L -> String.format(Locale.US, "%.2f GB", n / 1_000_000_000.0)
        n >= 1_000_000L -> String.format(Locale.US, "%.1f MB", n / 1_000_000.0)
        else -> (n / 1000).toString() + " KB"
    }

    private fun refresh() {
        val on = AdVpnService.running
        power.on = on
        status.text = if (on) t("status_on") else t("status_off")
        status.setTextColor(if (on) GREEN else MUTED)
        hint.text = if (on) t("hint_on") else t("hint_off")

        val b = Stats.blocked.get()
        val tot = Stats.total.get()
        val a = Math.max(0, tot - b)
        bigNum.text = "$b"
        allowedNum.text = "$a"
        totalNum.text = "$tot"
        pctNum.text = (if (tot == 0) 0 else b * 100 / tot).toString() + "%"
        savedNum.text = fmtBytes(b.toLong() * AVG_BLOCKED_BYTES)
        setWeight(barRed, b.toFloat())
        setWeight(barGreen, a.toFloat())

        val up = prefs().getLong("updated", 0L)
        val upText = if (up == 0L) t("list_never")
        else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(up))
        listInfo.text = t("list_info").replace("{n}", Filter.count.toString()).replace("{d}", upText)

        if (page == 1 && Stats.version.get() != seenVersion) {
            seenVersion = Stats.version.get()
            reloadLog()
        }
    }
}
