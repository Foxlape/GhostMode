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
    fun otherOemsUseSafeUniversalPresetUntilTheirRomHasDedicatedSupport() {
        listOf("ASUS", "Sony", "Huawei", "HONOR", "Lenovo", "TECNO", "Infinix", "ZTE", "Nubia", "Meizu")
            .forEach { oem ->
                assertEquals(oem, BuiltInPresets.ID_UNIVERSAL, detect(manufacturer = oem, sdkInt = 35))
            }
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
