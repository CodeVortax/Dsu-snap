package com.dsu.snap.compat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProfileReaderTest {

    @Test
    fun unrootedLockedBootloaderReportsLockedWithoutSpoof() {
        val reader = readerWith(
            props = mapOf(
                "ro.boot.flash.locked" to "1",
                "ro.boot.verifiedbootstate" to "green",
            ),
            isRoot = false,
        )
        val state = reader.readBootloaderState(isRoot = false)
        assertEquals(true, state.locked)
        assertFalse(state.spoofed)
    }

    @Test
    fun rootedWithSpoofedLockedPropsMarksSpoofedAndNotLocked() {
        val reader = readerWith(
            props = mapOf(
                "ro.boot.flash.locked" to "1",
                "ro.boot.verifiedbootstate" to "green",
            ),
            isRoot = true,
        )
        val state = reader.readBootloaderState(isRoot = true)
        assertEquals(false, state.locked)
        assertTrue(state.spoofed)
    }

    @Test
    fun unlockedVbmetaOverridesLockedFlashProp() {
        val reader = readerWith(
            props = mapOf(
                "ro.boot.flash.locked" to "1",
                "ro.boot.vbmeta.device_state" to "unlocked",
            ),
            isRoot = true,
        )
        val state = reader.readBootloaderState(isRoot = true)
        assertEquals(false, state.locked)
        assertFalse(state.spoofed)
    }

    @Test
    fun readsCrossVersionSupportFromLinkerConfigFallback() {
        val reader = readerWith(
            files = mapOf(
                "/linkerconfig/ld.config.txt" to """
                    [system]
                    namespace.default.isolated = true
                    [vendor]
                    namespace.default.isolated = true
                """.trimIndent(),
            ),
            isRoot = true,
        )
        assertEquals(true, reader.readCrossVersionSupport(isRoot = true))

        val emptyReader = readerWith(files = emptyMap(), isRoot = false)
        assertNull(emptyReader.readCrossVersionSupport(isRoot = false))
    }

    private fun readerWith(
        props: Map<String, String> = emptyMap(),
        files: Map<String, String> = emptyMap(),
        isRoot: Boolean = false,
    ): DeviceProfileReader {
        return DeviceProfileReader(
            propReader = { key, _ -> props[key] },
            fileTextReader = { path, _ -> files[path] },
            rootChecker = { isRoot },
        )
    }
}
