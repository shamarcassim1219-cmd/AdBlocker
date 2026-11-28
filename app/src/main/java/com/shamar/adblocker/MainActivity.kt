package com.shamar.adblocker

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.VpnService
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
    private lateinit var listInfo: TextView
    private lateinit var barRed: View
    private lateinit var barGreen: View
    private lateinit var list: ListView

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

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun shape(color: Int, radius: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(radius).toFloat()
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
        c.background = shape(CARD, 18)
        c.setPadding(dp(18), dp(16), dp(18), dp(16))
        return c
    }

    private fun pill(text: String, color: Int, onClick: () -> Unit): TextView {
        val t = label(text, 14f, WHITE, true)
        t.gravity = Gravity.CENTER
        t.background = shape(color, 12)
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
        Stats.init(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(BG)

        val frame = FrameLayout(this)
        root.addView(frame, lp(0, MATCH, 0, 1f))
        pages = listOf(buildHome(), buildLog(), buildSettings())
        for (p in pages) frame.addView(p, FrameLayout.LayoutParams(MATCH, MATCH))

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.setBackgroundColor(CARD)
        val names = listOf("මුල් පිටුව", "ක්‍රියාකාරකම්", "සැකසුම්")
        for (i in names.indices) {
            val t = label(names[i], 13f, MUTED, true)
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(14), 0, dp(14))
            t.setOnClickListener { showPage(i) }
            navItems.add(t)
            nav.addView(t, lp(0, 0, WRAP, 1f))
        }
        root.addView(nav, lp(0, MATCH, WRAP))

        setContentView(root)
        showPage(0)

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 2)
        }
        Thread { Filter.ensureLoaded(this) }.start()
        val last = prefs().getLong("updated", 0L)
        if (System.currentTimeMillis() - last > 3 * 24 * 3600 * 1000L) updateLists()
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
        Stats.save(this)
    }

    private fun showPage(n: Int) {
        page = n
        for (i in pages.indices) pages[i].visibility = if (i == n) View.VISIBLE else View.GONE
        for (i in navItems.indices) navItems[i].setTextColor(if (i == n) GREEN else MUTED)
        seenVersion = -1
    }

    // ---------- pages ----------
    private fun buildHome(): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.addView(label("AdBlocker", 28f, TXT, true))
        c.addView(label("ඔබේ ෆෝන් එකේ ඇඩ් නවත්වන්න", 14f, MUTED), lp(2))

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
        s.addView(label("බ්ලොක් කළ ඉල්ලීම්", 13f, MUTED))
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
        row.addView(miniStat("අවසර ලත්", allowedNum), lp(0, 0, WRAP, 1f))
        row.addView(miniStat("මුළු ඉල්ලීම්", totalNum), lp(0, 0, WRAP, 1f))
        row.addView(miniStat("බ්ලොක් අනුපාතය", pctNum), lp(0, 0, WRAP, 1f))
        s.addView(row, lp(16))
        c.addView(s, lp(24))

        val l = card()
        l.addView(label("ඇඩ් ලැයිස්තුව", 16f, TXT, true))
        listInfo = label("", 13f, MUTED)
        l.addView(listInfo, lp(6))
        l.addView(pill("දැන් යාවත්කාලීන කරන්න", SLATE) { updateLists() }, lp(12))
        c.addView(l, lp(12))

        val tip = card()
        tip.addView(label("ඇඩ් එකක් තවමත් පෙනෙනවාද?", 15f, TXT, true))
        tip.addView(
            label(
                "ක්‍රියාකාරකම් පිටුවට ගොස් ඒ ඩොමේන් එක තට්ටු කරන්න. එය අවසර දුන්නේ ඇයි කියා පෙන්වයි. අවශ්‍ය නම් එතැනින්ම බ්ලොක් කළ හැක.",
                13f, MUTED
            ), lp(6)
        )
        c.addView(tip, lp(12))
        return scrollPage(c)
    }

    private fun buildLog(): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(16), dp(20), dp(16), 0)
        c.addView(label("ක්‍රියාකාරකම්", 24f, TXT, true))
        c.addView(label("ඩොමේන් එකක් තට්ටු කර හේතුව බලන්න", 13f, MUTED), lp(2))

        val chips = LinearLayout(this)
        chips.orientation = LinearLayout.HORIZONTAL
        val names = listOf("සියල්ල", "බ්ලොක් වූ", "අවසර ලත්")
        for (i in names.indices) {
            val t = label(names[i], 13f, TXT, true)
            t.gravity = Gravity.CENTER
            t.setPadding(dp(14), dp(8), dp(14), dp(8))
            t.setOnClickListener {
                filter = i
                styleChips()
                reloadLog()
            }
            chipViews.add(t)
            val p = LinearLayout.LayoutParams(WRAP, WRAP)
            p.rightMargin = dp(8)
            chips.addView(t, p)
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

        val empty = label("තවම ක්‍රියාකාරකම් නැත.\nආරක්ෂාව ක්‍රියාත්මක කර වෙබ් අඩවියක් බලන්න.", 14f, MUTED)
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
        c.addView(label("සැකසුම්", 24f, TXT, true))
        c.addView(
            domainCard("අවසර ලැයිස්තුව", "මෙම ඩොමේන් කිසිදා බ්ලොක් නොකරයි (උප ඩොමේන් ද)", "white"),
            lp(16)
        )
        c.addView(
            domainCard("මගේ බ්ලොක් ලැයිස්තුව", "මෙම ඩොමේන් සැමවිටම බ්ලොක් කරයි", "custom"),
            lp(12)
        )

        val g = card()
        g.addView(label("ආරම්භය හා ඇප්", 16f, TXT, true))
        val sw = Switch(this)
        sw.text = "ෆෝන් එක ඔන් වන විට ආරම්භ කරන්න"
        sw.setTextColor(TXT)
        sw.isChecked = prefs().getBoolean("boot", false)
        sw.setOnCheckedChangeListener { _, ch -> prefs().edit().putBoolean("boot", ch).apply() }
        g.addView(sw, lp(12))
        g.addView(pill("ෆිල්ටර් නොකළ යුතු ඇප් තෝරන්න", SLATE) { pickApps() }, lp(12))
        g.addView(pill("සංඛ්‍යා නැවත සකසන්න", SLATE) { confirmReset() }, lp(8))
        c.addView(g, lp(12))

        val tip = card()
        tip.addView(label("ඇඩ් බ්ලොක් නොවෙනවා නම්", 16f, TXT, true))
        tip.addView(
            label(
                "1. Settings → Private DNS → Off (හෝ Automatic) කරන්න.\n" +
                    "2. Chrome → Settings → Privacy → Secure DNS → Off කරන්න.\n" +
                    "3. YouTube, Facebook වැනි ඇඩ්ස් ඒවායේම ඩොමේන් එකෙන් එන නිසා මේ ක්‍රමයෙන් නවත්වන්න බැහැ.",
                13f, MUTED
            ), lp(8)
        )
        c.addView(tip, lp(12))
        return scrollPage(c)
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
        val add = pill("එක් කරන්න", GREEN_DARK) {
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
            holder.addView(label("(හිස්)", 13f, MUTED))
            return
        }
        for (d in s.sorted()) {
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.addView(label(d, 14f, TXT), LinearLayout.LayoutParams(0, WRAP, 1f))
            val x = label("ඉවත් කරන්න", 12f, RED, true)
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

        val badge = label(if (e.blocked) "බ්ලොක්" else "අවසර", 11f, WHITE, true)
        badge.background = shape(if (e.blocked) RED else GREEN_DARK, 8)
        badge.setPadding(dp(8), dp(4), dp(8), dp(4))
        r.addView(badge)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        val name = if (e.count > 1) e.domain + "  ×" + e.count else e.domain
        col.addView(label(name, 14f, TXT, true))
        col.addView(label(e.reason, 12f, MUTED), lp(2))
        val cp = LinearLayout.LayoutParams(0, WRAP, 1f)
        cp.leftMargin = dp(12)
        cp.rightMargin = dp(8)
        r.addView(col, cp)

        r.addView(label(fmt.format(Date(e.time)), 11f, MUTED))
        return r
    }

    private fun showEntry(e: LogEntry) {
        val sb = StringBuilder()
        sb.append(if (e.blocked) "තත්ත්වය: බ්ලොක් කළා\n" else "තත්ත්වය: අවසර දුන්නා\n")
        sb.append("හේතුව: ").append(e.reason).append("\n")
        if (e.rule.isNotEmpty()) sb.append("ගැලපුණු රීතිය: ").append(e.rule).append("\n")
        sb.append("\n")
        when (e.reason) {
            Reason.NONE -> sb.append(
                "මෙම ඩොමේන් එක කිසිම ඇඩ් ලැයිස්තුවක නොමැති නිසා සාමාන්‍ය අඩවියක් ලෙස සලකා අවසර දුන්නා. මෙය ඇඩ් එකක් නම් 'බ්ලොක් කරන්න' ඔබන්න."
            )
            Reason.WHITE -> sb.append("ඔබම අවසර දුන් ඩොමේන් එකක් නිසා බ්ලොක් නොකළා.")
            Reason.CUSTOM -> sb.append("ඔබම බ්ලොක් ලැයිස්තුවට දැමූ ඩොමේන් එකක්.")
            Reason.DOH -> sb.append("බ්‍රවුසරය ඇඩ් බ්ලොක් මග හැර යාම වැළැක්වීමට මෙම DNS සේවාව නවත්වා ඇත.")
            else -> sb.append("මෙය ඇඩ්/ට්‍රැකර් ලැයිස්තුවක ඇත. නිවැරදි අඩවියක් කැඩෙනවා නම් 'අවසර දෙන්න' ඔබන්න.")
        }
        val b = AlertDialog.Builder(this)
            .setTitle(e.domain)
            .setMessage(sb.toString())
            .setNegativeButton("වසන්න", null)
        if (e.blocked) {
            if (e.reason == Reason.CUSTOM) {
                b.setPositiveButton("ලැයිස්තුවෙන් ඉවත් කරන්න") { _, _ ->
                    modify("custom", e.rule, false)
                    toast("සුරැකිණි")
                }
            } else {
                b.setPositiveButton("අවසර දෙන්න") { _, _ ->
                    modify("white", e.domain, true)
                    toast("සුරැකිණි")
                }
            }
        } else {
            if (e.reason == Reason.WHITE) {
                b.setPositiveButton("අවසරය ඉවත් කරන්න") { _, _ ->
                    modify("white", e.rule, false)
                    toast("සුරැකිණි")
                }
            } else {
                b.setPositiveButton("බ්ලොක් කරන්න") { _, _ ->
                    modify("custom", e.domain, true)
                    toast("සුරැකිණි")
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
        toast("ඇඩ් ලැයිස්තු යාවත්කාලීන වෙමින්...")
        Thread {
            val n = Filter.update(this)
            updating = false
            runOnUiThread {
                toast(if (n > 0) "යාවත්කාලීන විය: ඩොමේන් $n" else "යාවත්කාලීන කළ නොහැකි විය (අන්තර්ජාලය පරීක්ෂා කරන්න)")
            }
        }.start()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setMessage("සංඛ්‍යා සහ ක්‍රියාකාරකම් ඉතිහාසය මකන්නද?")
            .setPositiveButton("ඔව්") { _, _ -> Stats.reset(this) }
            .setNegativeButton("එපා", null)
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
            .setTitle("ෆිල්ටර් නොකරන ඇප් (ඇඩ් බ්ලොක් නොවේ)")
            .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                if (isChecked) cur.add(apps[which].first) else cur.remove(apps[which].first)
            }
            .setPositiveButton("සුරකින්න") { _, _ ->
                prefs().edit().putStringSet("bypass", cur).apply()
                toast("ආරක්ෂාව OFF කර නැවත ON කරන්න")
            }
            .setNegativeButton("අවලංගු", null)
            .show()
    }

    private fun setWeight(v: View, w: Float) {
        val p = v.layoutParams as LinearLayout.LayoutParams
        if (p.weight != w) {
            p.weight = w
            v.layoutParams = p
        }
    }

    private fun refresh() {
        val on = AdVpnService.running
        power.on = on
        status.text = if (on) "ආරක්ෂාව ක්‍රියාත්මකයි" else "ආරක්ෂාව නවතා ඇත"
        status.setTextColor(if (on) GREEN else MUTED)
        hint.text = if (on) "බොත්තම ඔබා නවත්වන්න" else "බොත්තම ඔබා ක්‍රියාත්මක කරන්න"

        val b = Stats.blocked.get()
        val t = Stats.total.get()
        val a = Math.max(0, t - b)
        bigNum.text = "$b"
        allowedNum.text = "$a"
        totalNum.text = "$t"
        pctNum.text = (if (t == 0) 0 else b * 100 / t).toString() + "%"
        setWeight(barRed, b.toFloat())
        setWeight(barGreen, a.toFloat())

        val up = prefs().getLong("updated", 0L)
        val upText = if (up == 0L) "තවම නැත (ඇතුළත ලැයිස්තුව පමණි)"
        else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(up))
        listInfo.text = "ඩොමේන් ${Filter.count} ක් බ්ලොක් ලැයිස්තුවේ ඇත\nයාවත්කාලීන කළේ: $upText"

        if (page == 1 && Stats.version.get() != seenVersion) {
            seenVersion = Stats.version.get()
            reloadLog()
        }
    }
}
