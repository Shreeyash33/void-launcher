package com.ark.voidlauncher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppListAppearanceCodecTest {
    @Test
    fun roundTripsColorAndDense() {
        val original = mapOf(
            12L to AppListAppearance(colorHex = "#FF112233", dense = true),
            7L to AppListAppearance(colorHex = null, dense = false),
        )
        val decoded = AppListAppearanceCodec.decode(AppListAppearanceCodec.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun blankAndInvalidInputsDecodeEmpty() {
        assertTrue(AppListAppearanceCodec.decode(null).isEmpty())
        assertTrue(AppListAppearanceCodec.decode("").isEmpty())
        assertTrue(AppListAppearanceCodec.decode("not json").isEmpty())
        assertTrue(AppListAppearanceCodec.decode("{\"version\":2,\"entries\":{}}").isEmpty())
    }

    @Test
    fun skipsBadIdsRowsAndColors() {
        val json = """
            {
              "version": 1,
              "entries": {
                "not-a-number": {"dense": true},
                "5": "not a row",
                "9": {"colorHex": "   ", "dense": true}
              }
            }
        """.trimIndent()
        val decoded = AppListAppearanceCodec.decode(json)
        assertEquals(mapOf(9L to AppListAppearance(colorHex = null, dense = true)), decoded)
    }
}