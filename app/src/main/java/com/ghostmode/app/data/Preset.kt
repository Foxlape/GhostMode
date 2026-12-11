package com.ghostmode.app.data

import androidx.annotation.StringRes
import com.ghostmode.app.R
import com.ghostmode.app.domain.NetworkMask

/**
 * A pair of shell command lists that turn Ghost Mode on and off.
 *
 * Built-in presets carry string resources instead of literal texts so they follow the app
 * language; custom presets store user-entered [title] / [description].
 */
data class Preset(
    val id: String,
    val title: String,
    val description: String,
    val onCommands: List<String>,
    val offCommands: List<String>,
    val networkMaskCaptureCommand: String?,
    val isBuiltIn: Boolean,
    @param:StringRes val titleRes: Int = 0,
    @param:StringRes val descriptionRes: Int = 0
)

/**
 * Placeholders understood by [com.ghostmode.app.domain.GhostModeController]:
 * - [MASK_PLACEHOLDER] — the network mask captured before the mode was turned on;
 * - [IMS_PACKAGES_PLACEHOLDER] — IMS service packages currently bound for the selected SIM slots;
 * - [SLOT_SUFFIX_PLACEHOLDER] / [SLOT_NUMBER_PLACEHOLDER] — per-SIM parts of Samsung setting names;
 * - `-s 0` — rewritten to the selected SIM slot(s).
 */
object BuiltInPresets {
    const val ID_UNIVERSAL = "builtin_universal"
    const val ID_STOCK_PIXEL = "builtin_stock_pixel"
    const val ID_XIAOMI_HYPEROS = "builtin_xiaomi_hyperos"
    const val ID_SAMSUNG_ONE_UI = "builtin_samsung_one_ui"
    const val ID_ONEPLUS = "builtin_oneplus"
    const val ID_ORIGINOS = "builtin_originos"
    const val ID_LEGACY = "builtin_legacy"
    const val ID_OPPO_COLOROS = "builtin_oppo_coloros"
    const val ID_REALME_UI = "builtin_realme_ui"
    const val ID_ASUS_ZENUI = "builtin_asus_zenui"
    const val ID_SONY_XPERIA = "builtin_sony_xperia"
    const val ID_HUAWEI_EMUI = "builtin_huawei_emui"
    const val ID_HONOR_MAGICOS = "builtin_honor_magicos"
    const val ID_ZTE_NUBIA = "builtin_zte_nubia"

    const val MASK_PLACEHOLDER = "{{SAVED_MASK}}"
    const val IMS_PACKAGES_PLACEHOLDER = "{{IMS_PACKAGES}}"
    const val SLOT_SUFFIX_PLACEHOLDER = "{{SLOT_SUFFIX}}"
    const val SLOT_NUMBER_PLACEHOLDER = "{{SLOT_NUMBER}}"
    const val SLOT_0 = "-s 0"

    const val MASK_CAPTURE_COMMAND = "cmd phone get-allowed-network-types-for-users $SLOT_0"
    const val IMS_DISABLE_COMMAND = "cmd phone ims disable $SLOT_0"
    const val IMS_ENABLE_COMMAND = "cmd phone ims enable $SLOT_0"
    const val GET_IMS_SERVICE_DEVICE_COMMAND = "cmd phone ims get-ims-service $SLOT_0 -d"
    const val GET_IMS_SERVICE_CARRIER_COMMAND = "cmd phone ims get-ims-service $SLOT_0 -c"

    /**
     * Optional Samsung fallback (#7). Pointing the carrier ImsService at a package that has none makes
     * telephony unbind the real one (MMTEL and emergency MMTEL), so VoLTE calls stop reaching the
     * phone while the IMS process keeps running. The shell is allowed to set this test override;
     * it lives in memory until it is cleared or the phone reboots. "none" is not a package name,
     * so IMS discovery never picks it up.
     */
    const val NO_IMS_SERVICE = "none"
    const val UNBIND_CARRIER_IMS_COMMAND = "cmd phone ims set-ims-service $SLOT_0 -c -f 0,1 $NO_IMS_SERVICE"
    const val CLEAR_IMS_OVERRIDE_COMMAND = "cmd phone ims clear-ims-service-override $SLOT_0"

    const val SAMSUNG_IMS_PACKAGE = "com.sec.imsservice"
    const val SAMSUNG_IMS_PACKAGE_NEW = "com.samsung.android.imsservice"
    const val QUALCOMM_IMS_PACKAGE = "org.codeaurora.ims"
    const val MEDIATEK_IMS_PACKAGE = "com.mediatek.ims"

    /**
     * Settings the Samsung IMS stack observes: `voicecall_type` / `voicecall_type2` hold the
     * "VoLTE calls" switch (0 — VoLTE, 1 — circuit-switched only), and changing them drops the
     * registration at once. Its package is `persistent`, so `pm disable-user` alone leaves the
     * running process registered until a reboot.
     */
    const val SAMSUNG_VOLTE_SWITCH = "voicecall_type"
    const val SAMSUNG_VIDEO_SWITCH = "videocall_type"
    private const val SAMSUNG_WIFI_CALLING_SWITCH = "wifi_call_enable"

    /** `RILConstants.NETWORK_MODE_LTE_ONLY`. */
    const val NETWORK_MODE_LTE_ONLY = "11"

    /**
     * Restore value used only if the original `preferred_network_mode*` could not be read:
     * `NETWORK_MODE_LTE_CDMA_EVDO_GSM_WCDMA` (global incl. LTE). Normally the captured original
     * value is written back instead.
     */
    const val NETWORK_MODE_RESTORE_FALLBACK = "10"

    private const val IGNORE_FAILURE = " || true"
    private const val PM_DISABLE_USER = "pm disable-user --user 0"
    private const val PM_ENABLE = "pm enable"

    private val universal = Preset(
        id = ID_UNIVERSAL,
        title = "Universal",
        description = "",
        onCommands = listOf(
            IMS_DISABLE_COMMAND,
            setAllowedNetworkTypes(NetworkMask.LTE_ONLY),
            "$PM_DISABLE_USER $IMS_PACKAGES_PLACEHOLDER$IGNORE_FAILURE"
        ),
        offCommands = listOf(
            setAllowedNetworkTypes(MASK_PLACEHOLDER),
            IMS_ENABLE_COMMAND
        ),
        networkMaskCaptureCommand = MASK_CAPTURE_COMMAND,
        isBuiltIn = true,
        titleRes = R.string.preset_universal_title,
        descriptionRes = R.string.preset_universal_desc
    )

    private val stockPixel = Preset(
        id = ID_STOCK_PIXEL,
        title = "Stock / Pixel",
        description = "",
        onCommands = listOf(
            IMS_DISABLE_COMMAND,
            setAllowedNetworkTypes(NetworkMask.LTE_ONLY)
        ),
        offCommands = listOf(
            setAllowedNetworkTypes(MASK_PLACEHOLDER),
            IMS_ENABLE_COMMAND
        ),
        networkMaskCaptureCommand = MASK_CAPTURE_COMMAND,
        isBuiltIn = true,
        titleRes = R.string.preset_stock_title,
        descriptionRes = R.string.preset_stock_desc
    )

    private val xiaomiHyperOs = stockPixel.copy(
        id = ID_XIAOMI_HYPEROS,
        title = "Xiaomi HyperOS / MIUI",
        titleRes = R.string.preset_xiaomi_title,
        descriptionRes = R.string.preset_xiaomi_desc
    )

    private val samsungOneUi = Preset(
        id = ID_SAMSUNG_ONE_UI,
        title = "Samsung One UI",
        description = "",
        onCommands = listOf(
            samsungSwitch(SAMSUNG_VOLTE_SWITCH, "1"),
            samsungSwitch(SAMSUNG_VIDEO_SWITCH, "1"),
            samsungWifiCalling("0"),
            IMS_DISABLE_COMMAND,
            setAllowedNetworkTypes(NetworkMask.LTE_ONLY),
            preferredNetworkMode("", NETWORK_MODE_LTE_ONLY),
            preferredNetworkMode("1", NETWORK_MODE_LTE_ONLY),
            preferredNetworkMode("2", NETWORK_MODE_LTE_ONLY),
            "$PM_DISABLE_USER $SAMSUNG_IMS_PACKAGE$IGNORE_FAILURE",
            "$PM_DISABLE_USER $SAMSUNG_IMS_PACKAGE_NEW$IGNORE_FAILURE",
            // Newer One UI releases may bind IMS from a differently named package.
            "$PM_DISABLE_USER $IMS_PACKAGES_PLACEHOLDER$IGNORE_FAILURE",
            "settings put global volte_vt_enabled 0",
            "settings put global enhanced_4g_mode_enabled 0"
        ),
        offCommands = listOf(
            // Written back from the captured originals; the values are only a fallback.
            samsungWifiCalling("0"),
            samsungSwitch(SAMSUNG_VIDEO_SWITCH, "0"),
            samsungSwitch(SAMSUNG_VOLTE_SWITCH, "0"),
            "settings put global volte_vt_enabled 1",
            "settings put global enhanced_4g_mode_enabled 1",
            // Rebinds the IMS service if the VoLTE fallback unbound it; a no-op otherwise.
            "$CLEAR_IMS_OVERRIDE_COMMAND$IGNORE_FAILURE",
            IMS_ENABLE_COMMAND,
            preferredNetworkMode("", NETWORK_MODE_RESTORE_FALLBACK),
            preferredNetworkMode("1", NETWORK_MODE_RESTORE_FALLBACK),
            preferredNetworkMode("2", NETWORK_MODE_RESTORE_FALLBACK),
            setAllowedNetworkTypes(MASK_PLACEHOLDER)
        ),
        networkMaskCaptureCommand = MASK_CAPTURE_COMMAND,
        isBuiltIn = true,
        titleRes = R.string.preset_samsung_title,
        descriptionRes = R.string.preset_samsung_desc
    )

    private val onePlusOxygenOs = Preset(
        id = ID_ONEPLUS,
        title = "OnePlus OxygenOS",
        description = "",
        onCommands = listOf(
            IMS_DISABLE_COMMAND,
            setAllowedNetworkTypes(NetworkMask.LTE_ONLY),
            "$PM_DISABLE_USER $QUALCOMM_IMS_PACKAGE$IGNORE_FAILURE",
            "$PM_DISABLE_USER $MEDIATEK_IMS_PACKAGE$IGNORE_FAILURE"
        ),
        offCommands = listOf(
            setAllowedNetworkTypes(MASK_PLACEHOLDER),
            IMS_ENABLE_COMMAND
        ),
        networkMaskCaptureCommand = MASK_CAPTURE_COMMAND,
        isBuiltIn = true,
        titleRes = R.string.preset_oneplus_title,
        descriptionRes = R.string.preset_oneplus_desc
    )

    private val vivoOriginOs = onePlusOxygenOs.copy(
        id = ID_ORIGINOS,
        title = "vivo / iQOO",
        titleRes = R.string.preset_vivo_title,
        descriptionRes = R.string.preset_vivo_desc
    )

    private val legacy = Preset(
        id = ID_LEGACY,
        title = "Android 9–11",
        description = "",
        onCommands = listOf(
            preferredNetworkMode("", NETWORK_MODE_LTE_ONLY),
            preferredNetworkMode("1", NETWORK_MODE_LTE_ONLY),
            preferredNetworkMode("2", NETWORK_MODE_LTE_ONLY),
            AIRPLANE_MODE_ENABLE,
            AIRPLANE_MODE_DISABLE
        ),
        offCommands = listOf(
            preferredNetworkMode("", NETWORK_MODE_RESTORE_FALLBACK),
            preferredNetworkMode("1", NETWORK_MODE_RESTORE_FALLBACK),
            preferredNetworkMode("2", NETWORK_MODE_RESTORE_FALLBACK),
            AIRPLANE_MODE_ENABLE,
            AIRPLANE_MODE_DISABLE
        ),
        networkMaskCaptureCommand = null,
        isBuiltIn = true,
        titleRes = R.string.preset_legacy_title,
        descriptionRes = R.string.preset_legacy_desc
    )

    // Conservative compatibility entries: reuse Universal's runtime-detected IMS handling.
    // No OEM-specific command sequence is claimed until confirmed on real devices.
    private fun universalCompatibilityProfile(
        id: String,
        title: String,
        titleRes: Int
    ) = universal.copy(
        id = id,
        title = title,
        titleRes = titleRes,
        descriptionRes = R.string.preset_oem_compatibility_desc
    )

    private val oppoColorOs = universalCompatibilityProfile(ID_OPPO_COLOROS, "OPPO / ColorOS", R.string.preset_oppo_title)
    private val realmeUi = universalCompatibilityProfile(ID_REALME_UI, "realme UI", R.string.preset_realme_title)
    private val asusZenUi = universalCompatibilityProfile(ID_ASUS_ZENUI, "ASUS ZenUI / ROG", R.string.preset_asus_title)
    private val sonyXperia = universalCompatibilityProfile(ID_SONY_XPERIA, "Sony Xperia", R.string.preset_sony_title)
    private val huaweiEmui = universalCompatibilityProfile(ID_HUAWEI_EMUI, "Huawei EMUI", R.string.preset_huawei_title)
    private val honorMagicOs = universalCompatibilityProfile(ID_HONOR_MAGICOS, "HONOR MagicOS", R.string.preset_honor_title)
    private val zteNubia = universalCompatibilityProfile(ID_ZTE_NUBIA, "ZTE / nubia / RedMagic", R.string.preset_zte_title)

    private const val AIRPLANE_MODE_ENABLE = "cmd connectivity airplane-mode enable"
    private const val AIRPLANE_MODE_DISABLE = "cmd connectivity airplane-mode disable"

    val ALL: List<Preset> = listOf(
        universal,
        stockPixel,
        xiaomiHyperOs,
        samsungOneUi,
        onePlusOxygenOs,
        vivoOriginOs,
        legacy,
        oppoColorOs,
        realmeUi,
        asusZenUi,
        sonyXperia,
        huaweiEmui,
        honorMagicOs,
        zteNubia
    )

    const val DEFAULT_ID: String = ID_UNIVERSAL

    private fun setAllowedNetworkTypes(mask: String): String =
        "cmd phone set-allowed-network-types-for-users $SLOT_0 $mask"

    private fun samsungSwitch(key: String, value: String): String =
        "settings put system $key$SLOT_SUFFIX_PLACEHOLDER $value"

    private fun samsungWifiCalling(value: String): String =
        "settings put system $SAMSUNG_WIFI_CALLING_SWITCH$SLOT_NUMBER_PLACEHOLDER $value"

    private fun preferredNetworkMode(suffix: String, mode: String): String =
        "settings put global preferred_network_mode$suffix $mode"
}
