package com.ghostmode.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ghostmode.app.R
import com.ghostmode.app.data.ThemeMode
import com.ghostmode.app.service.WorkProfileService
import com.ghostmode.app.support.UpdateState
import com.ghostmode.app.ui.Format
import com.ghostmode.app.ui.MainViewModel
import com.ghostmode.app.ui.components.CodeBlock
import com.ghostmode.app.ui.components.ScreenPadding
import com.ghostmode.app.ui.components.SectionHeader
import com.ghostmode.app.ui.components.SettingsGroup
import com.ghostmode.app.ui.components.SettingsRow
import com.ghostmode.app.ui.components.SwitchRow
import com.ghostmode.app.ui.components.rememberCopyToClipboard
import com.ghostmode.app.automation.AutomationReceiver
import com.ghostmode.app.ui.home.requestIgnoreBatteryOptimizations
import com.ghostmode.app.ui.home.startActivitySafely

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    contentPadding: PaddingValues,
    onNotificationToggle: (Boolean) -> Unit,
    onEditSchedule: () -> Unit,
    onAddTile: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val notificationEnabled by vm.notificationEnabled.collectAsStateWithLifecycle()
    val schedules by vm.schedules.collectAsStateWithLifecycle()
    val automationEnabled by vm.automationEnabled.collectAsStateWithLifecycle()
    val workProfileTrigger by vm.workProfileTriggerEnabled.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
    val updateCheck by vm.updateCheckEnabled.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val systemStatus by vm.systemStatus.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showAutomationHelp by rememberSaveable { mutableStateOf(false) }
    // The authorization is a secret: do not put it in Compose's saved-instance-state Bundle.
    val supportsShizukuAutoStart = remember { vm.supportsShizukuAutoStart() }
    var shizukuAuth by remember { mutableStateOf("") }
    var shizukuAuthSaved by rememberSaveable { mutableStateOf(vm.hasShizukuAutoStartAuth()) }
    var shizukuAuthSaveFailed by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )

        SectionHeader(stringResource(R.string.settings_section_mode))
        SettingsGroup {
            SwitchRow(
                icon = Icons.Outlined.Notifications,
                title = stringResource(R.string.settings_notification),
                summary = stringResource(R.string.settings_notification_summary),
                checked = notificationEnabled,
                onCheckedChange = onNotificationToggle
            )
            Divider()
            SettingsRow(
                icon = Icons.Outlined.Schedule,
                title = stringResource(R.string.schedule_title),
                summary = Format.scheduleSummary(context, schedules, separator = Format.listSeparator(context))
                    ?: stringResource(R.string.value_off),
                onClick = onEditSchedule
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Divider()
                SettingsRow(
                    icon = Icons.Outlined.Alarm,
                    title = stringResource(R.string.settings_exact_alarms),
                    summary = stringResource(if (systemStatus.canScheduleExact) R.string.value_allowed else R.string.settings_exact_alarms_denied),
                    onClick = {
                        context.startActivitySafely(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                        )
                    }
                )
            }
            // Stays visible while on, so it can still be turned off after the work profile is removed.
            if (systemStatus.hasWorkProfile || workProfileTrigger) {
                Divider()
                SwitchRow(
                    icon = Icons.Outlined.Work,
                    title = stringResource(R.string.settings_work_profile),
                    summary = stringResource(R.string.settings_work_profile_summary),
                    checked = workProfileTrigger,
                    onCheckedChange = vm::setWorkProfileTriggerEnabled
                )
                if (workProfileTrigger) {
                    Divider()
                    SettingsRow(
                        icon = Icons.Outlined.NotificationsOff,
                        title = stringResource(R.string.settings_work_profile_notification),
                        summary = stringResource(R.string.settings_work_profile_notification_summary),
                        onClick = {
                            context.startActivitySafely(
                                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    .putExtra(Settings.EXTRA_CHANNEL_ID, WorkProfileService.CHANNEL_ID)
                            )
                        }
                    )
                }
            }
            Divider()
            SettingsRow(
                icon = Icons.Outlined.BatterySaver,
                title = stringResource(R.string.settings_battery),
                summary = stringResource(if (systemStatus.isBatteryExempt) R.string.value_unrestricted else R.string.settings_battery_restricted),
                onClick = { context.requestIgnoreBatteryOptimizations() }
            )
        }

        SectionHeader(stringResource(R.string.settings_section_automation))
        SettingsGroup {
            SwitchRow(
                icon = Icons.Outlined.Bolt,
                title = stringResource(R.string.settings_automation),
                summary = stringResource(R.string.settings_automation_summary),
                checked = automationEnabled,
                onCheckedChange = vm::setAutomationEnabled
            )
            if (automationEnabled) {
                Divider()
                SettingsRow(
                    icon = Icons.Outlined.Code,
                    title = stringResource(R.string.settings_automation_help),
                    summary = stringResource(R.string.settings_automation_help_summary),
                    onClick = { showAutomationHelp = true }
                )
            }
        }
        if (showAutomationHelp) {
            val copy = rememberCopyToClipboard()
            val code = automationHelpCode(context.packageName)
            AlertDialog(
                onDismissRequest = { showAutomationHelp = false },
                title = { Text(stringResource(R.string.settings_automation_help)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.automation_help_text), style = MaterialTheme.typography.bodyMedium)
                        CodeBlock(code)
                    }
                },
                confirmButton = { TextButton(onClick = { copy(code) }) { Text(stringResource(R.string.action_copy)) } },
                dismissButton = { TextButton(onClick = { showAutomationHelp = false }) { Text(stringResource(R.string.action_close)) } }
            )
        }

        if (supportsShizukuAutoStart) {
            SectionHeader(stringResource(R.string.settings_shizuku_auto_start))
            SettingsGroup {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.settings_shizuku_auto_start_summary), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = shizukuAuth,
                        onValueChange = { shizukuAuth = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.settings_shizuku_auth_label)) },
                        visualTransformation = PasswordVisualTransformation()
                    )
                    Text(
                        stringResource(when {
                            shizukuAuthSaveFailed -> R.string.settings_shizuku_auth_save_failed
                            shizukuAuthSaved -> R.string.settings_shizuku_auth_saved
                            else -> R.string.settings_shizuku_auth_missing
                        }),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                shizukuAuthSaved = vm.saveShizukuAutoStartAuth(shizukuAuth)
                                shizukuAuthSaveFailed = !shizukuAuthSaved
                                shizukuAuth = ""
                            },
                            enabled = shizukuAuth.isNotBlank()
                        ) { Text(stringResource(R.string.action_save)) }
                        TextButton(
                            onClick = {
                                vm.clearShizukuAutoStartAuth()
                                shizukuAuth = ""
                                shizukuAuthSaved = false
                                shizukuAuthSaveFailed = false
                            },
                            enabled = shizukuAuthSaved
                        ) { Text(stringResource(R.string.action_delete)) }
                    }
                }
            }
        }

        SectionHeader(stringResource(R.string.settings_section_quick))
        SettingsGroup {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SettingsRow(
                    icon = Icons.AutoMirrored.Outlined.ViewQuilt,
                    title = stringResource(R.string.settings_add_tile),
                    summary = stringResource(R.string.settings_add_tile_summary),
                    onClick = onAddTile
                )
                Divider()
            }
            SettingsRow(
                icon = Icons.Outlined.Widgets,
                title = stringResource(R.string.settings_widget),
                summary = stringResource(R.string.settings_widget_summary)
            )
        }

        SectionHeader(stringResource(R.string.settings_section_appearance))
        SettingsGroup {
            SettingsRow(
                icon = Icons.Outlined.DarkMode,
                title = stringResource(R.string.settings_theme),
                summary = stringResource(themeLabel(themeMode)),
                onClick = { dialog = DIALOG_THEME }
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Divider()
                SwitchRow(
                    icon = Icons.Outlined.Palette,
                    title = stringResource(R.string.settings_dynamic_color),
                    summary = stringResource(R.string.settings_dynamic_color_summary),
                    checked = dynamicColor,
                    onCheckedChange = vm::setDynamicColor
                )
            }
            Divider()
            SettingsRow(
                icon = Icons.Outlined.Language,
                title = stringResource(R.string.settings_language),
                summary = stringResource(languageLabel(currentLanguageTag())),
                onClick = { dialog = DIALOG_LANGUAGE }
            )
        }

        SectionHeader(stringResource(R.string.settings_section_updates))
        SettingsGroup {
            SwitchRow(
                icon = Icons.Outlined.Update,
                title = stringResource(R.string.settings_update_auto),
                summary = stringResource(R.string.settings_update_auto_summary),
                checked = updateCheck,
                onCheckedChange = vm::setUpdateCheckEnabled
            )
            Divider()
            SettingsRow(
                icon = Icons.Outlined.SystemUpdate,
                title = stringResource(R.string.settings_update_now),
                summary = when (val state = updateState) {
                    UpdateState.Idle -> stringResource(R.string.update_idle)
                    UpdateState.Checking -> stringResource(R.string.update_checking)
                    UpdateState.UpToDate -> stringResource(R.string.update_up_to_date)
                    UpdateState.Failed -> stringResource(R.string.update_failed)
                    is UpdateState.Available -> stringResource(R.string.alert_update_title, state.release.versionName)
                },
                onClick = vm::checkForUpdates
            )
        }

        SectionHeader(stringResource(R.string.settings_section_tools))
        SettingsGroup {
            SettingsRow(Icons.Outlined.Troubleshoot, stringResource(R.string.diagnostics_title), stringResource(R.string.settings_diagnostics_summary), onOpenDiagnostics)
            Divider()
            SettingsRow(Icons.Outlined.Terminal, stringResource(R.string.log_title), stringResource(R.string.settings_log_summary), onOpenLog)
            Divider()
            SettingsRow(Icons.Outlined.BarChart, stringResource(R.string.stats_title), stringResource(R.string.settings_stats_summary), onOpenStats)
        }

        SectionHeader(stringResource(R.string.settings_section_about))
        SettingsGroup {
            SettingsRow(
                icon = Icons.Outlined.Info,
                title = stringResource(R.string.about_title),
                summary = stringResource(R.string.about_version, com.ghostmode.app.BuildConfig.VERSION_NAME),
                onClick = onOpenAbout
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    when (dialog) {
        DIALOG_THEME -> ChoiceDialog(
            title = stringResource(R.string.settings_theme),
            options = ThemeMode.entries.map { it to stringResource(themeLabel(it)) },
            selected = themeMode,
            onSelect = {
                vm.setThemeMode(it)
                dialog = null
            },
            onDismiss = { dialog = null }
        )
        DIALOG_LANGUAGE -> ChoiceDialog(
            title = stringResource(R.string.settings_language),
            options = LANGUAGES.map { it to stringResource(languageLabel(it)) },
            selected = currentLanguageTag(),
            onSelect = { tag ->
                dialog = null
                AppCompatDelegate.setApplicationLocales(
                    if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
                )
            },
            onDismiss = { dialog = null }
        )
    }
}

/** What to type into Tasker, Automate or MacroDroid; not translated, these are literal values. */
private fun automationHelpCode(packageName: String): String = """
    |Package: $packageName
    |Action: ${AutomationReceiver.ACTION_TURN_ON}
    |        ${AutomationReceiver.ACTION_TURN_OFF}
    |        ${AutomationReceiver.ACTION_TOGGLE}
    |Timer (optional, pick one):
    |  ${AutomationReceiver.EXTRA_MINUTES} = 60  (or 1.5)
    |  ${AutomationReceiver.EXTRA_SECONDS} = 90
    |  ${AutomationReceiver.EXTRA_UNTIL} = Unix time, s or ms
    |
    |adb shell am broadcast -p $packageName \
    |  -a ${AutomationReceiver.ACTION_TURN_ON} --ei ${AutomationReceiver.EXTRA_MINUTES} 60
""".trimMargin()

@Composable
private fun Divider() = HorizontalDivider(
    modifier = Modifier.padding(start = 66.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
)

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = value == selected, role = Role.RadioButton, onClick = { onSelect(value) })
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Spacer(Modifier.width(14.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } }
    )
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.DARK -> R.string.theme_dark
    ThemeMode.LIGHT -> R.string.theme_light
}

private val LANGUAGES = listOf("", "ar", "zh-CN", "en", "pl", "pt-BR", "ru", "tr")

/** Maps the app locale back to an entry of [LANGUAGES]; `zh-CN` is stored as `zh-Hans-CN` on some versions. */
private fun currentLanguageTag(): String {
    val language = AppCompatDelegate.getApplicationLocales().get(0)?.language ?: return ""
    return LANGUAGES.firstOrNull { it.isNotEmpty() && it.substringBefore('-') == language }.orEmpty()
}

private fun languageLabel(tag: String): Int = when (tag) {
    "en" -> R.string.language_english
    "ru" -> R.string.language_russian
    "zh-CN" -> R.string.language_chinese_simplified
    "pt-BR" -> R.string.language_portuguese_brazil
    "ar" -> R.string.language_arabic
    "pl" -> R.string.language_polish
    "tr" -> R.string.language_turkish
    else -> R.string.language_system
}

private const val DIALOG_THEME = "theme"
private const val DIALOG_LANGUAGE = "language"
