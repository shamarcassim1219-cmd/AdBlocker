package com.shamar.adblocker

import android.content.Context

/** Simple 3-language string table: Sinhala (0), English (1), Tamil (2). */
object I18n {
    const val SI = 0
    const val EN = 1
    const val TA = 2

    @Volatile var lang = EN

    val NAMES = listOf("සිංහල", "English", "தமிழ்")

    fun load(ctx: Context) {
        lang = ctx.getSharedPreferences("ab", Context.MODE_PRIVATE).getInt("lang", EN)
        if (lang < 0 || lang > 2) lang = EN
    }

    fun save(ctx: Context, l: Int) {
        lang = l
        ctx.getSharedPreferences("ab", Context.MODE_PRIVATE).edit().putInt("lang", l).apply()
    }

    fun t(key: String): String {
        val a = M[key] ?: return key
        return a[lang]
    }

    private val M: Map<String, Array<String>> = mapOf(
        // ---- navigation ----
        "nav_home" to arrayOf("මුල් පිටුව", "Home", "முகப்பு"),
        "nav_activity" to arrayOf("ක්‍රියාකාරකම්", "Activity", "செயல்பாடு"),
        "nav_browser" to arrayOf("බ්‍රවුසරය", "Browser", "உலாவி"),
        "nav_settings" to arrayOf("සැකසුම්", "Settings", "அமைப்புகள்"),

        // ---- home ----
        "home_sub" to arrayOf(
            "ඔබේ ෆෝන් එකේ ඇඩ් නවත්වන්න",
            "Stop ads on your phone",
            "உங்கள் தொலைபேசியில் விளம்பரங்களை நிறுத்துங்கள்"
        ),
        "status_on" to arrayOf("ආරක්ෂාව ක්‍රියාත්මකයි", "Protection is ON", "பாதுகாப்பு இயங்குகிறது"),
        "status_off" to arrayOf("ආරක්ෂාව නවතා ඇත", "Protection is OFF", "பாதுகாப்பு நிறுத்தப்பட்டுள்ளது"),
        "hint_on" to arrayOf("බොත්තම ඔබා නවත්වන්න", "Tap the button to stop", "நிறுத்த பொத்தானை அழுத்தவும்"),
        "hint_off" to arrayOf("බොත්තම ඔබා ක්‍රියාත්මක කරන්න", "Tap the button to start", "தொடங்க பொத்தானை அழுத்தவும்"),
        "blocked_req" to arrayOf("බ්ලොක් කළ ඉල්ලීම්", "Blocked requests", "தடுக்கப்பட்ட கோரிக்கைகள்"),
        "allowed" to arrayOf("අවසර ලත්", "Allowed", "அனுமதிக்கப்பட்டவை"),
        "total_req" to arrayOf("මුළු ඉල්ලීම්", "Total requests", "மொத்த கோரிக்கைகள்"),
        "block_rate" to arrayOf("බ්ලොක් අනුපාතය", "Block rate", "தடுப்பு விகிதம்"),
        "ad_list" to arrayOf("ඇඩ් ලැයිස්තුව", "Ad list", "விளம்பரப் பட்டியல்"),
        "update_now" to arrayOf("දැන් යාවත්කාලීන කරන්න", "Update now", "இப்போது புதுப்பிக்கவும்"),
        "list_info" to arrayOf(
            "ඩොමේන් {n} ක් බ්ලොක් ලැයිස්තුවේ ඇත\nයාවත්කාලීන කළේ: {d}",
            "{n} domains in the block list\nLast updated: {d}",
            "தடுப்புப் பட்டியலில் {n} டொமைன்கள் உள்ளன\nகடைசியாகப் புதுப்பித்தது: {d}"
        ),
        "list_never" to arrayOf(
            "තවම නැත (ඇතුළත ලැයිස්තුව පමණි)",
            "Never (built-in list only)",
            "இன்னும் இல்லை (உள்ளமைந்த பட்டியல் மட்டும்)"
        ),
        "tip_title" to arrayOf("ඇඩ් එකක් තවමත් පෙනෙනවාද?", "Still seeing an ad?", "இன்னும் விளம்பரம் தெரிகிறதா?"),
        "tip_body" to arrayOf(
            "ක්‍රියාකාරකම් පිටුවට ගොස් ඒ ඩොමේන් එක තට්ටු කරන්න. එය අවසර දුන්නේ ඇයි කියා පෙන්වයි. අවශ්‍ය නම් එතැනින්ම බ්ලොක් කළ හැක.\n\nවෙබ් අඩවි වල බැනර් ඇඩ් සඳහා 'බ්‍රවුසරය' පිටුව භාවිතා කරන්න.",
            "Open the Activity tab and tap that domain. It shows why it was allowed, and you can block it from there.\n\nFor banner ads on websites, use the Browser tab.",
            "செயல்பாடு தாவலைத் திறந்து அந்த டொமைனைத் தட்டவும். ஏன் அனுமதிக்கப்பட்டது என்பதைக் காட்டும்; அங்கிருந்தே தடுக்கலாம்.\n\nவலைத்தளங்களில் உள்ள பேனர் விளம்பரங்களுக்கு 'உலாவி' தாவலைப் பயன்படுத்தவும்."
        ),

        // ---- activity ----
        "act_title" to arrayOf("ක්‍රියාකාරකම්", "Activity", "செயல்பாடு"),
        "act_sub" to arrayOf(
            "ඩොමේන් එකක් තට්ටු කර හේතුව බලන්න",
            "Tap a domain to see the reason",
            "காரணத்தைக் காண ஒரு டொமைனைத் தட்டவும்"
        ),
        "chip_all" to arrayOf("සියල්ල", "All", "அனைத்தும்"),
        "chip_blocked" to arrayOf("බ්ලොක් වූ", "Blocked", "தடுக்கப்பட்டவை"),
        "chip_allowed" to arrayOf("අවසර ලත්", "Allowed", "அனுமதிக்கப்பட்டவை"),
        "log_empty" to arrayOf(
            "තවම ක්‍රියාකාරකම් නැත.\nආරක්ෂාව ක්‍රියාත්මක කර වෙබ් අඩවියක් බලන්න.",
            "No activity yet.\nTurn protection on and open a website.",
            "இன்னும் செயல்பாடு இல்லை.\nபாதுகாப்பை இயக்கி ஒரு வலைத்தளத்தைத் திறக்கவும்."
        ),
        "badge_block" to arrayOf("බ්ලොක්", "BLOCK", "தடை"),
        "badge_allow" to arrayOf("අවසර", "ALLOW", "அனுமதி"),
        "status_label" to arrayOf("තත්ත්වය", "Status", "நிலை"),
        "blocked_word" to arrayOf("බ්ලොක් කළා", "Blocked", "தடுக்கப்பட்டது"),
        "allowed_word" to arrayOf("අවසර දුන්නා", "Allowed", "அனுமதிக்கப்பட்டது"),
        "reason_label" to arrayOf("හේතුව", "Reason", "காரணம்"),
        "rule_label" to arrayOf("ගැලපුණු රීතිය", "Matched rule", "பொருந்திய விதி"),

        // ---- reasons (stored as keys) ----
        "r_list" to arrayOf("ඇඩ් ලැයිස්තුවේ ඇත", "In the ad list", "விளம்பரப் பட்டியலில் உள்ளது"),
        "r_custom" to arrayOf("ඔබේ බ්ලොක් ලැයිස්තුවේ ඇත", "In your block list", "உங்கள் தடுப்புப் பட்டியலில் உள்ளது"),
        "r_doh" to arrayOf(
            "ආරක්ෂිත DNS මග හැරීම නවත්වන ලදී",
            "Secure-DNS bypass stopped",
            "பாதுகாப்பான DNS தவிர்ப்பு நிறுத்தப்பட்டது"
        ),
        "r_white" to arrayOf("ඔබේ අවසර ලැයිස්තුවේ ඇත", "In your allow list", "உங்கள் அனுமதிப் பட்டியலில் உள்ளது"),
        "r_none" to arrayOf("කිසිම ඇඩ් ලැයිස්තුවක නැත", "Not in any ad list", "எந்த விளம்பரப் பட்டியலிலும் இல்லை"),
        "r_pattern" to arrayOf("ඇඩ් URL රටාවක් ගැලපුණා", "Matched an ad URL pattern", "விளம்பர URL வடிவம் பொருந்தியது"),

        // ---- entry detail ----
        "d_none" to arrayOf(
            "මෙම ඩොමේන් එක කිසිම ඇඩ් ලැයිස්තුවක නොමැති නිසා සාමාන්‍ය අඩවියක් ලෙස සලකා අවසර දුන්නා. මෙය ඇඩ් එකක් නම් 'බ්ලොක් කරන්න' ඔබන්න.",
            "This domain is not in any ad list, so it was treated as a normal site and allowed. If it is an ad, tap 'Block'.",
            "இந்த டொமைன் எந்த விளம்பரப் பட்டியலிலும் இல்லாததால் சாதாரண தளமாகக் கருதி அனுமதிக்கப்பட்டது. இது விளம்பரம் என்றால் 'தடு' என்பதைத் தட்டவும்."
        ),
        "d_white" to arrayOf(
            "ඔබම අවසර දුන් ඩොමේන් එකක් නිසා බ්ලොක් නොකළා.",
            "It is in your allow list, so it was not blocked.",
            "நீங்களே அனுமதித்த டொமைன் என்பதால் தடுக்கப்படவில்லை."
        ),
        "d_custom" to arrayOf(
            "ඔබම බ්ලොක් ලැයිස්තුවට දැමූ ඩොමේන් එකක්.",
            "A domain you added to your own block list.",
            "நீங்களே உங்கள் தடுப்புப் பட்டியலில் சேர்த்த டொமைன்."
        ),
        "d_doh" to arrayOf(
            "බ්‍රවුසරය ඇඩ් බ්ලොක් මග හැර යාම වැළැක්වීමට මෙම DNS සේවාව නවත්වා ඇත.",
            "This DNS service is blocked so the browser cannot bypass ad blocking.",
            "உலாவி விளம்பரத் தடுப்பைத் தவிர்க்காமல் இருக்க இந்த DNS சேவை தடுக்கப்பட்டுள்ளது."
        ),
        "d_list" to arrayOf(
            "මෙය ඇඩ්/ට්‍රැකර් ලැයිස්තුවක ඇත. නිවැරදි අඩවියක් කැඩෙනවා නම් 'අවසර දෙන්න' ඔබන්න.",
            "It is in an ad/tracker list. If a good site breaks, tap 'Allow'.",
            "இது விளம்பர/டிராக்கர் பட்டியலில் உள்ளது. நல்ல தளம் உடைந்தால் 'அனுமதி' என்பதைத் தட்டவும்."
        ),
        "d_pattern" to arrayOf(
            "මෙම ඉල්ලීමේ URL එක ඇඩ් එකක රටාවකට ගැලපුණා.",
            "The URL of this request matched a typical ad pattern.",
            "இந்தக் கோரிக்கையின் URL ஒரு விளம்பர வடிவத்துடன் பொருந்தியது."
        ),
        "close" to arrayOf("වසන්න", "Close", "மூடு"),
        "btn_allow" to arrayOf("අවසර දෙන්න", "Allow", "அனுமதி"),
        "btn_unlist" to arrayOf("ලැයිස්තුවෙන් ඉවත් කරන්න", "Remove from list", "பட்டியலிலிருந்து நீக்கு"),
        "btn_unallow" to arrayOf("අවසරය ඉවත් කරන්න", "Remove allow", "அனுமதியை நீக்கு"),
        "btn_block" to arrayOf("බ්ලොක් කරන්න", "Block", "தடு"),
        "saved" to arrayOf("සුරැකිණි", "Saved", "சேமிக்கப்பட்டது"),

        // ---- settings ----
        "set_title" to arrayOf("සැකසුම්", "Settings", "அமைப்புகள்"),
        "lang_title" to arrayOf("භාෂාව", "Language", "மொழி"),
        "lang_desc" to arrayOf("යෙදුමේ භාෂාව තෝරන්න", "Choose the app language", "செயலியின் மொழியைத் தேர்ந்தெடுக்கவும்"),
        "level_title" to arrayOf("ආරක්ෂණ මට්ටම", "Protection level", "பாதுகாப்பு நிலை"),
        "level_desc" to arrayOf(
            "ශක්තිමත් මට්ටම වැඩි ඇඩ් ලැයිස්තු හා දැඩි URL රටා භාවිතා කරයි. කලාතුරකින් සමහර අඩවි කැඩිය හැක.",
            "Strong uses larger ad lists and stricter URL patterns. It may rarely break a site.",
            "வலுவான நிலை பெரிய விளம்பரப் பட்டியல்களையும் கடுமையான URL வடிவங்களையும் பயன்படுத்தும். அரிதாக சில தளங்கள் உடையலாம்."
        ),
        "level_std" to arrayOf("සාමාන්‍ය", "Standard", "சாதாரண"),
        "level_strong" to arrayOf("ශක්තිමත්", "Strong", "வலுவான"),
        "doh_switch" to arrayOf(
            "ආරක්ෂිත DNS (DoH) මග හැරීම නවත්වන්න",
            "Block secure-DNS (DoH) bypass",
            "பாதுகாப்பான DNS (DoH) தவிர்ப்பைத் தடு"
        ),
        "shield_title" to arrayOf("බ්‍රවුසර ආරක්ෂණය", "Browser shield", "உலாவிப் பாதுகாப்பு"),
        "shield_desc" to arrayOf(
            "මේවා 'බ්‍රවුසරය' පිටුවට පමණක් බලපායි. වෙනස් කළ පසු පිටුව නැවත පූරණය කරන්න.",
            "These apply to the Browser tab only. Reload the page after changing them.",
            "இவை 'உலாவி' தாவலுக்கு மட்டுமே பொருந்தும். மாற்றிய பின் பக்கத்தை மீண்டும் ஏற்றவும்."
        ),
        "br_cosmetic" to arrayOf("බැනර් ඇඩ් සඟවන්න", "Hide banner ads", "பேனர் விளம்பரங்களை மறை"),
        "br_anti" to arrayOf(
            "Anti-adblock බාධක මග හරින්න",
            "Bypass anti-adblock walls",
            "Anti-adblock தடைகளைத் தவிர்"
        ),
        "br_popup" to arrayOf(
            "පොප්-අප් හා යළි-යොමු වීම් නවත්වන්න",
            "Block pop-ups & redirects",
            "பாப்-அப்கள் மற்றும் திசைமாற்றங்களைத் தடு"
        ),
        "white_title" to arrayOf("අවසර ලැයිස්තුව", "Allow list", "அனுமதிப் பட்டியல்"),
        "white_desc" to arrayOf(
            "මෙම ඩොමේන් කිසිදා බ්ලොක් නොකරයි (උප ඩොමේන් ද)",
            "These domains are never blocked (subdomains too)",
            "இந்த டொமைன்கள் ஒருபோதும் தடுக்கப்படாது (துணை டொமைன்களும்)"
        ),
        "custom_title" to arrayOf("මගේ බ්ලොක් ලැයිස්තුව", "My block list", "என் தடுப்புப் பட்டியல்"),
        "custom_desc" to arrayOf(
            "මෙම ඩොමේන් සැමවිටම බ්ලොක් කරයි",
            "These domains are always blocked",
            "இந்த டொமைன்கள் எப்போதும் தடுக்கப்படும்"
        ),
        "startup_title" to arrayOf("ආරම්භය හා ඇප්", "Startup & apps", "தொடக்கம் & செயலிகள்"),
        "boot_switch" to arrayOf(
            "ෆෝන් එක ඔන් වන විට ආරම්භ කරන්න",
            "Start when the phone boots",
            "தொலைபேசி இயங்கும்போது தொடங்கு"
        ),
        "pick_apps_btn" to arrayOf(
            "ෆිල්ටර් නොකළ යුතු ඇප් තෝරන්න",
            "Choose apps to exclude from filtering",
            "வடிகட்டக் கூடாத செயலிகளைத் தேர்ந்தெடுக்கவும்"
        ),
        "reset_btn" to arrayOf("සංඛ්‍යා නැවත සකසන්න", "Reset statistics", "புள்ளிவிவரங்களை மீட்டமை"),
        "nw_title" to arrayOf("ඇඩ් බ්ලොක් නොවෙනවා නම්", "If ads are not blocked", "விளம்பரங்கள் தடுக்கப்படாவிட்டால்"),
        "nw_body" to arrayOf(
            "1. Settings → Private DNS → Off (හෝ Automatic) කරන්න.\n2. Chrome → Settings → Privacy → Secure DNS → Off කරන්න.\n3. YouTube, Facebook වැනි ඇඩ්ස් ඒවායේම ඩොමේන් එකෙන් එන නිසා මේ ක්‍රමයෙන් නවත්වන්න බැහැ.\n4. වෙබ් අඩවි වල බැනර් ඇඩ් වලට 'බ්‍රවුසරය' පිටුව භාවිතා කරන්න.",
            "1. Settings → Private DNS → Off (or Automatic).\n2. Chrome → Settings → Privacy → Secure DNS → Off.\n3. Ads served from the app's own domain (YouTube, Facebook, etc.) cannot be stopped this way.\n4. For banner ads on websites, use the Browser tab.",
            "1. Settings → Private DNS → Off (அல்லது Automatic) செய்யவும்.\n2. Chrome → Settings → Privacy → Secure DNS → Off செய்யவும்.\n3. YouTube, Facebook போன்றவற்றின் விளம்பரங்கள் அவற்றின் சொந்த டொமைனிலிருந்து வருவதால் இந்த முறையில் நிறுத்த முடியாது.\n4. வலைத்தளங்களில் உள்ள பேனர் விளம்பரங்களுக்கு 'உலாவி' தாவலைப் பயன்படுத்தவும்."
        ),
        "add_btn" to arrayOf("එක් කරන්න", "Add", "சேர்"),
        "empty" to arrayOf("(හිස්)", "(empty)", "(காலி)"),
        "remove" to arrayOf("ඉවත් කරන්න", "Remove", "நீக்கு"),

        // ---- dialogs / toasts ----
        "updating" to arrayOf("ඇඩ් ලැයිස්තු යාවත්කාලීන වෙමින්...", "Updating ad lists...", "விளம்பரப் பட்டியல்கள் புதுப்பிக்கப்படுகின்றன..."),
        "updated" to arrayOf("යාවත්කාලීන විය: ඩොමේන් {n}", "Updated: {n} domains", "புதுப்பிக்கப்பட்டது: {n} டொமைன்கள்"),
        "update_fail" to arrayOf(
            "යාවත්කාලීන කළ නොහැකි විය (අන්තර්ජාලය පරීක්ෂා කරන්න)",
            "Could not update (check your internet)",
            "புதுப்பிக்க முடியவில்லை (இணையத்தைச் சரிபார்க்கவும்)"
        ),
        "reset_confirm" to arrayOf(
            "සංඛ්‍යා සහ ක්‍රියාකාරකම් ඉතිහාසය මකන්නද?",
            "Delete statistics and activity history?",
            "புள்ளிவிவரங்களையும் செயல்பாட்டு வரலாற்றையும் அழிக்கவா?"
        ),
        "yes" to arrayOf("ඔව්", "Yes", "ஆம்"),
        "no" to arrayOf("එපා", "No", "வேண்டாம்"),
        "pick_title" to arrayOf(
            "ෆිල්ටර් නොකරන ඇප් (ඇඩ් බ්ලොක් නොවේ)",
            "Apps not filtered (ads not blocked)",
            "வடிகட்டப்படாத செயலிகள் (விளம்பரங்கள் தடுக்கப்படாது)"
        ),
        "save" to arrayOf("සුරකින්න", "Save", "சேமி"),
        "cancel" to arrayOf("අවලංගු", "Cancel", "ரத்து"),
        "restart_toast" to arrayOf(
            "ආරක්ෂාව OFF කර නැවත ON කරන්න",
            "Turn protection OFF and ON again",
            "பாதுகாப்பை OFF செய்து மீண்டும் ON செய்யவும்"
        ),

        // ---- notification ----
        "notif_title" to arrayOf("AdBlocker ක්‍රියාත්මකයි", "AdBlocker is running", "AdBlocker இயங்குகிறது"),
        "notif_text" to arrayOf("ඇඩ් බ්ලොක් කරමින් පවතී", "Blocking ads", "விளம்பரங்களைத் தடுக்கிறது"),

        // ---- browser ----
        "br_hint" to arrayOf("ලිපිනය හෝ සෙවුම", "Address or search", "முகவரி அல்லது தேடல்"),
        "br_blocked_page" to arrayOf(
            "මෙම පිටුවේ බ්ලොක් කළ: {n}",
            "Blocked on this page: {n}",
            "இந்தப் பக்கத்தில் தடுத்தவை: {n}"
        )
    )
}
