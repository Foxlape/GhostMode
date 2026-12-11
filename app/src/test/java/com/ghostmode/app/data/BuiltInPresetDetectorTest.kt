package com.ghostmode.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BuiltInPresetDetectorTest {

    private fun detect(
        manufacturer: String = "",
        brand: String = "",
        display: String = "",
        fingerprint: String = "",
        sdkInt: Int = 35
    ): String = BuiltInPresetDetector.detect(
        BuiltInPresetDetector.DeviceProfile(
            manufacturer = manufacturer,
            brand = brand,
            display = display,
            fingerprint = fingerprint,
            sdkInt = sdkInt
        )
    )

    @Test
    fun forgottenBrandEntriesAreAvailableAsConservativeUniversalAliases() {
        val expectedIds = listOf(
            BuiltInPresets.ID_OPPO_COLOROS,
            BuiltInPresets.ID_REALME_UI,
            BuiltInPresets.ID_ASUS_ZENUI,
            BuiltInPresets.ID_SONY_XPERIA,
            BuiltInPresets.ID_HUAWEI_EMUI,
            BuiltInPresets.ID_HONOR_MAGICOS,
            BuiltInPresets.ID_ZTE_NUBIA
        )
        val universal = BuiltInPresets.ALL.first { it.id == BuiltInPresets.DEFAULT_ID }
        expectedIds.forEach { id ->
            val preset = BuiltInPresets.ALL.first { it.id == id }
            assertEquals(universal.onCommands, preset.onCommands)
            assertEquals(universal.offCommands, preset.offCommands)
            assertEquals(universal.networkMaskCaptureCommand, preset.networkMaskCaptureCommand)
        }
    }

    @Test
    fun samsungUsesOneUiPreset() {
        assertEquals(
            BuiltInPresets.ID_SAMSUNG_ONE_UI,
            detect(manufacturer = "samsung", display = "One UI 7.0")
        )
    }

    @Test
    fun xiaomiHyperOsAndRedmiUseXiaomiPreset() {
        assertEquals(
            BuiltInPresets.ID_XIAOMI_HYPEROS,
            detect(manufacturer = "Xiaomi", display = "OS2.0 HyperOS")
        )
        assertEquals(
            BuiltInPresets.ID_XIAOMI_HYPEROS,
            detect(brand = "Redmi")
        )
        assertEquals(
            BuiltInPresets.ID_XIAOMI_HYPEROS,
            detect(brand = "POCO")
        )
    }

    @Test
    fun onePlusOxygenOsUsesOnePlusPreset() {
        assertEquals(
            BuiltInPresets.ID_ONEPLUS,
            detect(manufacturer = "OnePlus", display = "OxygenOS 15")
        )
    }

    @Test
    fun additionalOemsSelectTheirOwnConservativeCompatibilityPresets() {
        val expected = mapOf(
            "OPPO" to BuiltInPresets.ID_OPPO_COLOROS,
            "realme" to BuiltInPresets.ID_REALME_UI,
            "ASUS" to BuiltInPresets.ID_ASUS_ZENUI,
            "Sony" to BuiltInPresets.ID_SONY_XPERIA,
            "Huawei" to BuiltInPresets.ID_HUAWEI_EMUI,
            "HONOR" to BuiltInPresets.ID_HONOR_MAGICOS,
            "ZTE" to BuiltInPresets.ID_ZTE_NUBIA,
            "nubia" to BuiltInPresets.ID_ZTE_NUBIA,
            "RedMagic" to BuiltInPresets.ID_ZTE_NUBIA
        )
        expected.forEach { (manufacturer, presetId) ->
            assertEquals(manufacturer, presetId, detect(manufacturer = manufacturer, sdkInt = 35))
        }
        listOf("Lenovo", "TECNO", "Infinix", "Meizu").forEach { oem ->
            assertEquals(oem, BuiltInPresets.ID_UNIVERSAL, detect(manufacturer = oem, sdkInt = 35))
        }
    }

    @Test
    fun additionalRomNamesSelectOnlyTheirMatchingCompatibilityPreset() {
        assertEquals(BuiltInPresets.ID_OPPO_COLOROS, detect(display = "ColorOS 15"))
        assertEquals(BuiltInPresets.ID_REALME_UI, detect(display = "realme UI 6"))
        assertEquals(BuiltInPresets.ID_ASUS_ZENUI, detect(display = "ZenUI 10"))
        assertEquals(BuiltInPresets.ID_SONY_XPERIA, detect(display = "Xperia 1"))
        assertEquals(BuiltInPresets.ID_HUAWEI_EMUI, detect(display = "EMUI 14"))
        assertEquals(BuiltInPresets.ID_HONOR_MAGICOS, detect(display = "MagicOS 9"))
        assertEquals(BuiltInPresets.ID_ZTE_NUBIA, detect(display = "MyOS 14"))
    }

    @Test
    fun vivoAndIqooUseOriginOsPreset() {
        assertEquals(
            BuiltInPresets.ID_ORIGINOS,
            detect(manufacturer = "vivo", display = "Funtouch OS")
        )
        assertEquals(
            BuiltInPresets.ID_ORIGINOS,
            detect(brand = "iQOO")
        )
    }

    @Test
    fun stockAndroidBrandsUseStockPreset() {
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(brand = "Google"))
        // The maker alone is enough: Build.MODEL can be just a code such as GB7N6.
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(manufacturer = "Google"))
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(manufacturer = "motorola"))
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(brand = "Nothing"))
    }

    @Test
    fun osNameCanIdentifyPresetWhenManufacturerIsGeneric() {
        assertEquals(
            BuiltInPresets.ID_XIAOMI_HYPEROS,
            detect(manufacturer = "unknown", display = "HyperOS 2.0")
        )
        assertEquals(
            BuiltInPresets.ID_ONEPLUS,
            detect(manufacturer = "unknown", fingerprint = "OnePlus/CPH/oxygenos:user/release")
        )
    }

    @Test
    fun substringMatchesDoNotIdentifyUnrelatedOemsAsPixel() {
        assertEquals(
            BuiltInPresets.ID_UNIVERSAL,
            detect(manufacturer = "Acme", display = "PixelExperience")
        )
        assertEquals(
            BuiltInPresets.ID_UNIVERSAL,
            detect(manufacturer = "Acme", display = "Nothing special")
        )
        assertEquals(
            BuiltInPresets.ID_UNIVERSAL,
            detect(manufacturer = "Acme", fingerprint = "acme/device/pixelexperience:user/release")
        )
    }

    @Test
    fun manufacturerSignalOutranksConflictingRomName() {
        assertEquals(
            BuiltInPresets.ID_SAMSUNG_ONE_UI,
            detect(manufacturer = "Samsung", display = "ColorOS 15")
        )
    }

    @Test
    fun equallyStrongRomSignalsFallBackToUniversal() {
        assertEquals(
            BuiltInPresets.ID_UNIVERSAL,
            detect(manufacturer = "Acme", display = "One UI OxygenOS")
        )
    }

    @Test
    fun androidNineToElevenUsesLegacyPreset() {
        assertEquals(BuiltInPresets.ID_LEGACY, detect(manufacturer = "Acme", sdkInt = 30))
        assertEquals(BuiltInPresets.ID_LEGACY, detect(manufacturer = "Acme", sdkInt = 28))
        // The other presets need the telephony commands of Android 12, whatever the brand.
        assertEquals(BuiltInPresets.ID_LEGACY, detect(manufacturer = "samsung", display = "One UI 3.1", sdkInt = 30))
        assertEquals(BuiltInPresets.ID_LEGACY, detect(brand = "Redmi", sdkInt = 29))
    }

    @Test
    fun unsupportedOrUnknownDeviceFallsBackToUniversal() {
        assertEquals(BuiltInPresets.ID_UNIVERSAL, detect(manufacturer = "Acme", sdkInt = 35))
        assertEquals(BuiltInPresets.ID_UNIVERSAL, detect(manufacturer = "Acme", sdkInt = 27))
        assertEquals(BuiltInPresets.ID_UNIVERSAL, detect())
    }
}
