package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.model.UserAccount
import com.example.ui.theme.LocalWeatherColors
import com.google.firebase.auth.FirebaseUser

@Composable
fun SideMenuContent(
    currentUser: FirebaseUser?,
    userProfile: UserAccount?,
    isAdmin: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    noticeCount: Int,
    alertCount: Int,
    isSpeaking: Boolean,
    currentLanguage: AppLanguage,
    strings: LocalizedStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenNotices: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSpeakCurrentWeather: () -> Unit,
    onSpeakSevenDay: () -> Unit,
    onStopVoice: () -> Unit,
    onOpenStormMonitor: () -> Unit,
    onOpenLocationSearch: () -> Unit,
    onOpenUserGuide: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAboutUs: () -> Unit,
    onShareApp: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val weatherColors = LocalWeatherColors.current
    var isLanguageMenuExpanded by remember { mutableStateOf(false) }

    ModalDrawerSheet(
        modifier = Modifier.width(316.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        windowInsets = WindowInsets.safeDrawing
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Brand Hero Banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(weatherColors.heroTop, weatherColors.heroMid, weatherColors.heroBottom)
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.weather_cast_icon_1797614215769),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = strings.appTagline,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Account Profile / Auth Section Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentUser == null) {
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("drawer_google_signin_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.signingInLabel)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.signInWithGoogle)
                            }
                        }
                        if (!authErrorMessage.isNullOrBlank()) {
                            Text(
                                text = authErrorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                            ?: userProfile?.displayName?.takeIf { it.isNotBlank() }
                            ?: (currentUser.email ?: "User")
                        val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                        val enabled = userProfile?.accountEnabled ?: true

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(weatherColors.oceanBlue.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = weatherColors.oceanBlue
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentUser.email ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (enabled) weatherColors.forestGreen else weatherColors.warningColor).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (enabled) strings.accountActiveBadge else strings.accountDisabledBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (enabled) weatherColors.forestGreen else weatherColors.warningColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = weatherColors.oceanBlue.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isAdmin) strings.adminRoleBadge else strings.userRoleBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = weatherColors.oceanBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = onSignOutClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("drawer_signout_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.signOutLabel, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 3. Notices & Admin Panel (Single-Column List)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DrawerRowTile(
                        icon = Icons.Rounded.Campaign,
                        label = strings.drawerAnnouncements,
                        accent = weatherColors.oceanBlue,
                        badgeCount = noticeCount,
                        badgeColor = weatherColors.oceanBlue,
                        testTag = "drawer_notices_item",
                        onClick = onOpenNotices
                    )
                    if (isAdmin) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        DrawerRowTile(
                            icon = Icons.Rounded.AdminPanelSettings,
                            label = strings.drawerAdminPanel,
                            accent = weatherColors.earthBrown,
                            badgeCount = 0,
                            badgeColor = weatherColors.earthBrown,
                            testTag = "drawer_admin_panel_item",
                            onClick = onOpenAdminPanel
                        )
                    }
                }
            }

            // 4. Voice Assistant Section (Single-Column List)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = weatherColors.voiceButtonBg.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, weatherColors.voiceButtonBg.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = strings.drawerVoiceAssistant,
                            tint = weatherColors.voiceButtonBg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.drawerVoiceAssistant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = weatherColors.voiceButtonBg
                        )
                    }

                    HorizontalDivider(color = weatherColors.voiceButtonBg.copy(alpha = 0.2f))

                    DrawerRowTile(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = strings.voiceReadCurrentWeather,
                        accent = weatherColors.voiceButtonBg,
                        badgeCount = 0,
                        badgeColor = weatherColors.voiceButtonBg,
                        testTag = "drawer_voice_current_item",
                        onClick = onSpeakCurrentWeather
                    )

                    HorizontalDivider(color = weatherColors.voiceButtonBg.copy(alpha = 0.2f))

                    DrawerRowTile(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = strings.voiceReadSevenDaySummary,
                        accent = weatherColors.voiceButtonBg,
                        badgeCount = 0,
                        badgeColor = weatherColors.voiceButtonBg,
                        testTag = "drawer_voice_forecast_item",
                        onClick = onSpeakSevenDay
                    )

                    AnimatedVisibility(visible = isSpeaking) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onStopVoice)
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.10f))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("drawer_voice_stop_item"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = strings.stopVoiceLabel,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.stopVoiceLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // 5. Weather Tools (Single-Column List)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DrawerRowTile(
                        icon = Icons.Rounded.Thunderstorm,
                        label = strings.stormMonitorTitle,
                        accent = weatherColors.earthBrown,
                        badgeCount = alertCount,
                        badgeColor = MaterialTheme.colorScheme.error,
                        testTag = "drawer_storm_monitor_item",
                        onClick = onOpenStormMonitor
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    DrawerRowTile(
                        icon = Icons.Rounded.Search,
                        label = strings.locationSearchTitle,
                        accent = weatherColors.forestGreen,
                        badgeCount = 0,
                        badgeColor = weatherColors.forestGreen,
                        testTag = "drawer_location_search_item",
                        onClick = onOpenLocationSearch
                    )
                }
            }

            // 6. Language Selection Menu (Expandable Single-Column Menu)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = weatherColors.oceanBlue.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, weatherColors.oceanBlue.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { isLanguageMenuExpanded = !isLanguageMenuExpanded }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("drawer_language_menu_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(weatherColors.oceanBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = strings.languageSection,
                                tint = weatherColors.oceanBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = strings.languageSection,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = weatherColors.oceanBlue.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = currentLanguage.nativeName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = weatherColors.oceanBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Icon(
                            imageVector = if (isLanguageMenuExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = strings.languageSection,
                            tint = weatherColors.oceanBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = isLanguageMenuExpanded) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AppLanguage.entries.forEach { lang ->
                                val isSelected = lang == currentLanguage
                                HorizontalDivider(color = weatherColors.oceanBlue.copy(alpha = 0.18f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            onLanguageChange(lang)
                                            isLanguageMenuExpanded = false
                                        }
                                        .background(
                                            if (isSelected) weatherColors.oceanBlue.copy(alpha = 0.14f)
                                            else Color.Transparent
                                        )
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                        .testTag("drawer_lang_${lang.code}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = lang.nativeName,
                                        tint = if (isSelected) weatherColors.oceanBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = lang.nativeName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) weatherColors.oceanBlue else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Share, User Guide & Settings (Single-Column List)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DrawerRowTile(
                        icon = Icons.Rounded.Share,
                        label = strings.shareAppLabel,
                        accent = weatherColors.oceanBlue,
                        badgeCount = 0,
                        badgeColor = weatherColors.oceanBlue,
                        testTag = "drawer_share_app_item",
                        onClick = onShareApp
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    DrawerRowTile(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        label = strings.drawerUserGuide,
                        accent = weatherColors.forestGreen,
                        badgeCount = 0,
                        badgeColor = weatherColors.forestGreen,
                        testTag = "drawer_user_guide_item",
                        onClick = onOpenUserGuide
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    DrawerRowTile(
                        icon = Icons.Rounded.Settings,
                        label = strings.navSettings,
                        accent = weatherColors.oceanBlue,
                        badgeCount = 0,
                        badgeColor = weatherColors.oceanBlue,
                        testTag = "drawer_settings_item",
                        onClick = onOpenSettings
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    DrawerRowTile(
                        icon = Icons.Rounded.Policy,
                        label = strings.drawerPrivacyPolicy,
                        accent = weatherColors.forestGreen,
                        badgeCount = 0,
                        badgeColor = weatherColors.forestGreen,
                        testTag = "drawer_privacy_policy_item",
                        onClick = onOpenPrivacyPolicy
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    DrawerRowTile(
                        icon = Icons.Rounded.Info,
                        label = strings.drawerAboutUs,
                        accent = weatherColors.earthBrown,
                        badgeCount = 0,
                        badgeColor = weatherColors.earthBrown,
                        testTag = "drawer_about_us_item",
                        onClick = onOpenAboutUs
                    )
                }
            }

            // 8. Bottom Security & Team Credit Footer
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = weatherColors.forestGreen.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, weatherColors.forestGreen.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = strings.securityActiveBadge,
                            tint = weatherColors.forestGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.securityActiveBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = weatherColors.forestGreen
                        )
                    }

                    Text(
                        text = strings.teamCreditFooter,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("drawer_team_credit")
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerRowTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    badgeCount: Int,
    badgeColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badgeCount > 0) {
            Badge(containerColor = badgeColor) {
                Text(badgeCount.toString())
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
