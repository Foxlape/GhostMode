package com.ghostmode.app.data

import android.os.Build
import java.util.Locale

/**
 * Selects the most appropriate built-in preset from public Android build identifiers.
 *
 * Detection is deliberately read-only: it does not inspect SIM data, request privileges,
 * or execute any Ghost Mode shell commands.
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
        val sdkInt: Int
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
            sdkInt = Build.VERSION.SDK_INT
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

        // Prefer OEM-specific presets before the generic stock/legacy fallbacks.
        return when {
            manufacturer.contains("samsung") ||
                brand.contains("samsung") ||
                identity.containsAny("one ui", "oneui", "galaxy") ->
                BuiltInPresets.ID_SAMSUNG_ONE_UI

            identity.containsAny("xiaomi", "redmi", "poco", "hyperos", "miui") ->
                BuiltInPresets.ID_XIAOMI_HYPEROS

            identity.containsAny("oneplus", "oxygenos", "oxygen os") ->
                BuiltInPresets.ID_ONEPLUS

            identity.containsAny("vivo", "iqoo", "originos", "funtouch") ->
                BuiltInPresets.ID_ORIGINOS

            manufacturer.contains("google") ||
                brand.contains("google") ||
                identity.containsAny("google pixel", "pixel", "motorola", "motorola mobility", "nothing") ||
                identity.containsAny("aosp", "stock android") ->
                BuiltInPresets.ID_STOCK_PIXEL

            // The legacy preset is intended for Android 9–11 devices without a better OEM match.
            profile.sdkInt in 28..30 ->
                BuiltInPresets.ID_LEGACY

            else -> BuiltInPresets.DEFAULT_ID
        }
    }

    private fun String.normalized(): String = lowercase(Locale.ROOT).trim()

    private fun String.containsAny(vararg values: String): Boolean =
        values.any { contains(it) }
}
