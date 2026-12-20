package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.localization.WeatherFormatters
import com.example.model.AdminMessage
import com.example.model.Announcement
import com.example.model.AppUpdate
import com.example.model.UserAccount
import com.example.ui.FirestoreUiState
import com.example.ui.theme.LocalWeatherColors
import com.example.util.ImageAttachmentUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticesMessagesSheet(
    isSignedIn: Boolean,
    isSigningIn: Boolean,
    isAdmin: Boolean,
    userProfile: UserAccount?,
    announcementsState: FirestoreUiState<List<Announcement>>,
    messagesState: FirestoreUiState<List<AdminMessage>>,
    appUpdatesState: FirestoreUiState<List<AppUpdate>>,
    strings: LocalizedStrings,
    activeSpeechId: String?,
    isSpeaking: Boolean,
    onSignInClick: () -> Unit,
    onSpeakToggle: (id: String, text: String) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onOpenUpdateUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val weatherColors = LocalWeatherColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = strings.announcementsAndMessagesTitle,
                        tint = weatherColors.oceanBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.announcementsAndMessagesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_notices_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                }
            }

            if (!isSignedIn) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.signInToViewNotices,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("notices_google_signin_button")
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
                                Text(strings.signInWithGoogle)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            } else if (userProfile != null && !userProfile.accountEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = weatherColors.warningColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, weatherColors.warningColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = strings.accountDisabledBadge,
                            tint = weatherColors.warningColor
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.accountDisabledNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            } else {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(strings.noticesTabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("tab_public_notices")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(strings.messagesTabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("tab_admin_messages")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(strings.updatesTabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("tab_app_updates")
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(430.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            when (announcementsState) {
                                is FirestoreUiState.Loading -> item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) { CircularProgressIndicator() }
                                }
                                is FirestoreUiState.Error -> item {
                                    Text(
                                        text = announcementsState.message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                is FirestoreUiState.Success -> {
                                    if (announcementsState.data.isEmpty()) {
                                        item {
                                            Text(
                                                text = strings.noAnnouncementsYet,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        items(announcementsState.data, key = { it.id }) { item ->
                                            val isUrgent = item.priority == "urgent"
                                            val speechId = "notice_${item.id}"
                                            val isThisSpeaking = isSpeaking && activeSpeechId == speechId
                                            val photoBitmap = remember(item.imageBase64) {
                                                ImageAttachmentUtils.decodeBase64ToImageBitmap(item.imageBase64)
                                            }
                                            Card(
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (isUrgent) weatherColors.warningColor.copy(alpha = 0.12f)
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                ),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isUrgent) weatherColors.warningColor.copy(alpha = 0.5f)
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = item.title,
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Text(
                                                                text = "${item.authorName} • ${item.createdAt?.toDate()?.time?.let { WeatherFormatters.formatTimestamp(it) } ?: "--"}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        Row {
                                                            IconButton(
                                                                onClick = {
                                                                    onSpeakToggle(speechId, "${item.title}. ${item.body}")
                                                                },
                                                                modifier = Modifier.minimumInteractiveComponentSize()
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (isThisSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                                    contentDescription = if (isThisSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                            if (isAdmin) {
                                                                IconButton(
                                                                    onClick = { onDeleteAnnouncement(item.id) },
                                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                                        contentDescription = strings.deleteLabel,
                                                                        tint = MaterialTheme.colorScheme.error
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = item.body,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (photoBitmap != null) {
                                                        Image(
                                                            bitmap = photoBitmap,
                                                            contentDescription = item.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(170.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            when (messagesState) {
                                is FirestoreUiState.Loading -> item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) { CircularProgressIndicator() }
                                }
                                is FirestoreUiState.Error -> item {
                                    Text(
                                        text = messagesState.message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                is FirestoreUiState.Success -> {
                                    if (messagesState.data.isEmpty()) {
                                        item {
                                            Text(
                                                text = strings.noMessagesYet,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        items(messagesState.data, key = { it.id }) { msg ->
                                            val speechId = "msg_${msg.id}"
                                            val isThisSpeaking = isSpeaking && activeSpeechId == speechId
                                            val photoBitmap = remember(msg.imageBase64) {
                                                ImageAttachmentUtils.decodeBase64ToImageBitmap(msg.imageBase64)
                                            }
                                            Card(
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                ),
                                                border = BorderStroke(1.dp, weatherColors.forestGreen.copy(alpha = 0.35f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.MailOutline,
                                                                contentDescription = msg.title,
                                                                tint = weatherColors.forestGreen,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Column {
                                                                Text(
                                                                    text = msg.title,
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                                Text(
                                                                    text = "${msg.senderName} → ${msg.targetLabel}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = weatherColors.forestGreen
                                                                )
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = { onSpeakToggle(speechId, "${msg.title}. ${msg.body}") },
                                                            modifier = Modifier.minimumInteractiveComponentSize()
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isThisSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                                contentDescription = if (isThisSpeaking) strings.stopVoiceLabel else strings.listenLabel,
                                                                tint = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = msg.body,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (photoBitmap != null) {
                                                        Image(
                                                            bitmap = photoBitmap,
                                                            contentDescription = msg.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(170.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            when (appUpdatesState) {
                                is FirestoreUiState.Loading -> item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) { CircularProgressIndicator() }
                                }
                                is FirestoreUiState.Error -> item {
                                    Text(
                                        text = appUpdatesState.message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                is FirestoreUiState.Success -> {
                                    if (appUpdatesState.data.isEmpty()) {
                                        item {
                                            Text(
                                                text = strings.noUpdatesYet,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        items(appUpdatesState.data, key = { it.id }) { upd ->
                                            Card(
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = weatherColors.earthBrown.copy(alpha = 0.12f)
                                                ),
                                                border = BorderStroke(1.dp, weatherColors.earthBrown.copy(alpha = 0.45f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                Icons.Rounded.SystemUpdate,
                                                                contentDescription = strings.appUpdateAvailableTitle,
                                                                tint = weatherColors.earthBrown
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = "v${upd.versionName} (#${upd.versionCode})",
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        if (upd.mandatory) {
                                                            Surface(
                                                                shape = RoundedCornerShape(50),
                                                                color = weatherColors.warningColor.copy(alpha = 0.18f)
                                                            ) {
                                                                Text(
                                                                    text = strings.mandatoryBadge,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = weatherColors.warningColor,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = upd.releaseNotes,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Button(
                                                        onClick = { onOpenUpdateUrl(upd.updateUrl) },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = weatherColors.earthBrown,
                                                            contentColor = Color.White
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("open_app_update_${upd.id}")
                                                    ) {
                                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(strings.downloadUpdateButton)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
