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
        "nav_browser" to arrayOf("බ්‍රවුසරය", "Browser", "பிரவுசர்"),
        "nav_settings" to arrayOf("සැකසුම්", "Settings", "அமைப்புகள்"),

        // ---- home ----
        "home_sub" to arrayOf(
            "ඔයාගේ ෆෝන් එකේ ඇඩ්ස් නවත්තමු",
            "Stop ads on your phone",
            "உங்கள் போனில் விளம்பரங்களுக்கு முற்றுப்புள்ளி வையுங்கள்"
        ),
        "status_on" to arrayOf("ආරක්ෂාව ඔන් වෙලා තියෙනවා", "Protection is ON", "பாதுகாப்பு ஆன் ஆகியுள்ளது"),
        "status_off" to arrayOf("ආරක්ෂාව ඕෆ් වෙලා", "Protection is OFF", "பாதுகாப்பு ஆஃப் ஆகியுள்ளது"),
        "hint_on" to arrayOf("නවත්තන්න බටන් එක ඔබන්න", "Tap the button to stop", "நிறுத்த பட்டனைத் தட்டுங்கள்"),
        "hint_off" to arrayOf("පටන් ගන්න බටන් එක ඔබන්න", "Tap the button to start", "தொடங்க பட்டனைத் தட்டுங்கள்"),
        "blocked_req" to arrayOf("බ්ලොක් කරපු රික්වෙස්ට්", "Blocked requests", "தடுத்த ரிக்வெஸ்ட்கள்"),
        "allowed" to arrayOf("ඉඩ දුන්න", "Allowed", "அனுமதித்தவை"),
        "total_req" to arrayOf("මුළු රික්වෙස්ට්", "Total requests", "மொத்த ரிக்வெஸ்ட்கள்"),
        "block_rate" to arrayOf("බ්ලොක් කළ ප්‍රතිශතය", "Block rate", "தடுத்த சதவீதம்"),
        "ad_list" to arrayOf("ඇඩ් ලිස්ට් එක", "Ad list", "விளம்பர லிஸ்ட்"),
        "update_now" to arrayOf("දැන් අප්ඩේට් කරන්න", "Update now", "இப்போதே அப்டேட் செய்"),
        "list_info" to arrayOf(
            "බ්ලොක් ලිස්ට් එකේ ඩොමේන් {n}ක් තියෙනවා\nඅන්තිමට අප්ඩේට් කළේ: {d}",
            "{n} domains in the block list\nLast updated: {d}",
            "பிளாக் லிஸ்ட்டில் {n} டொமைன்கள் உள்ளன\nகடைசியாக அப்டேட் செய்தது: {d}"
        ),
        "list_never" to arrayOf(
            "තාම අප්ඩේට් කරලා නෑ (ඇප් එකේ තියෙන ලිස්ට් එක විතරයි)",
            "Never (built-in list only)",
            "இன்னும் அப்டேட் செய்யவில்லை (ஆப்பில் உள்ள லிஸ்ட் மட்டும்)"
        ),
        "tip_title" to arrayOf("තාමත් ඇඩ් පේනවද?", "Still seeing an ad?", "இன்னும் விளம்பரம் வருகிறதா?"),
        "tip_body" to arrayOf(
            "ක්‍රියාකාරකම් පිටුවට ගිහින් අදාළ ඩොමේන් එක ටැප් කරන්න. ඒක ඇයි ඉඩ දුන්නේ කියලා පෙන්නනවා, ඕනේ නම් එතනින්ම බ්ලොක් කරන්නත් පුළුවන්.\n\nවෙබ්සයිට් වල තියෙන බැනර් ඇඩ්ස් වලට 'බ්‍රවුසරය' පිටුව පාවිච්චි කරන්න.",
            "Open the Activity tab and tap that domain. It shows why it was allowed, and you can block it from there.\n\nFor banner ads on websites, use the Browser tab.",
            "செயல்பாடு டேப்புக்குப் போய் அந்த டொமைனைத் தட்டுங்கள். ஏன் அனுமதித்தது என்று காட்டும்; வேண்டுமென்றால் அங்கேயே பிளாக் செய்துவிடலாம்.\n\nவெப்சைட்களில் வரும் பேனர் விளம்பரங்களுக்கு 'பிரவுசர்' டேப்பைப் பயன்படுத்துங்கள்."
        ),

        // ---- activity ----
        "act_title" to arrayOf("ක්‍රියාකාරකම්", "Activity", "செயல்பாடு"),
        "act_sub" to arrayOf(
            "හේතුව බලන්න ඩොමේන් එකක් ටැප් කරන්න",
            "Tap a domain to see the reason",
            "காரணத்தைப் பார்க்க ஒரு டொமைனைத் தட்டுங்கள்"
        ),
        "chip_all" to arrayOf("සියල්ල", "All", "அனைத்தும்"),
        "chip_blocked" to arrayOf("බ්ලොක් කළ", "Blocked", "தடுத்தவை"),
        "chip_allowed" to arrayOf("ඉඩ දුන්", "Allowed", "அனுமதித்தவை"),
        "log_empty" to arrayOf(
            "තාම මොකුත් නෑ.\nආරක්ෂාව ඔන් කරලා වෙබ්සයිට් එකක් බලන්න.",
            "No activity yet.\nTurn protection on and open a website.",
            "இன்னும் எதுவும் இல்லை.\nபாதுகாப்பை ஆன் செய்துவிட்டு ஒரு வெப்சைட்டைத் திறந்து பாருங்கள்."
        ),
        "badge_block" to arrayOf("බ්ලොක්", "BLOCK", "தடை"),
        "badge_allow" to arrayOf("ඉඩ", "ALLOW", "அனுமதி"),
        "status_label" to arrayOf("තත්ත්වය", "Status", "நிலை"),
        "blocked_word" to arrayOf("බ්ලොක් කළා", "Blocked", "தடுத்தது"),
        "allowed_word" to arrayOf("ඉඩ දුන්නා", "Allowed", "அனுமதித்தது"),
        "reason_label" to arrayOf("හේතුව", "Reason", "காரணம்"),
        "rule_label" to arrayOf("ගැලපුණු රූල් එක", "Matched rule", "பொருந்திய ரூல்"),

        // ---- reasons (stored as keys) ----
        "r_list" to arrayOf("ඇඩ් ලිස්ට් එකේ තියෙනවා", "In the ad list", "விளம்பர லிஸ்ட்டில் உள்ளது"),
        "r_custom" to arrayOf("ඔයාගේ බ්ලොක් ලිස්ට් එකේ තියෙනවා", "In your block list", "உங்கள் பிளாக் லிஸ்ட்டில் உள்ளது"),
        "r_doh" to arrayOf(
            "සුරක්ෂිත DNS මගහැරීම නැවැත්වුවා",
            "Secure-DNS bypass stopped",
            "பாதுகாப்பான DNS தவிர்ப்பு நிறுத்தப்பட்டது"
        ),
        "r_white" to arrayOf("ඔයාගේ ඉඩ දෙන ලිස්ට් එකේ තියෙනවා", "In your allow list", "உங்கள் அனுமதி லிஸ்ட்டில் உள்ளது"),
        "r_none" to arrayOf("කිසිම ඇඩ් ලිස්ට් එකක නෑ", "Not in any ad list", "எந்த விளம்பர லிஸ்ட்டிலும் இல்லை"),
        "r_pattern" to arrayOf("ඇඩ් එකක URL රටාවකට ගැලපුණා", "Matched an ad URL pattern", "விளம்பர URL வடிவத்துடன் பொருந்தியது"),

        // ---- entry detail ----
        "d_none" to arrayOf(
            "මේ ඩොමේන් එක කිසිම ඇඩ් ලිස්ට් එකක නැති නිසා සාමාන්‍ය සයිට් එකක් විදිහට සලකලා ඉඩ දුන්නා. මේක ඇඩ් එකක් නම් 'බ්ලොක් කරන්න' ඔබන්න.",
            "This domain is not in any ad list, so it was treated as a normal site and allowed. If it is an ad, tap 'Block'.",
            "இந்த டொமைன் எந்த விளம்பர லிஸ்ட்டிலும் இல்லாததால் சாதாரண சைட்டாக எடுத்துக்கொண்டு அனுமதித்தது. இது விளம்பரம்தான் என்றால் 'தடு' என்பதைத் தட்டுங்கள்."
        ),
        "d_white" to arrayOf(
            "මේක ඔයා ඉඩ දීලා තියෙන ඩොමේන් එකක් නිසා බ්ලොක් කළේ නෑ.",
            "It is in your allow list, so it was not blocked.",
            "இது நீங்களே அனுமதித்த டொமைன், அதனால் தடுக்கவில்லை."
        ),
        "d_custom" to arrayOf(
            "මේක ඔයාම බ්ලොක් ලිස්ට් එකට දාපු ඩොමේන් එකක්.",
            "A domain you added to your own block list.",
            "இது நீங்களே உங்கள் பிளாக் லிஸ்ட்டில் சேர்த்த டொமைன்."
        ),
        "d_doh" to arrayOf(
            "බ්‍රවුසරය ඇඩ් බ්ලොකර් එක මගහැරලා යන එක නවත්තන්න මේ DNS සේවාව බ්ලොක් කරලා තියෙන්නේ.",
            "This DNS service is blocked so the browser cannot bypass ad blocking.",
            "பிரவுசர் விளம்பரத் தடுப்பைத் தாண்டிப் போகாமல் இருக்க, இந்த DNS சேவை தடுக்கப்பட்டுள்ளது."
        ),
        "d_list" to arrayOf(
            "මේක ඇඩ්/ට්‍රැකර් ලිස්ට් එකක තියෙනවා. හොඳ සයිට් එකක් වැඩ නැති වුණොත් 'ඉඩ දෙන්න' ඔබන්න.",
            "It is in an ad/tracker list. If a good site breaks, tap 'Allow'.",
            "இது விளம்பர/டிராக்கர் லிஸ்ட்டில் உள்ளது. நல்ல சைட் வேலை செய்யாவிட்டால் 'அனுமதி' என்பதைத் தட்டுங்கள்."
        ),
        "r_keyword" to arrayOf(
            "Family safe mode: gambling / adult නමක් තියෙනවා",
            "Family safe mode: gambling / adult name",
            "Family safe mode: gambling / adult பெயர்"
        ),
        "d_keyword" to arrayOf(
            "මේ domain නමේ gambling හෝ adult site එකකට අයිති වචනයක් තියෙනවා, ඒ නිසා Family safe mode එකෙන් block කළා. අලුත් mirror domains වුනත් මේකෙන් අල්ලනවා.",
            "This domain name contains a word used by gambling or adult sites, so Family safe mode blocked it. This also catches new mirror domains.",
            "இந்த டொமைன் பெயரில் gambling அல்லது adult தளங்கள் பயன்படுத்தும் சொல் உள்ளது, அதனால் Family safe mode தடுத்தது. புதிய mirror டொமைன்களையும் இது பிடிக்கும்."
        ),
        "d_pattern" to arrayOf(
            "මේ රික්වෙස්ට් එකේ URL එක සාමාන්‍ය ඇඩ් එකක රටාවකට ගැලපුණා.",
            "The URL of this request matched a typical ad pattern.",
            "இந்த ரிக்வெஸ்ட்டின் URL வழக்கமான விளம்பர வடிவத்துடன் பொருந்தியது."
        ),
        "close" to arrayOf("වසන්න", "Close", "மூடு"),
        "btn_allow" to arrayOf("ඉඩ දෙන්න", "Allow", "அனுமதி"),
        "btn_unlist" to arrayOf("ලිස්ට් එකෙන් අයින් කරන්න", "Remove from list", "லிஸ்ட்டிலிருந்து நீக்கு"),
        "btn_unallow" to arrayOf("ඉඩ දීම අයින් කරන්න", "Remove allow", "அனுமதியை நீக்கு"),
        "btn_block" to arrayOf("බ්ලොක් කරන්න", "Block", "தடு"),
        "saved" to arrayOf("සේව් වුණා", "Saved", "சேமித்தாச்சு"),

        // ---- settings ----
        "set_title" to arrayOf("සැකසුම්", "Settings", "அமைப்புகள்"),
        "lang_title" to arrayOf("භාෂාව", "Language", "மொழி"),
        "lang_desc" to arrayOf("ඇප් එකේ භාෂාව තෝරන්න", "Choose the app language", "ஆப்பின் மொழியைத் தேர்ந்தெடுங்கள்"),
        "level_title" to arrayOf("ආරක්ෂණ මට්ටම", "Protection level", "பாதுகாப்பு நிலை"),
        "level_desc" to arrayOf(
            "ශක්තිමත් මට්ටමේදී ලොකු ඇඩ් ලිස්ට් සහ දැඩි URL රටා පාවිච්චි කරනවා. කලාතුරකින් සමහර සයිට් වැඩ නැති වෙන්න පුළුවන්.",
            "Strong uses larger ad lists and stricter URL patterns. It may rarely break a site.",
            "வலுவான நிலையில் பெரிய விளம்பர லிஸ்ட்களும் கடுமையான URL வடிவங்களும் பயன்படுத்தப்படும். அரிதாக சில சைட்கள் வேலை செய்யாமல் போகலாம்."
        ),
        "level_std" to arrayOf("සාමාන්‍ය", "Standard", "சாதாரணம்"),
        "level_strong" to arrayOf("ශක්තිමත්", "Strong", "வலுவானது"),
        "doh_switch" to arrayOf(
            "සුරක්ෂිත DNS (DoH) මගහැරීම නවත්වන්න",
            "Block secure-DNS (DoH) bypass",
            "பாதுகாப்பான DNS (DoH) தவிர்ப்பைத் தடு"
        ),
        "shield_title" to arrayOf("බ්‍රවුසර ආරක්ෂණය", "Browser shield", "பிரவுசர் பாதுகாப்பு"),
        "shield_desc" to arrayOf(
            "මේවා බලපාන්නේ 'බ්‍රවුසරය' පිටුවට විතරයි. වෙනස් කළාට පස්සේ පිටුව රීලෝඩ් කරන්න.",
            "These apply to the Browser tab only. Reload the page after changing them.",
            "இவை 'பிரவுசர்' டேப்புக்கு மட்டுமே பொருந்தும். மாற்றிய பின் பக்கத்தை ரீலோட் செய்யுங்கள்."
        ),
        "br_cosmetic" to arrayOf("බැනර් ඇඩ්ස් හංගන්න", "Hide banner ads", "பேனர் விளம்பரங்களை மறை"),
        "br_anti" to arrayOf(
            "Anti-adblock බාධා මගහරින්න",
            "Bypass anti-adblock walls",
            "Anti-adblock தடைகளைத் தாண்டு"
        ),
        "br_popup" to arrayOf(
            "පොප්-අප් සහ රීඩිරෙක්ට් නවත්වන්න",
            "Block pop-ups & redirects",
            "பாப்-அப், ரீடைரக்ட்களைத் தடு"
        ),
        "white_title" to arrayOf("ඉඩ දෙන ලිස්ට් එක", "Allow list", "அனுமதி லிஸ்ட்"),
        "white_desc" to arrayOf(
            "මේ ඩොමේන් කවදාවත් බ්ලොක් කරන්නේ නෑ (සබ්ඩොමේන් ඇතුළුව)",
            "These domains are never blocked (subdomains too)",
            "இந்த டொமைன்கள் எப்போதும் தடுக்கப்படாது (சப்டொமைன்களும்)"
        ),
        "custom_title" to arrayOf("මගේ බ්ලොක් ලිස්ට් එක", "My block list", "என் பிளாக் லிஸ்ட்"),
        "custom_desc" to arrayOf(
            "මේ ඩොමේන් හැමවෙලේම බ්ලොක් කරනවා",
            "These domains are always blocked",
            "இந்த டொமைன்கள் எப்போதும் தடுக்கப்படும்"
        ),
        "data_saved" to arrayOf("ඉතුරු කළ ඩේටා (ආසන්න අගයක්)", "Data saved (estimate)", "மிச்சப்படுத்திய டேட்டா (மதிப்பீடு)"),
        "data_saved_note" to arrayOf(
            "බ්ලොක් කළ රික්වෙස්ට් අනුව දාපු ආසන්න අගයක් විතරයි",
            "Approximate, based on blocked requests",
            "தடுத்த ரிக்வெஸ்ட்களை வைத்துப் போட்ட தோராயக் கணக்கு"
        ),
        "extra_title" to arrayOf("අමතර ආරක්ෂාව", "Extra protection", "கூடுதல் பாதுகாப்பு"),
        "family_switch" to arrayOf("ෆැමිලි සේෆ් මෝඩ් එක", "Family safe mode", "ஃபேமிலி சேஃப் மோட்"),
        "family_desc" to arrayOf(
            "වැඩිහිටි සහ ඔට්ටු/ජුවා අඩවි බ්ලොක් කරනවා",
            "Blocks adult and gambling sites",
            "வயதுவந்தோர், சூதாட்ட சைட்களைத் தடுக்கும்"
        ),
        "dns_title" to arrayOf("DNS සර්වර් එක", "DNS server", "DNS சர்வர்"),
        "dns_desc" to arrayOf(
            "ඇඩ් නොවන රික්වෙස්ට් යවන්න පාවිච්චි කරන DNS එක තෝරන්න",
            "Choose the DNS used for allowed requests",
            "அனுமதிக்கப்பட்ட ரிக்வெஸ்ட்களுக்கு எந்த DNS-ஐப் பயன்படுத்த வேண்டும் என்று தேர்ந்தெடுங்கள்"
        ),
        "ds_title" to arrayOf("ඩේටා ඉතිරි කරන්න", "Data saver", "டேட்டாவைச் சேமியுங்கள்"),
        "ds_desc" to arrayOf(
            "මොබයිල් ඩේටා පැකේජ් එක ඉක්මනට ඉවර වෙන එක අඩු කරගන්න.",
            "Helps your mobile data last longer.",
            "மொபைல் டேட்டா சீக்கிரம் தீர்ந்துபோவதைக் குறைக்க உதவும்."
        ),
        "ds_browser" to arrayOf(
            "බ්‍රවුසරයේ පින්තූර, වීඩියෝ, ෆොන්ට් ලෝඩ් කරන්න එපා",
            "In the Browser tab, don't load images, videos and web fonts",
            "பிரவுசரில் படங்கள், வீடியோ, ஃபாண்ட்களை லோட் செய்யாதே"
        ),
        "clear_dns_btn" to arrayOf(
            "Site එකක් unblock කලා load වෙන්නේ නැත්නම් මෙතන click කරන්න",
            "Site not loading after unblocking? Tap here",
            "Unblock செய்த பிறகும் தளம் திறக்கவில்லையா? இங்கே தட்டவும்"
        ),
        "clear_dns_desc" to arrayOf(
            "ඔයාගේ browser එකේ App info screen එක අරින්නෙ. ඒකේ Storage > Clear cache tap කරලා අර site එක ආයේ load කරන්න. (Clear data එපා - login/history delete වෙනවා.)",
            "Opens your browser's App info screen. Tap Storage > Clear cache there, then reload the site. (Not Clear data - that deletes logins/history.)",
            "உங்கள் browser இன் App info திரையைத் திறக்கும். அங்கு Storage > Clear cache தட்டி, தளத்தை மீண்டும் ஏற்றவும். (Clear data வேண்டாம் - logins/history அழிந்துவிடும்.)"
        ),
        "clear_dns_toast" to arrayOf(
            "App info open වුනා. Storage > Clear cache tap කරලා site එක reload කරන්න.",
            "App info opened. Tap Storage > Clear cache, then reload the site.",
            "App info திறந்தது. Storage > Clear cache தட்டி, தளத்தை மீண்டும் ஏற்றவும்."
        ),
        "clear_dns_fail" to arrayOf(
            "Browser එක හොයාගන්න බැරි වුනා. Phone Settings > Apps > ඔයාගේ browser > Storage > Clear cache තට්ටු කරන්න.",
            "Couldn't find your browser. Go to Phone Settings > Apps > your browser > Storage > Clear cache.",
            "உங்கள் browser ஐக் கண்டுபிடிக்க முடியவில்லை. Phone Settings > Apps > your browser > Storage > Clear cache க்குச் செல்லவும்."
        ),
        "lic_title" to arrayOf(
            "Continue කරන්න license key එක දාන්න",
            "Enter your license key to continue",
            "தொடர உங்கள் license key ஐ உள்ளிடவும்"
        ),
        "lic_hint" to arrayOf(
            "License key",
            "License key",
            "License key"
        ),
        "lic_activate" to arrayOf(
            "Activate කරන්න",
            "Activate",
            "செயல்படுத்து"
        ),
        "lic_empty" to arrayOf(
            "Key එක දාන්න",
            "Enter a key",
            "ஒரு key ஐ உள்ளிடவும்"
        ),
        "lic_checking" to arrayOf(
            "චෙක් කරනවා...",
            "Checking...",
            "சரிபார்க்கிறது..."
        ),
        "lic_invalid" to arrayOf(
            "Key එක වැරදියි, හරි නෑ. Internet එක on කරලා ආයේ try කරන්න.",
            "Invalid key. Make sure you're online and try again.",
            "Key தவறானது. இணையத்துடன் இணைந்துள்ளீர்களா எனப் பார்த்து மீண்டும் முயற்சிக்கவும்."
        ),
        "startup_title" to arrayOf("ස්ටාර්ට්අප් සහ ඇප්ස්", "Startup & apps", "ஸ்டார்ட்அப் & ஆப்ஸ்"),
        "lock_title" to arrayOf(
            "Uninstall ආරක්ෂාව",
            "Uninstall protection",
            "Uninstall பாதுகாப்பு"
        ),
        "lock_switch" to arrayOf(
            "Uninstall කරන්න බැරි වෙන්න ලොක් කරන්න",
            "Prevent this app from being uninstalled",
            "இந்த ஆப்பை uninstall செய்ய முடியாதபடி பூட்டு"
        ),
        "lock_desc" to arrayOf(
            "Device admin ඔන් කළාම, මුලින් මේක off කරනකම් app එක uninstall කරන්න බෑ. ඕනෑම වෙලාවක මෙතනින් හෝ Settings > Device admin apps වලින් off කරන්න පුළුවන්.",
            "While device admin is on, the app cannot be uninstalled until you turn this off. You can turn it off any time here or in Settings > Device admin apps.",
            "Device admin ஆன் இருக்கும் வரை, இதை ஆஃப் செய்யாமல் ஆப்பை uninstall செய்ய முடியாது. எப்போது வேண்டுமானாலும் இங்கே அல்லது Settings > Device admin apps இல் ஆஃப் செய்யலாம்."
        ),
        "lock_on_note" to arrayOf(
            "Uninstall ආරක්ෂාව ඔන්. මෙතනින් off කරන්න බෑ. Off කරන්න ඕන නම් Phone Settings > Security > Device admin apps වලින් AdBlocker off කරන්න.",
            "Uninstall protection is on. It cannot be turned off here. To turn it off, go to Phone Settings > Security > Device admin apps and disable AdBlocker.",
            "Uninstall பாதுகாப்பு ஆன். இங்கே ஆஃப் செய்ய முடியாது. Phone Settings > Security > Device admin apps இல் AdBlocker ஐ ஆஃப் செய்யவும்."
        ),
        "lock_disable_warn" to arrayOf(
            "මේක off කළොත් app එක uninstall කරන්න පුළුවන් වෙනවා.",
            "Turning this off will allow the app to be uninstalled.",
            "இதை ஆஃப் செய்தால் ஆப்பை uninstall செய்ய முடியும்."
        ),
        "lock_why" to arrayOf(
            "Uninstall ආරක්ෂාව ඔන් කරන්න",
            "Turn on uninstall protection",
            "Uninstall பாதுகாப்பை ஆன் செய்"
        ),
        "boot_switch" to arrayOf(
            "ෆෝන් එක ඔන් වුණාම ඉබේම පටන් ගන්න",
            "Start when the phone boots",
            "போன் ஆன் ஆனதும் தானாகத் தொடங்கு"
        ),
        "pick_apps_btn" to arrayOf(
            "ෆිල්ටර් කරන්න ඕනේ නැති ඇප්ස් තෝරන්න",
            "Choose apps to exclude from filtering",
            "வடிகட்ட வேண்டாத ஆப்ஸைத் தேர்ந்தெடுங்கள்"
        ),
        "reset_btn" to arrayOf("සංඛ්‍යා රීසෙට් කරන්න", "Reset statistics", "புள்ளிவிவரங்களை ரீசெட் செய்"),
        "nw_title" to arrayOf("ඇඩ්ස් බ්ලොක් වෙන්නේ නැත්නම්", "If ads are not blocked", "விளம்பரங்கள் தடுக்கப்படவில்லை என்றால்"),
        "nw_body" to arrayOf(
            "1. Settings → Private DNS → Off (නැත්නම් Automatic) කරන්න.\n2. Chrome → Settings → Privacy → Secure DNS → Off කරන්න.\n3. YouTube, Facebook වගේ ඇප්ස් වල ඇඩ්ස් එන්නේ ඒවගෙම ඩොමේන් එකෙන් නිසා මේ ක්‍රමයෙන් නවත්තන්න බෑ.\n4. වෙබ්සයිට් වල බැනර් ඇඩ්ස් වලට 'බ්‍රවුසරය' පිටුව පාවිච්චි කරන්න.",
            "1. Settings → Private DNS → Off (or Automatic).\n2. Chrome → Settings → Privacy → Secure DNS → Off.\n3. Ads served from the app's own domain (YouTube, Facebook, etc.) cannot be stopped this way.\n4. For banner ads on websites, use the Browser tab.",
            "1. Settings → Private DNS → Off (அல்லது Automatic) ஆக மாற்றுங்கள்.\n2. Chrome → Settings → Privacy → Secure DNS → Off ஆக மாற்றுங்கள்.\n3. YouTube, Facebook போன்ற ஆப்களின் விளம்பரங்கள் அவற்றின் சொந்த டொமைனிலிருந்தே வருவதால், இந்த முறையில் அவற்றை நிறுத்த முடியாது.\n4. வெப்சைட்களில் வரும் பேனர் விளம்பரங்களுக்கு 'பிரவுசர்' டேப்பைப் பயன்படுத்துங்கள்."
        ),
        "add_btn" to arrayOf("එකතු කරන්න", "Add", "சேர்"),
        "empty" to arrayOf("(හිස්)", "(empty)", "(காலி)"),
        "remove" to arrayOf("අයින් කරන්න", "Remove", "நீக்கு"),

        // ---- dialogs / toasts ----
        "updating" to arrayOf("ඇඩ් ලිස්ට් අප්ඩේට් වෙමින් පවතිනවා...", "Updating ad lists...", "விளம்பர லிஸ்ட்கள் அப்டேட் ஆகிக்கொண்டிருக்கின்றன..."),
        "updated" to arrayOf("අප්ඩේට් වුණා: ඩොමේන් {n}ක්", "Updated: {n} domains", "அப்டேட் ஆனது: {n} டொமைன்கள்"),
        "update_fail" to arrayOf(
            "අප්ඩේට් කරන්න බැරි වුණා (ඉන්ටර්නෙට් එක චෙක් කරන්න)",
            "Could not update (check your internet)",
            "அப்டேட் செய்ய முடியவில்லை (இன்டர்நெட்டைச் சரிபாருங்கள்)"
        ),
        "reset_confirm" to arrayOf(
            "සංඛ්‍යා සහ ක්‍රියාකාරකම් ඉතිහාසය මකන්නද?",
            "Delete statistics and activity history?",
            "புள்ளிவிவரங்களையும் செயல்பாட்டு வரலாற்றையும் அழிக்கவா?"
        ),
        "yes" to arrayOf("ඔව්", "Yes", "ஆம்"),
        "no" to arrayOf("එපා", "No", "வேண்டாம்"),
        "pick_title" to arrayOf(
            "ෆිල්ටර් නොකරන ඇප්ස් (මේවායේ ඇඩ්ස් බ්ලොක් වෙන්නේ නෑ)",
            "Apps not filtered (ads not blocked)",
            "வடிகட்டப்படாத ஆப்ஸ் (இவற்றில் விளம்பரங்கள் தடுக்கப்படாது)"
        ),
        "save" to arrayOf("සේව් කරන්න", "Save", "சேமி"),
        "cancel" to arrayOf("අවලංගු කරන්න", "Cancel", "ரத்து செய்"),
        "restart_toast" to arrayOf(
            "ආරක්ෂාව ඕෆ් කරලා ආයෙත් ඔන් කරන්න",
            "Turn protection OFF and ON again",
            "பாதுகாப்பை OFF செய்துவிட்டு மீண்டும் ON செய்யுங்கள்"
        ),

        // ---- notification ----
        "notif_title" to arrayOf("AdBlocker වැඩ කරනවා", "AdBlocker is running", "AdBlocker இயங்குகிறது"),
        "notif_text" to arrayOf("ඇඩ්ස් බ්ලොක් කරමින් ඉන්නවා", "Blocking ads", "விளம்பரங்களைத் தடுத்துக்கொண்டிருக்கிறது"),

        // ---- browser ----
        "br_hint" to arrayOf("ලිපිනය හෝ සෙවුම", "Address or search", "முகவரி அல்லது தேடல்"),
        "br_blocked_page" to arrayOf(
            "මේ පිටුවේ බ්ලොක් කළ ගාණ: {n}",
            "Blocked on this page: {n}",
            "இந்தப் பக்கத்தில் தடுத்தவை: {n}"
        )
    )
}
