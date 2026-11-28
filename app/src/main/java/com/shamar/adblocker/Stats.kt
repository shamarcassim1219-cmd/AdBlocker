package com.shamar.adblocker

import android.content.Context
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.atomic.AtomicInteger

object Reason {
    // These are I18n keys; translate with I18n.t(reason) when displaying.
    const val LIST = "r_list"
    const val CUSTOM = "r_custom"
    const val DOH = "r_doh"
    const val WHITE = "r_white"
    const val NONE = "r_none"
    const val PATTERN = "r_pattern"
    const val KEYWORD = "r_keyword"
}

class LogEntry(
    val time: Long,
    val domain: String,
    val blocked: Boolean,
    val reason: String,
    val rule: String,
    var count: Int = 1
)

object Stats {
    val blocked = AtomicInteger(0)
    val total = AtomicInteger(0)
    val version = AtomicInteger(0)
    private val log = ConcurrentLinkedDeque<LogEntry>()
    private var inited = false

    @Synchronized
    fun init(ctx: Context) {
        if (inited) return
        inited = true
        val p = ctx.getSharedPreferences("ab", Context.MODE_PRIVATE)
        blocked.set(p.getInt("st_blocked", 0))
        total.set(p.getInt("st_total", 0))
    }

    fun save(ctx: Context) {
        ctx.getSharedPreferences("ab", Context.MODE_PRIVATE).edit()
            .putInt("st_blocked", blocked.get())
            .putInt("st_total", total.get())
            .apply()
    }

    fun add(e: LogEntry) {
        val f = log.peekFirst()
        if (f != null && f.domain == e.domain && f.blocked == e.blocked) {
            f.count++
        } else {
            log.addFirst(e)
            while (log.size > 300) log.pollLast()
        }
        version.incrementAndGet()
    }

    fun snapshot(): List<LogEntry> = ArrayList(log)

    fun reset(ctx: Context) {
        blocked.set(0)
        total.set(0)
        log.clear()
        version.incrementAndGet()
        save(ctx)
    }
}
