package com.shibmagit.origintoggle.core.catalog

import com.shibmagit.origintoggle.core.model.ClockLayoutPreset
import com.shibmagit.origintoggle.core.model.ClockStudioConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

data class JsonPatchResult(
    val patchedJson: String,
    val previousGlass: Int,
    val nextGlass: Int,
    val diffPreview: String
)

/**
 * Safely reads and patches OriginOS's lock_screen_theme_id_os JSON without touching
 * wallpaper_apply_info_lock or front_type so AI Depth Effect stays preserved.
 */
object JsonPatcher {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun formatArgbHex(opacityPercent: Int, rgbHex: String): String {
        val clamped = opacityPercent.coerceIn(10, 100)
        val alpha = ((clamped / 100f) * 255f).roundToInt().coerceIn(0, 255)
        val cleanRgb = rgbHex.removePrefix("#").takeLast(6).lowercase()
        require(cleanRgb.length == 6 && cleanRgb.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Invalid RGB hex: $rgbHex"
        }
        return "#" + alpha.toString(16).padStart(2, '0') + cleanRgb
    }

    fun extractGlassValue(rawJson: String?): Int? {
        if (rawJson.isNullOrBlank() || rawJson == "null") return null
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val timeView = root["time_view"]?.jsonObject
            timeView?.get("glass")?.jsonPrimitive?.intOrNull
                ?: root["glass"]?.jsonPrimitive?.intOrNull
        }.getOrNull()
    }

    fun extractStyleId(rawJson: String?): String? {
        if (rawJson.isNullOrBlank() || rawJson == "null") return null
        return runCatching {
            json.parseToJsonElement(rawJson).jsonObject["time_view"]
                ?.jsonObject?.get("style_id")?.jsonPrimitive?.content
        }.getOrNull()
    }

    fun patchGlass(rawJson: String?, enable: Boolean): Result<JsonPatchResult> {
        if (rawJson.isNullOrBlank() || rawJson == "null") {
            return Result.failure(IllegalStateException("lock_screen_theme_id_os is empty or unset"))
        }
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val nextGlass = if (enable) 1 else 0
            val timeView = root["time_view"]?.jsonObject

            val (previousGlass, updatedRoot) = if (timeView != null && timeView.containsKey("glass")) {
                val prev = timeView["glass"]!!.jsonPrimitive.intOrNull
                    ?: error("time_view.glass is not an integer")
                val newTimeView = JsonObject(timeView + ("glass" to JsonPrimitive(nextGlass)))
                prev to JsonObject(root + ("time_view" to newTimeView))
            } else if (root.containsKey("glass")) {
                val prev = root["glass"]!!.jsonPrimitive.intOrNull
                    ?: error("glass is not an integer")
                prev to JsonObject(root + ("glass" to JsonPrimitive(nextGlass)))
            } else {
                error("No 'glass' field found inside lock_screen_theme_id_os")
            }

            JsonPatchResult(
                patchedJson = updatedRoot.toString(),
                previousGlass = previousGlass,
                nextGlass = nextGlass,
                diffPreview = "time_view.glass: $previousGlass -> $nextGlass"
            )
        }
    }

    /**
     * Applies a verified Lock Screen Liquid-Glass Clock preset onto existing JSON
     * (or falls back to a clean OriginOS 6 v3 template if null). Preserves existing
     * front_type, shortcuts, and info_widget so AI Depth Effect is not overwritten.
     */
    fun applyClockStudioConfig(rawJson: String?, config: ClockStudioConfig): Result<String> {
        return runCatching {
            val baseJson = if (rawJson.isNullOrBlank() || rawJson == "null") {
                """{"info_widget":{"countdown":{"currentTime":0,"countdown_lunar_flag":false},"info_type":"com.vivo.systemuiplugin/none","slogan":""},"shortcut":{"left_tool":"phone","right_tool":"camera"},"style_id":22,"time_view":{"clock_font":{"font_id":"7","font_path":"/system/fonts/vivoSansClockHASerifVF.ttf","font_weight":600},"front_type":0,"glass":0,"location":{"align":2,"col_count":4,"row_count":4,"start_col":0,"start_row":0},"main_color":{"progress":0,"type_id":-1},"style_id":"s7-4x4","sub_color":{"progress":0,"type_id":-1},"unfold_location":{"align":2,"col_count":4,"row_count":4,"start_col":2,"start_row":0},"version":"3"},"version":3}"""
            } else {
                rawJson
            }
            val root = json.parseToJsonElement(baseJson).jsonObject
            val tv = root["time_view"]?.jsonObject ?: error("Missing time_view inside lock_screen_theme_id_os")
            val layout: ClockLayoutPreset = config.layout
            val mainArgb = formatArgbHex(config.opacityPercent, config.mainColorHex)
            val subArgb = formatArgbHex(config.opacityPercent, config.subColorHex)

            val updatedFont = JsonObject(
                mapOf(
                    "font_id" to JsonPrimitive(layout.fontId),
                    "font_path" to JsonPrimitive(layout.fontPath),
                    "font_weight" to JsonPrimitive(600)
                )
            )
            val updatedLocation = JsonObject(
                mapOf(
                    "align" to JsonPrimitive(layout.align),
                    "col_count" to JsonPrimitive(layout.colCount),
                    "row_count" to JsonPrimitive(layout.rowCount),
                    "start_col" to JsonPrimitive(0),
                    "start_row" to JsonPrimitive(0)
                )
            )
            val updatedUnfoldLocation = JsonObject(
                mapOf(
                    "align" to JsonPrimitive(layout.align),
                    "col_count" to JsonPrimitive(layout.colCount),
                    "row_count" to JsonPrimitive(layout.rowCount),
                    "start_col" to JsonPrimitive(layout.unfoldStartCol),
                    "start_row" to JsonPrimitive(0)
                )
            )
            val mainColor = JsonObject(
                mapOf(
                    "progress" to JsonPrimitive(0),
                    "fixed_color" to JsonPrimitive(mainArgb),
                    "type_id" to JsonPrimitive(-4)
                )
            )
            val subColor = JsonObject(
                mapOf(
                    "progress" to JsonPrimitive(0),
                    "fixed_color" to JsonPrimitive(subArgb),
                    "type_id" to JsonPrimitive(-4)
                )
            )

            // Explicitly keep existing front_type and all other keys intact!
            val newTimeView = JsonObject(
                tv + mapOf(
                    "clock_font" to updatedFont,
                    "location" to updatedLocation,
                    "unfold_location" to updatedUnfoldLocation,
                    "main_color" to mainColor,
                    "sub_color" to subColor,
                    "style_id" to JsonPrimitive(layout.styleId)
                )
            )
            JsonObject(root + ("time_view" to newTimeView)).toString()
        }
    }
}
