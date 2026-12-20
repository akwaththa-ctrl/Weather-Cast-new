package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.AppUpdate
import com.example.model.UserAccount
import com.example.ui.FirestoreUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWeatherColors
import com.example.util.ImageAttachmentUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardSheet(
    usersState: FirestoreUiState<List<UserAccount>>,
    appUpdatesState: FirestoreUiState<List<AppUpdate>>,
    currentAdminUid: String,
    actionFeedback: String?,
    strings: LocalizedStrings,
    onToggleUserEnabled: (targetUid: String, enabled: Boolean) -> Unit,
    onPublishAnnouncement: (title: String, body: String, imageBase64: String?, isUrgent: Boolean, onSuccess: () -> Unit) -> Unit,
    onSendMessage: (targetUid: String, targetLabel: String, title: String, body: String, imageBase64: String?, onSuccess: () -> Unit) -> Unit,
    onPublishAppUpdate: (versionName: String, versionCode: Long, releaseNotes: String, updateUrl: String, mandatory: Boolean, onSuccess: () -> Unit) -> Unit,
    onDeleteAppUpdate: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val weatherColors = LocalWeatherColors.current

    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }
    var noticeImageBase64 by remember { mutableStateOf<String?>(null) }
    var isUrgentNotice by remember { mutableStateOf(false) }

    var selectedRecipientUid by remember { mutableStateOf("ALL") }
    var selectedRecipientLabel by remember { mutableStateOf(strings.recipientAllUsers) }
    var messageTitle by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }
    var messageImageBase64 by remember { mutableStateOf<String?>(null) }

    var updateVersionName by remember { mutableStateOf("") }
    var updateVersionCodeText by remember { mutableStateOf("2") }
    var updateReleaseNotes by remember { mutableStateOf("") }
    var updateUrl by remember { mutableStateOf("https://") }
    var isMandatoryUpdate by remember { mutableStateOf(false) }

    val noticePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                noticeImageBase64 = ImageAttachmentUtils.encodeUriToBase64(context, uri)
            }
        }
    }

    val messagePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                messageImageBase64 = ImageAttachmentUtils.encodeUriToBase64(context, uri)
            }
        }
    }

    val usersList = (usersState as? FirestoreUiState.Success)?.data ?: emptyList()
    val updatesList = (appUpdatesState as? FirestoreUiState.Success)?.data ?: emptyList()
    val totalCount = usersList.size
    val activeCount = usersList.count { it.accountEnabled }
    val disabledCount = usersList.count { !it.accountEnabled }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = strings.adminDashboardTitle,
                        tint = weatherColors.oceanBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.adminDashboardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_admin_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                }
            }

            if (actionFeedback != null) {
                val feedbackText = when (actionFeedback) {
                    "published" -> strings.publishedSuccess
                    "sent" -> strings.messageSentSuccess
                    "update_published" -> strings.updatePublishedSuccess
                    else -> actionFeedback
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = weatherColors.forestGreen.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, weatherColors.forestGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = feedbackText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearFeedback) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(520.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 0. User Count Overview Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminStatCard(
                            label = strings.totalUsersLabel,
                            count = totalCount,
                            accent = weatherColors.oceanBlue,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = strings.activeUsersLabel,
                            count = activeCount,
                            accent = weatherColors.forestGreen,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = strings.disabledUsersLabel,
                            count = disabledCount,
                            accent = weatherColors.earthBrown,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 1. Publish Public Announcement / Notice (with Photo Picker)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, weatherColors.oceanBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = weatherColors.oceanBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.publishAnnouncementTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedTextField(
                                value = noticeTitle,
                                onValueChange = { noticeTitle = it },
                                label = { Text(strings.announcementTitleHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_notice_title_input")
                            )
                            OutlinedTextField(
                                value = noticeBody,
                                onValueChange = { noticeBody = it },
                                label = { Text(strings.announcementBodyHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_notice_body_input")
                            )

                            PhotoAttachmentPickerRow(
                                imageBase64 = noticeImageBase64,
                                strings = strings,
                                attachTag = "admin_notice_attach_photo",
                                removeTag = "admin_notice_remove_photo",
                                onAttachClick = {
                                    noticePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemoveClick = { noticeImageBase64 = null }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.urgentNoticeToggle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = isUrgentNotice,
                                    onCheckedChange = { isUrgentNotice = it },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_notice_urgent_switch")
                                )
                            }
                            Button(
                                onClick = {
                                    if (noticeTitle.isNotBlank() && noticeBody.isNotBlank()) {
                                        onPublishAnnouncement(
                                            noticeTitle.trim(),
                                            noticeBody.trim(),
                                            noticeImageBase64,
                                            isUrgentNotice
                                        ) {
                                            noticeTitle = ""
                                            noticeBody = ""
                                            noticeImageBase64 = null
                                            isUrgentNotice = false
                                        }
                                    }
                                },
                                enabled = noticeTitle.isNotBlank() && noticeBody.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_publish_notice_button")
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.publishButton)
                            }
                        }
                    }
                }

                // 2. Send Message to All Users or Specific Individual User (with Photo Picker)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, weatherColors.forestGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = weatherColors.forestGreen)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.sendMessageTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "${strings.recipientLabel}: $selectedRecipientLabel",
                                style = MaterialTheme.typography.labelLarge,
                                color = weatherColors.forestGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedRecipientUid == "ALL",
                                    onClick = {
                                        selectedRecipientUid = "ALL"
                                        selectedRecipientLabel = strings.recipientAllUsers
                                    },
                                    label = { Text(strings.recipientAllUsers) }
                                )
                                usersList.forEach { user ->
                                    val label = user.displayName.ifBlank { user.email }
                                    FilterChip(
                                        selected = selectedRecipientUid == user.userId,
                                        onClick = {
                                            selectedRecipientUid = user.userId
                                            selectedRecipientLabel = label
                                        },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = messageTitle,
                                onValueChange = { messageTitle = it },
                                label = { Text(strings.messageTitleHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_message_title_input")
                            )
                            OutlinedTextField(
                                value = messageBody,
                                onValueChange = { messageBody = it },
                                label = { Text(strings.messageBodyHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_message_body_input")
                            )

                            PhotoAttachmentPickerRow(
                                imageBase64 = messageImageBase64,
                                strings = strings,
                                attachTag = "admin_message_attach_photo",
                                removeTag = "admin_message_remove_photo",
                                onAttachClick = {
                                    messagePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemoveClick = { messageImageBase64 = null }
                            )

                            Button(
                                onClick = {
                                    if (messageTitle.isNotBlank() && messageBody.isNotBlank()) {
                                        onSendMessage(
                                            selectedRecipientUid,
                                            selectedRecipientLabel,
                                            messageTitle.trim(),
                                            messageBody.trim(),
                                            messageImageBase64
                                        ) {
                                            messageTitle = ""
                                            messageBody = ""
                                            messageImageBase64 = null
                                        }
                                    }
                                },
                                enabled = messageTitle.isNotBlank() && messageBody.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = weatherColors.forestGreen,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_send_message_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.sendMessageButton)
                            }
                        }
                    }
                }

                // 3. Publish App Update to Users
                item {
                    val parsedVersionCode = updateVersionCodeText.trim().toLongOrNull() ?: 0L
                    val canPublishUpdate = updateVersionName.isNotBlank() &&
                        parsedVersionCode in 1L..1_000_000L &&
                        updateReleaseNotes.isNotBlank() &&
                        updateUrl.trim().startsWith("https://") &&
                        updateUrl.trim().length >= 12

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, weatherColors.earthBrown.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = weatherColors.earthBrown)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.publishAppUpdateTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = updateVersionName,
                                    onValueChange = { updateVersionName = it },
                                    label = { Text(strings.updateVersionNameHint) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("admin_update_version_name_input")
                                )
                                OutlinedTextField(
                                    value = updateVersionCodeText,
                                    onValueChange = { input ->
                                        updateVersionCodeText = input.filter { it.isDigit() }
                                    },
                                    label = { Text(strings.updateVersionCodeHint) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_update_version_code_input")
                                )
                            }
                            OutlinedTextField(
                                value = updateUrl,
                                onValueChange = { updateUrl = it },
                                label = { Text(strings.updateUrlHint) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_update_url_input")
                            )
                            OutlinedTextField(
                                value = updateReleaseNotes,
                                onValueChange = { updateReleaseNotes = it },
                                label = { Text(strings.updateReleaseNotesHint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_update_notes_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.mandatoryUpdateToggle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = isMandatoryUpdate,
                                    onCheckedChange = { isMandatoryUpdate = it },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_update_mandatory_switch")
                                )
                            }
                            Button(
                                onClick = {
                                    if (canPublishUpdate) {
                                        onPublishAppUpdate(
                                            updateVersionName.trim(),
                                            parsedVersionCode,
                                            updateReleaseNotes.trim(),
                                            updateUrl.trim(),
                                            isMandatoryUpdate
                                        ) {
                                            updateVersionName = ""
                                            updateReleaseNotes = ""
                                            isMandatoryUpdate = false
                                        }
                                    }
                                },
                                enabled = canPublishUpdate,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = weatherColors.earthBrown,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_publish_update_button")
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.publishUpdateButton)
                            }

                            if (updatesList.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                updatesList.take(3).forEach { upd ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "v${upd.versionName} (#${upd.versionCode})",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = upd.releaseNotes,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteAppUpdate(upd.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.deleteLabel,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Registered User Accounts + Enable/Disable Switch + 1-Tap Direct Message
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${strings.userManagementTitle} ($totalCount)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                when (usersState) {
                    is FirestoreUiState.Loading -> item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.Center
                        ) { CircularProgressIndicator() }
                    }
                    is FirestoreUiState.Error -> item {
                        Text(
                            text = usersState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is FirestoreUiState.Success -> {
                        items(usersList, key = { it.userId }) { user ->
                            val isSelf = user.userId == currentAdminUid
                            val userLabel = user.displayName.ifBlank { user.email }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (user.accountEnabled) MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    else weatherColors.warningColor.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = userLabel,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = user.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        Text(
                                            text = if (user.accountEnabled) strings.accountActiveBadge else strings.accountDisabledBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (user.accountEnabled) weatherColors.forestGreen else weatherColors.warningColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        TextButton(
                                            onClick = {
                                                selectedRecipientUid = user.userId
                                                selectedRecipientLabel = userLabel
                                                scope.launch {
                                                    listState.animateScrollToItem(2)
                                                }
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("admin_direct_msg_${user.userId}")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = strings.sendDirectMessageShort,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.sendDirectMessageShort, maxLines = 1)
                                        }

                                        Switch(
                                            checked = user.accountEnabled,
                                            enabled = !isSelf,
                                            onCheckedChange = { checked ->
                                                onToggleUserEnabled(user.userId, checked)
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("admin_user_switch_${user.userId}")
                                        )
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

@Composable
private fun PhotoAttachmentPickerRow(
    imageBase64: String?,
    strings: LocalizedStrings,
    attachTag: String,
    removeTag: String,
    onAttachClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    val previewBitmap = remember(imageBase64) {
        ImageAttachmentUtils.decodeBase64ToImageBitmap(imageBase64)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onAttachClick,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag(attachTag)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.attachPhotoButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (imageBase64 != null) {
                TextButton(
                    onClick = onRemoveClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(removeTag)
                ) {
                    Text(strings.removePhotoButton, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap,
                contentDescription = strings.photoAttachedLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
