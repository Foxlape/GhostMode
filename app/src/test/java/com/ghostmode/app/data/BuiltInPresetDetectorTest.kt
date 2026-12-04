package com.ghostmode.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BuiltInPresetDetectorTest {

    private fun detect(
        manufacturer: String = "",
        brand: String = "",
        model: String = "",
        device: String = "",
        product: String = "",
        display: String = "",
        fingerprint: String = "",
        sdkInt: Int = 35
    ): String = BuiltInPresetDetector.detect(
        BuiltInPresetDetector.DeviceProfile(
            manufacturer = manufacturer,
            brand = brand,
            model = model,
            device = device,
            product = product,
            display = display,
            fingerprint = fingerprint,
            sdkInt = sdkInt
        )
    )

    @Test
    fun samsungUsesOneUiPreset() {
        assertEquals(
            BuiltInPresets.ID_SAMSUNG_ONE_UI,
            detect(manufacturer = "samsung", model = "SM-S928B", display = "One UI 7.0")
        )
    }

    @Test
    fun xiaomiHyperOsAndRedmiUseXiaomiPreset() {
        assertEquals(
            BuiltInPresets.ID_XIAOMI_HYPEROS,
            detect(manufacturer = "Xiaomi", model = "2312DRA50G", display = "OS2.0 HyperOS")
        )
        assertEquals(
            BuiltInPresets.ID_XIAOMI_HYPEROS,
            detect(brand = "Redmi", model = "Note 13 Pro")
        )
        assertEquals(
            BuiltInPresets.ID_XIAOMI_HYPEROS,
            detect(brand = "POCO", model = "F6")
        )
    }

    @Test
    fun onePlusOxygenOsUsesOnePlusPreset() {
        assertEquals(
            BuiltInPresets.ID_ONEPLUS,
            detect(manufacturer = "OnePlus", model = "CPH2647", display = "OxygenOS 15")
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
            detect(manufacturer = "vivo", model = "V2405", display = "Funtouch OS")
        )
        assertEquals(
            BuiltInPresets.ID_ORIGINOS,
            detect(brand = "iQOO", model = "12")
        )
    }

    @Test
    fun stockAndroidBrandsUseStockPreset() {
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(brand = "Google", model = "Pixel 9"))
        // Some Pixels expose only a model code, not the word "Pixel", in Build.MODEL.
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(manufacturer = "Google", model = "GB7N6"))
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(manufacturer = "motorola", model = "edge 50"))
        assertEquals(BuiltInPresets.ID_STOCK_PIXEL, detect(brand = "Nothing", model = "Phone (2)"))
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
    fun androidVersionNameUsesSdkMappingAndReportedFallback() {
        assertEquals("Android 15", BuiltInPresetDetector.androidVersionName(35))
        assertEquals("Android 17", BuiltInPresetDetector.androidVersionName(37, " Android 17 "))
        assertEquals("Unknown", BuiltInPresetDetector.androidVersionName(37))
    }

    @Test
    fun unknownAndroidNineToElevenUsesLegacyPreset() {
        assertEquals(BuiltInPresets.ID_LEGACY, detect(manufacturer = "Acme", sdkInt = 30))
        assertEquals(BuiltInPresets.ID_LEGACY, detect(manufacturer = "Acme", sdkInt = 28))
    }

    @Test
    fun unsupportedOrUnknownDeviceFallsBackToUniversal() {
        assertEquals(BuiltInPresets.ID_UNIVERSAL, detect(manufacturer = "Acme", sdkInt = 35))
        assertEquals(BuiltInPresets.ID_UNIVERSAL, detect(manufacturer = "Acme", sdkInt = 27))
        assertEquals(BuiltInPresets.ID_UNIVERSAL, detect())
    }
}
