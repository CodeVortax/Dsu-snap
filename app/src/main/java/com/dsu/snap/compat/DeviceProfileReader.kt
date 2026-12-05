package com.dsu.snap.compat

import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemProperties
import com.topjohnwu.superuser.Shell
import java.io.File
import com.dsu.snap.util.DevicePropUtils

/**
 * Collects the device-side half of the compatibility decision. Every value is
 * best-effort: an unreadable property becomes null instead of a guessed value.
 */
class DeviceProfileReader internal constructor(
    private val propReader: (key: String, allowRootFallback: Boolean) -> String?,
    private val fileTextReader: (path: String, isRoot: Boolean) -> String?,
    private val rootChecker: () -> Boolean,
) {

    constructor() : this(
        propReader = { key, allowRootFallback -> readSystemProperty(key, allowRootFallback) },
        fileTextReader = { path, isRoot -> readFileText(path, isRoot) },
        rootChecker = {
            try {
                Shell.getShell().isRoot
            } catch (_: Throwable) {
                false
            }
        },
    )

    fun read(): DeviceProfile {
        val statFs = runCatching {
            StatFs(Environment.getDataDirectory().absolutePath)
        }.getOrNull()
        val totalData = statFs?.let { it.blockCountLong * it.blockSizeLong } ?: 0L
        val freeData = statFs?.let { it.availableBlocksLong * it.blockSizeLong } ?: -1L
        val dynamic = readBooleanProperty("ro.boot.dynamic_partitions")
        val retrofit = readBooleanProperty("ro.boot.dynamic_partitions_retrofit")
        val isRoot = rootChecker()
        val bootloader = readBootloaderState(isRoot)

        return DeviceProfile(
            sdk = Build.VERSION.SDK_INT,
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            model = Build.MODEL.orEmpty().trim(),
            manufacturer = Build.MANUFACTURER.orEmpty().trim(),
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            trebleEnabled = readBooleanProperty("ro.treble.enabled"),
            crossVersionSupported = readCrossVersionSupport(isRoot),
            firstApiLevel = readIntProperty("ro.product.first_api_level")
                ?: readIntProperty("ro.board.first_api_level")
                ?: readIntProperty("ro.vendor.build.version.sdk"),
            vndkVersion = readProperty("ro.vndk.version") ?: readProperty("ro.vndk.lite"),
            dynamicPartitions = when {
                dynamic == true || retrofit == true -> true
                dynamic == false -> false
                else -> null
            },
            bootloaderLocked = bootloader.locked,
            bootloaderSpoofed = bootloader.spoofed,
            freeDataBytes = freeData,
            totalDataBytes = totalData,
            gsidMinAllocFraction = DevicePropUtils.getGsidBinaryAllowedPerc(),
            dsuInstalled = DevicePropUtils.isGsiInstalled(),
            dsuRunning = DevicePropUtils.isGsiRunning(),
            securityPatch = Build.VERSION.SECURITY_PATCH.takeIf { it.isNotBlank() },
        )
    }

    /**
     * Official cross-version test from developer.android.com/topic/generic-system-image:
     * the [vendor] section of the version identifier configuration must isolate
     * namespace.default. On Android 11+ or restricted SELinux contexts, falls back to
     * /linkerconfig/ld.config.txt and root read when available.
     */
    internal fun readCrossVersionSupport(isRoot: Boolean): Boolean? {
        for (path in listOf(LD_CONFIG_PATH, LINKERCONFIG_LD_PATH)) {
            val content = fileTextReader(path, isRoot) ?: continue
            parseVendorNamespaceIsolated(content)?.let { return it }
        }
        return null
    }

    private fun parseVendorNamespaceIsolated(content: String): Boolean? {
        var inVendorSection = false
        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.startsWith("[")) {
                inVendorSection = line == "[vendor]"
                return@forEach
            }
            if (inVendorSection && line.substringBefore('=').trim() == NAMESPACE_ISOLATED_KEY) {
                val value = line.substringAfter('=', "").trim()
                if (value.equals("true", ignoreCase = true)) return true
                if (value.equals("false", ignoreCase = true)) return false
            }
        }
        return null
    }

    internal data class BootloaderState(
        val locked: Boolean?,
        val spoofed: Boolean,
    )

    internal fun readBootloaderState(isRoot: Boolean): BootloaderState {
        val flashLocked = readProperty("ro.boot.flash.locked", allowRootFallback = isRoot)
        val vbmetaState = readProperty("ro.boot.vbmeta.device_state", allowRootFallback = isRoot)?.lowercase()
        val verifiedState = readProperty("ro.boot.verifiedbootstate", allowRootFallback = isRoot)?.lowercase()
        val lockState = readProperty("ro.boot.lock_state", allowRootFallback = isRoot)?.lowercase()
        val secureBootLock = readProperty("ro.secureboot.lockstate", allowRootFallback = isRoot)?.lowercase()

        val hasUnlockedSignal = flashLocked == "0" ||
            vbmetaState == "unlocked" ||
            verifiedState in UNLOCKED_VERIFIED_STATES ||
            lockState == "unlocked" ||
            secureBootLock == "unlocked"
        if (hasUnlockedSignal) {
            return BootloaderState(locked = false, spoofed = false)
        }

        val hasLockedSignal = flashLocked == "1" ||
            vbmetaState == "locked" ||
            verifiedState == "green" ||
            lockState == "locked" ||
            secureBootLock == "locked"
        if (hasLockedSignal) {
            // Root shells cannot run on an unmodified locked stock verified-boot setup;
            // Magisk/KernelSU/Play Integrity modules commonly resetprop these to locked/green.
            return if (isRoot) {
                BootloaderState(locked = false, spoofed = true)
            } else {
                BootloaderState(locked = true, spoofed = false)
            }
        }

        return BootloaderState(
            locked = if (isRoot) false else null,
            spoofed = false,
        )
    }

    private fun readBooleanProperty(key: String): Boolean? {
        return readProperty(key)?.toBooleanStrictOrNull()
    }

    private fun readIntProperty(key: String): Int? {
        return readProperty(key)?.toIntOrNull()?.takeIf { it > 0 }
    }

    private fun readProperty(key: String, allowRootFallback: Boolean = false): String? {
        return propReader(key, allowRootFallback)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private companion object {
        const val LD_CONFIG_PATH = "/system/etc/ld.config.version_identifier.txt"
        const val LINKERCONFIG_LD_PATH = "/linkerconfig/ld.config.txt"
        const val NAMESPACE_ISOLATED_KEY = "namespace.default.isolated"
        val UNLOCKED_VERIFIED_STATES = setOf("orange", "yellow", "red")
    }
}

private fun readSystemProperty(key: String, allowRootFallback: Boolean): String? {
    val direct = runCatching { SystemProperties.get(key) }
        .getOrNull()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
    if (direct != null || !allowRootFallback) return direct
    return runCatching {
        val result = Shell.cmd("getprop \"$key\"").exec()
        if (result.isSuccess) {
            result.out.joinToString("\n").trim().takeIf { it.isNotEmpty() }
        } else {
            null
        }
    }.getOrNull()
}

private fun readFileText(path: String, isRoot: Boolean): String? {
    val file = File(path)
    if (file.isFile && file.canRead()) {
        runCatching { return file.readText(Charsets.UTF_8) }
    }
    if (!isRoot) return null
    return runCatching {
        val result = Shell.cmd("cat \"$path\"").exec()
        if (result.isSuccess && result.out.isNotEmpty()) {
            result.out.joinToString("\n")
        } else {
            null
        }
    }.getOrNull()
}
