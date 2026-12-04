package com.ark.voidlauncher.domain

import org.json.JSONObject

/**
 * Pure, JVM-testable codec for the DataStore-only APP_LIST appearance overrides.
 *
 * The encoding is intentionally versioned so an unknown future shape decodes to
 * an empty map instead of throwing. Bad item ids, malformed rows and blank
 * colours are skipped; all other entries survive a round trip.
 */
object AppListAppearanceCodec {
    private const val VERSION = 1
    private const val KEY_VERSION = "version"
    private const val KEY_ENTRIES = "entries"
    private const val KEY_COLOR_HEX = "colorHex"
    private const val KEY_DENSE = "dense"

    fun encode(appearances: Map<Long, AppListAppearance>): String = runCatching {
        val entries = JSONObject()
        appearances.forEach { (itemId, appearance) ->
            val row = JSONObject()
            appearance.colorHex?.takeIf { it.isNotBlank() }?.let { row.put(KEY_COLOR_HEX, it) }
            row.put(KEY_DENSE, appearance.dense)
            entries.put(itemId.toString(), row)
        }
        JSONObject()
            .put(KEY_VERSION, VERSION)
            .put(KEY_ENTRIES, entries)
            .toString()
    }.getOrDefault("")

    fun decode(raw: String?): Map<Long, AppListAppearance> = runCatching {
        if (raw.isNullOrBlank()) return@runCatching emptyMap()
        val root = JSONObject(raw)
        if (root.optInt(KEY_VERSION, -1) != VERSION) return@runCatching emptyMap()
        val entries = root.optJSONObject(KEY_ENTRIES) ?: return@runCatching emptyMap()
        val decoded = LinkedHashMap<Long, AppListAppearance>()
        val keys = entries.keys()
        while (keys.hasNext()) {
            val key = keys.next() ?: continue
            val itemId = key.toLongOrNull() ?: continue
            val row = entries.opt(key) as? JSONObject ?: continue
            val colorHex = (row.opt(KEY_COLOR_HEX) as? String)?.takeIf { it.isNotBlank() }
            decoded[itemId] = AppListAppearance(
                colorHex = colorHex,
                dense = row.optBoolean(KEY_DENSE, false),
            )
        }
        decoded.toMap()
    }.getOrDefault(emptyMap())
}
