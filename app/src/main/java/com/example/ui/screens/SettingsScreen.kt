package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.WindSpeedUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    strings: LocalizedStrings,
    hasNotificationPermission: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onTempUnitChange: (TemperatureUnit) -> Unit,
    onWindUnitChange: (WindSpeedUnit) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAutoLocationChange: (Boolean) -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onAlertHeavyRainChange: (Boolean) -> Unit,
    onAlertThunderstormChange: (Boolean) -> Unit,
    onAlertStrongWindChange: (Boolean) -> Unit,
    onAlertCycloneChange: (Boolean) -> Unit,
    onSendTestNotification: () -> Boolean,
    onOpenLocationSearch: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    var notifFeedback by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onNotificationsEnabledChange(true)
            onSendTestNotification()
            notifFeedback = null
        } else {
            notifFeedback = strings.notificationPermissionNeeded
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = strings.menuButtonDesc,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 1. Application Language (Sinhala, Tamil, English)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Language,
                    title = strings.languageSection
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.nativeName) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            // 2. Units (Celsius/Fahrenheit & Wind Speed Units)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Speed,
                    title = strings.unitsSection
                ) {
                    Text(
                        text = strings.temperatureUnitLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.temperatureUnit == TemperatureUnit.CELSIUS,
                            onClick = { onTempUnitChange(TemperatureUnit.CELSIUS) },
                            label = { Text(strings.celsiusLabel) },
                            modifier = Modifier.testTag("unit_celsius")
                        )
                        FilterChip(
                            selected = settings.temperatureUnit == TemperatureUnit.FAHRENHEIT,
                            onClick = { onTempUnitChange(TemperatureUnit.FAHRENHEIT) },
                            label = { Text(strings.fahrenheitLabel) },
                            modifier = Modifier.testTag("unit_fahrenheit")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = strings.windSpeedUnitLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WindSpeedUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = settings.windSpeedUnit == unit,
                                onClick = { onWindUnitChange(unit) },
                                label = { Text(unit.label) },
                                modifier = Modifier.testTag("wind_unit_${unit.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 3. Appearance (Dark Mode & Light Mode)
            item {
                SettingsSectionCard(
                    icon = if (settings.themeMode == ThemeMode.DARK) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    title = strings.appearanceSection
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeChange(ThemeMode.DARK) },
                            leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                            label = { Text(strings.darkModeLabel) },
                            modifier = Modifier.testTag("theme_dark_chip")
                        )
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                            leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null) },
                            label = { Text(strings.lightModeLabel) },
                            modifier = Modifier.testTag("theme_light_chip")
                        )
                    }
                }
            }

            // 4. Location Preferences (Auto / Manual)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.MyLocation,
                    title = strings.locationSection
                ) {
                    SwitchRow(
                        title = strings.autoLocationLabel,
                        subtitle = strings.autoLocationDesc,
                        checked = settings.useAutoLocation,
                        onCheckedChange = onAutoLocationChange,
                        testTag = "switch_auto_location"
                    )
                    OutlinedButton(
                        onClick = onOpenLocationSearch,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_manage_locations_button")
                    ) {
                        Text(strings.locationSearchTitle)
                    }
                }
            }

            // 5. Weather Alert Notifications
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.notificationsSection
                ) {
                    SwitchRow(
                        title = strings.enableAlertsLabel,
                        subtitle = strings.enableAlertsDesc,
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onNotificationsEnabledChange(enabled)
                            }
                        },
                        testTag = "switch_enable_notifications"
                    )

                    if (settings.notificationsEnabled) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        SwitchRow(
                            title = strings.heavyRainAlertsLabel,
                            subtitle = null,
                            checked = settings.alertHeavyRain,
                            onCheckedChange = onAlertHeavyRainChange,
                            testTag = "switch_alert_heavy_rain"
                        )
                        SwitchRow(
                            title = strings.thunderstormAlertsLabel,
                            subtitle = null,
                            checked = settings.alertThunderstorm,
                            onCheckedChange = onAlertThunderstormChange,
                            testTag = "switch_alert_thunderstorm"
                        )
                        SwitchRow(
                            title = strings.strongWindAlertsLabel,
                            subtitle = null,
                            checked = settings.alertStrongWind,
                            onCheckedChange = onAlertStrongWindChange,
                            testTag = "switch_alert_strong_wind"
                        )
                        SwitchRow(
                            title = strings.cycloneAlertsLabel,
                            subtitle = null,
                            checked = settings.alertCyclone,
                            onCheckedChange = onAlertCycloneChange,
                            testTag = "switch_alert_cyclone"
                        )

                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val ok = onSendTestNotification()
                                    notifFeedback = if (ok) null else strings.notificationPermissionNeeded
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("test_notification_button")
                        ) {
                            Text(strings.testNotificationButton)
                        }

                        if (notifFeedback != null) {
                            Text(
                                text = notifFeedback!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // 6. Data Sources & Reliability
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Info,
                    title = strings.dataSourcesSection
                ) {
                    Text(
                        text = strings.dataSourcesBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 7. Team Credit Footer
            item {
                Text(
                    text = strings.teamCreditFooter,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 18.dp)
                        .testTag("settings_team_credit")
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}
