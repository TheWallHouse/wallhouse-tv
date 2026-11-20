// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * A CleanYourTV launcher's own settings, as its theme provider gives them (`settings.json`, launcher 1204+): the
 * choices made in its Launcher settings and what Home uses now ([effective]), plus the dock, which lives in the theme
 * (`config.json` `dock_apps`). [supported] is false for a launcher too old to answer, which then only takes a theme.
 */
data class LauncherSettings(
    val pkg: String,
    val supported: Boolean,
    val version: Int? = null,
    /** What Home shows now, by settings.json key; the theme's value where nothing was chosen on the TV. */
    val effective: Map<String, Any> = emptyMap(),
    /** The choices made on the TV (or from here), by key: a theme push resets them, so they are written back after one. */
    val chosen: Map<String, Any> = emptyMap(),
    val dock: List<String> = emptyList(),
    /** The keys the launcher accepts in settings.json, so a newer setting shows only where it works. */
    val keys: Set<String> = emptySet(),
    /** The theme's hidden_apps and app_keys as Home uses them (launcher 1206+); null when the launcher doesn't say. */
    val hidden: List<String>? = null,
    val appKeys: List<String>? = null,
    /** The font this app sent (the theme's font_name), or null for the launcher's own. */
    val fontName: String? = null,
    /** The wallpaper collection's images, by name (launcher 1208+); null when the launcher doesn't say. */
    val wallpaperImages: List<String>? = null,
    /** The looks this launcher build can draw (WallHouse Launcher 1208+), in its order; empty when it has one. */
    val aspects: List<String> = emptyList(),
    /** The theme's hardware settings now ([tvValues] of its config.json), to tell what a [TvReport] would change. */
    val tv: Map<String, Any> = emptyMap(),
) {
    fun int(key: String) = (effective[key] as? Number)?.toInt()
    fun bool(key: String) = effective[key] as? Boolean
    fun string(key: String) = effective[key] as? String

    companion object Keys {
        const val COLUMNS = "columns"
        const val ROWS = "rows_below_dock"
        const val DOCK_OPACITY = "dock_opacity"
        const val CLOCK = "clock_format"
        const val TILES = "nothing_tiles"
        const val NAME = "nothing_greeting_name"
        const val ANIMATIONS = "animations"
        const val LOCALE = "locale"
        const val ASPECT = "aspect"
        const val PALETTE = "terminal_palette"
        const val TONE = "cyberpunk_tone"
        const val DUNE_TONE = "dune_tone"
        const val LEGEND_TONE = "legend_tone"
        const val ORBIT_TONE = "orbit_tone"
        const val CRT_TONE = "crt_tone"
        const val PULSE_TONE = "pulse_tone"
        const val TACTICAL_TONE = "tactical_tone"
        /**
         * WallHouse Launcher's looks, offered even before the TV's launcher has them. Terminal took the place of the two
         * terminal looks ("windows" and "console"), which an older launcher still lists itself.
         */
        val ASPECT_CHOICES = listOf("nothing", "terminal", "cyberpunk", "dune", "legend", "orbit", "crt", "pulse", "tactical")
        /** The terminal looks' palettes, as the launcher names them (an older launcher had "catppuccin" for "green"). */
        val PALETTE_CHOICES = listOf("tokyo-night", "green", "gruvbox", "nord")
        /** Cyberpunk's neon colours, as the launcher names them. */
        val TONE_CHOICES = listOf("yellow", "pink", "cyan")
        /** Dune's skies, as the launcher names them. */
        val DUNE_TONE_CHOICES = listOf("dusk", "noon", "night")
        /** Legend's maps, as the launcher names them. */
        val LEGEND_TONE_CHOICES = listOf("parchment", "night", "embers")
        /** Orbit's skies, as the launcher names them. */
        val ORBIT_TONE_CHOICES = listOf("night", "sunrise", "mars")
        /** CRT's phosphors, Pulse's skies and Tactical's weathers, as the launcher names them. */
        val CRT_TONE_CHOICES = listOf("green", "amber", "ice")
        val PULSE_TONE_CHOICES = listOf("night", "pearl", "aurora")
        val TACTICAL_TONE_CHOICES = listOf("night", "storm")

        /** Launcher languages: "" follows the TV. Each is named in its own language ([app.tellyscope.data.AppLanguage.name]). */
        val LOCALE_CHOICES = listOf("", "es-ES", "en-US", "gl")

        /** The values each choice may take, as the launcher's own Launcher settings offers them. */
        val COLUMN_CHOICES = listOf(4, 5, 6, 7)
        val ROW_CHOICES = listOf(0, 1, 2, 3)
        val OPACITY_CHOICES = listOf(100, 70, 50, 30)
        val CLOCK_CHOICES = listOf("system", "12", "24")
        val TILE_CHOICES = listOf("mono_red", "mono", "off")
        const val NAME_MAX = 40
        /** The dock row holds this many at most, whatever the columns. */
        const val DOCK_MAX = 7
    }
}

/** [text] from `content read` of settings.json; not supported when it isn't a settings snapshot. */
fun parseLauncherSettings(pkg: String, text: String?): LauncherSettings {
    val o = text?.trim()?.takeIf { it.startsWith("{") }?.let { runCatching { JSONObject(it) }.getOrNull() }
        ?.takeIf { it.has("keys") } ?: return LauncherSettings(pkg, supported = false)
    val now = o.optJSONObject("effective") ?: JSONObject()
    val effective = buildMap {
        for (k in now.keys()) {
            when (val v = now.opt(k)) {
                is Number, is Boolean, is String -> put(k, v)
            }
        }
    }
    val chosen = buildMap {
        for (k in o.keys()) {
            if (k == "version" || k == "keys" || k == "effective") continue
            when (val v = o.opt(k)) {
                is Number, is Boolean, is String -> put(k, v)
            }
        }
    }
    fun list(key: String) = now.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) } }
    val dock = now.optJSONArray("dock_apps")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf(PACKAGE::matches) } }.orEmpty()
    return LauncherSettings(pkg, supported = true, version = o.optInt("version").takeIf { it > 0 }, effective = effective, chosen = chosen, dock = dock,
        keys = o.optJSONArray("keys")?.let { a -> (0 until a.length()).map { a.optString(it) }.toSet() }.orEmpty(),
        hidden = list("hidden_apps")?.filter(PACKAGE::matches), appKeys = list("app_keys"), wallpaperImages = list("wallpaper_images"),
        aspects = list("aspects")?.filter { it.matches(Regex("[a-z_]{1,24}")) }.orEmpty())
}

/** A launcher setup saved on the phone ([file] under the app's files), to put on this TV or another. */
data class LauncherCopy(val name: String, val savedAt: Long, val file: String)

/** settings.json to write: [values] by key, a null removing the choice so the theme decides again. */
fun launcherSettingsJson(values: Map<String, Any?>): String = JSONObject().apply {
    for ((k, v) in values) put(k, v ?: JSONObject.NULL)
}.toString()

/** [config] (the theme's config.json, or anything unreadable as none) with [dock] as its dock_apps. */
fun themeWithDock(config: String?, dock: List<String>): String = themeWith(config, mapOf("dock_apps" to dock.filter(PACKAGE::matches).distinct()))

/** [config] with [values] set: a list as a JSON array, a null removing the key so the launcher's default is back. */
fun themeWith(config: String?, values: Map<String, Any?>): String {
    val json = try {
        config?.trim()?.takeIf { it.startsWith("{") }?.let(::JSONObject) ?: JSONObject()
    } catch (_: JSONException) {
        JSONObject()
    }
    for ((k, v) in values) {
        when (v) {
            null -> json.remove(k)
            is List<*> -> json.put(k, JSONArray(v))
            else -> json.put(k, v)
        }
    }
    return json.toString(2)
}

/** The theme keys this app may set, and the kind of value each takes. Anything else stays the theme's own. */
val THEME_KEYS = setOf(
    "dock_apps", "hidden_apps", "app_keys", "always_show_names", "show_greeting", "date_below_clock", "dock_glass",
    "dock_band", "home_idle_clock_minutes", "ambient_glow", "app_glow", "clock_glow", "show_network_pill", "show_inputs_pill",
    "show_library_pill", "vpn_pill", "icon_only_buttons", "wallpaper", "wallpaper_rotation_minutes", "wallpaper_dim",
    "wallpaper_order",
)

/** The remote's colour buttons, as app_keys names them, in the order the remote has them. */
val COLOUR_KEYS = listOf("KEYCODE_PROG_RED", "KEYCODE_PROG_GREEN", "KEYCODE_PROG_YELLOW", "KEYCODE_PROG_BLUE")

/** [keys] (app_keys entries) with [button] opening [pkg], or nothing of this app's when [pkg] is null; others kept. */
fun appKeysWith(keys: List<String>, button: String, pkg: String?): List<String> =
    keys.filterNot { it.substringBefore(':').trim() == button } + listOfNotNull(pkg?.takeIf(PACKAGE::matches)?.let { "$button:$it" })

/** The app [button] opens in [keys], or null when the TV's own action stays. */
fun appKeyFor(keys: List<String>, button: String): String? =
    keys.lastOrNull { it.substringBefore(':').trim() == button }?.substringAfter(':')?.trim()?.takeIf(PACKAGE::matches)
