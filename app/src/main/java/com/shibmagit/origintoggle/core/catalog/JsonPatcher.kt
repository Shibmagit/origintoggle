package com.shibmagit.origintoggle.core.catalog

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class JsonPatchResult(
    val patchedJson: String,
    val previousGlass: Int,
    val nextGlass: Int,
    val diffPreview: String
)

/**
 * Safely reads and patches only time_view.glass (or top-level glass) inside
 * OriginOS's lock_screen_theme_id_os JSON without disturbing fonts, colors, or layout.
 */
object JsonPatcher {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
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

            val patched = updatedRoot.toString()
            JsonPatchResult(
                patchedJson = patched,
                previousGlass = previousGlass,
                nextGlass = nextGlass,
                diffPreview = "time_view.glass: $previousGlass -> $nextGlass"
            )
        }
    }
}
