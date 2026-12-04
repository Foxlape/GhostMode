package com.ghostmode.app.data

import android.os.Build
import java.util.Locale

/**
 * Selects the safest built-in preset using public Android build identifiers only.
 *
 * Detection is read-only: it does not inspect SIM data, request privileges, or execute commands.
 * Conflicting device identifiers are scored by source reliability; an ambiguous result falls back
 * to Universal rather than guessing an OEM-specific preset.
 */
object BuiltInPresetDetector {

    data class DeviceProfile(
        val manufacturer: String = "",
        val brand: String = "",
        val model: String = "",
        val device: String = "",
        val product: String = "",
        val display: String = "",
        val fingerprint: String = "",
        val sdkInt: Int,
        val androidRelease: String = ""
    )

    private data class Signal(
        val presetId: String,
        val value: String,
        val weight: Int
    )

    fun detectCurrentDevice(): String = detect(
        DeviceProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            product = Build.PRODUCT.orEmpty(),
            display = Build.DISPLAY.orEmpty(),
            fingerprint = Build.FINGERPRINT.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            androidRelease = Build.VERSION.RELEASE.orEmpty()
        )
    )

    fun detect(profile: DeviceProfile): String {
        val manufacturer = profile.manufacturer.normalized()
        val brand = profile.brand.normalized()
        val model = profile.model.normalized()
        val device = profile.device.normalized()
        val product = profile.product.normalized()
        val display = profile.display.normalized()
        val fingerprint = profile.fingerprint.normalized()
        val identity = listOf(manufacturer, brand, model, device, product, display, fingerprint)
            .filter(String::isNotBlank)
            .joinToString(" ")

        val signals = listOf(
            Signal(BuiltInPresets.ID_SAMSUNG_ONE_UI, "samsung", 100),
            Signal(BuiltInPresets.ID_XIAOMI_HYPEROS, "xiaomi", 100),
            Signal(BuiltInPresets.ID_XIAOMI_HYPEROS, "redmi", 100),
            Signal(BuiltInPresets.ID_XIAOMI_HYPEROS, "poco", 100),
            Signal(BuiltInPresets.ID_ONEPLUS, "oneplus", 100),
            Signal(BuiltInPresets.ID_ORIGINOS, "vivo", 100),
            Signal(BuiltInPresets.ID_ORIGINOS, "iqoo", 100),
            Signal(BuiltInPresets.ID_STOCK_PIXEL, "google", 100),
            Signal(BuiltInPresets.ID_STOCK_PIXEL, "motorola", 100),
            Signal(BuiltInPresets.ID_STOCK_PIXEL, "nothing", 100),
            // OPPO and realme share ColorOS-derived software with OnePlus, but only
            // select that preset when the ROM itself confirms the family.
            Signal(BuiltInPresets.ID_ONEPLUS, "coloros", 85),
            Signal(BuiltInPresets.ID_ONEPLUS, "realme ui", 85),
            Signal(BuiltInPresets.ID_ONEPLUS, "oxygenos", 85),
            Signal(BuiltInPresets.ID_ONEPLUS, "oxygen os", 85),
            Signal(BuiltInPresets.ID_ORIGINOS, "originos", 85),
            Signal(BuiltInPresets.ID_ORIGINOS, "funtouch", 85),
            Signal(BuiltInPresets.ID_XIAOMI_HYPEROS, "hyperos", 85),
            Signal(BuiltInPresets.ID_XIAOMI_HYPEROS, "miui", 85),
            Signal(BuiltInPresets.ID_SAMSUNG_ONE_UI, "one ui", 85),
            Signal(BuiltInPresets.ID_SAMSUNG_ONE_UI, "oneui", 85),
            Signal(BuiltInPresets.ID_STOCK_PIXEL, "pixel", 75),
            Signal(BuiltInPresets.ID_STOCK_PIXEL, "aosp", 60),
            Signal(BuiltInPresets.ID_STOCK_PIXEL, "stock android", 60)
        )

        val scores = mutableMapOf<String, Int>()
        signals.forEach { signal ->
            val weight = when {
                signal.value in manufacturer || signal.value in brand -> signal.weight
                signal.value in display -> signal.weight - 10
                signal.value in fingerprint -> signal.weight - 15
                signal.value in model || signal.value in device || signal.value in product -> signal.weight - 30
                signal.value in identity -> signal.weight - 40
                else -> 0
            }
            if (weight > 0) {
                scores[signal.presetId] = maxOf(scores[signal.presetId] ?: 0, weight)
            }
        }

        // A manufacturer/ROM conflict is resolved by the strongest independent signal.
        // Equal scores are deliberately treated as ambiguous.
        val ranked = scores.entries.sortedByDescending { it.value }
        val best = ranked.firstOrNull()
        val second = ranked.getOrNull(1)
        if (best != null && (second == null || best.value > second.value)) return best.key

        // Preserve the Android 9–11 compatibility preset only when no OEM family was identified.
        return if (profile.sdkInt in 28..30) BuiltInPresets.ID_LEGACY else BuiltInPresets.DEFAULT_ID
    }

    /** Human-readable Android release derived from SDK_INT, with the reported release as fallback. */
    fun androidVersionName(sdkInt: Int, reportedRelease: String = ""): String =
        SDK_RELEASES[sdkInt] ?: reportedRelease.trim().takeIf(String::isNotEmpty) ?: "Unknown"

    private fun String.normalized(): String = lowercase(Locale.ROOT).trim()

    private val SDK_RELEASES = mapOf(
        26 to "Android 8.0",
        27 to "Android 8.1",
        28 to "Android 9",
        29 to "Android 10",
        30 to "Android 11",
        31 to "Android 12",
        32 to "Android 12L",
        33 to "Android 13",
        34 to "Android 14",
        35 to "Android 15",
        36 to "Android 16"
    )
}
