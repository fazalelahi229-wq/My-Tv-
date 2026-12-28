package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.ChannelRegion
import com.example.data.model.StreamAuthStatus
import com.example.data.model.StreamType
import com.example.data.model.StreamValidationResult
import com.example.ui.MainUiState
import com.example.ui.ManagerFilter
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.StreamStatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuthAmber
import com.example.ui.theme.AuthAmberContainer
import com.example.ui.theme.LiveRed
import com.example.ui.theme.SignalCyan
import kotlinx.coroutines.launch

@Composable
fun ChannelManagerScreen(
    uiState: MainUiState,
    onConsumePendingEdit: () -> Unit,
    onSaveExisting: suspend (
        channelId: String,
        streamUrl: String,
        officialWebsiteUrl: String,
        streamType: StreamType,
        httpReferer: String,
        markAuthorized: Boolean,
        youtubeLiveUrl: String,
        youtubeChannelId: String
    ) -> StreamValidationResult,
    onAddCustom: suspend (
        nameEn: String,
        nameUr: String,
        shortCode: String,
        category: ChannelCategory,
        region: ChannelRegion,
        officialWebsiteUrl: String,
        streamUrl: String,
        streamType: StreamType,
        httpReferer: String,
        markAuthorized: Boolean,
        youtubeLiveUrl: String,
        youtubeChannelId: String
    ) -> StreamValidationResult,
    onDeleteCustom: (String) -> Unit,
    onResetDefault: (String) -> Unit,
    onOpenChannel: (Channel) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var filter by remember { mutableStateOf(ManagerFilter.ALL) }
    var editingChannel by remember { mutableStateOf<Channel?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.pendingEditChannelId, uiState.channels) {
        val targetId = uiState.pendingEditChannelId
        if (!targetId.isNullOrBlank()) {
            val found = uiState.channels.firstOrNull { it.id == targetId }
            if (found != null) {
                editingChannel = found
                onConsumePendingEdit()
            }
        }
    }

    val filtered = remember(uiState.channels, filter) {
        when (filter) {
            ManagerFilter.ALL -> uiState.channels
            ManagerFilter.AUTHORIZED -> uiState.channels.filter { it.isWatchableNow }
            ManagerFilter.NEEDS_CONFIG -> uiState.channels.filter { !it.hasPlayableStream }
            ManagerFilter.CUSTOM -> uiState.channels.filter { it.isCustom }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_channel_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.addChannel
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.managerTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.managerSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                val liveCount = uiState.channels.count { it.isWatchableNow }
                val configCount = uiState.channels.count { !it.hasPlayableStream }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        ManagerFilter.ALL to "${strings.filterAll} (${uiState.channels.size})",
                        ManagerFilter.AUTHORIZED to "${strings.filterAuthorized} ($liveCount)",
                        ManagerFilter.NEEDS_CONFIG to "${strings.filterNeedsConfig} ($configCount)",
                        ManagerFilter.CUSTOM to "${strings.filterCustom} (${uiState.channels.count { it.isCustom }})"
                    )
                    items(chips) { (value, label) ->
                        val selected = filter == value
                        FilterChip(
                            selected = selected,
                            onClick = { filter = value },
                            label = { Text(text = label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("manager_filter_${value.name.lowercase()}")
                        )
                    }
                }
            }

            items(
                items = filtered,
                key = { "mgr_${it.id}" }
            ) { channel ->
                ManagerChannelRow(
                    channel = channel,
                    onClick = { onOpenChannel(channel) },
                    onEdit = { editingChannel = channel }
                )
            }
        }
    }

    editingChannel?.let { channel ->
        EditChannelDialog(
            channel = channel,
            onDismiss = { editingChannel = null },
            onSave = { streamUrl, websiteUrl, streamType, referer, markAuth, ytUrl, ytId ->
                scope.launch {
                    val result = onSaveExisting(
                        channel.id,
                        streamUrl,
                        websiteUrl,
                        streamType,
                        referer,
                        markAuth,
                        ytUrl,
                        ytId
                    )
                    if (result is StreamValidationResult.Valid) {
                        editingChannel = null
                        onShowMessage(strings.savedMessage)
                    }
                }
            },
            onValidate = { streamUrl, websiteUrl, streamType, referer, markAuth, ytUrl, ytId ->
                onSaveExisting(
                    channel.id,
                    streamUrl,
                    websiteUrl,
                    streamType,
                    referer,
                    markAuth,
                    ytUrl,
                    ytId
                )
            },
            onDelete = if (channel.isCustom) {
                {
                    onDeleteCustom(channel.id)
                    editingChannel = null
                    onShowMessage(strings.deletedMessage)
                }
            } else null,
            onReset = if (!channel.isCustom) {
                {
                    onResetDefault(channel.id)
                    editingChannel = null
                    onShowMessage(strings.savedMessage)
                }
            } else null
        )
    }

    if (showAddDialog) {
        AddChannelDialog(
            onDismiss = { showAddDialog = false },
            onSubmit = { nameEn, nameUr, code, category, region, web, stream, type, referer, markAuth, ytUrl, ytId ->
                val result = onAddCustom(
                    nameEn, nameUr, code, category, region, web, stream, type, referer, markAuth, ytUrl, ytId
                )
                if (result is StreamValidationResult.Valid) {
                    showAddDialog = false
                    onShowMessage(strings.savedMessage)
                }
                result
            }
        )
    }
}

@Composable
private fun ManagerChannelRow(
    channel: Channel,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("manager_row_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChannelLogoBadge(channel = channel, size = 46.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = channel.displayName(strings.language),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (channel.isCustom) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = strings.customBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalCyan,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StreamStatusBadge(channel = channel)
                    Text(
                        text = strings.categoryLabel(channel.category),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = when {
                                channel.streamUrl.isNotBlank() -> channel.streamUrl
                                channel.youtubeLiveUrl.isNotBlank() -> channel.youtubeLiveUrl
                                else -> channel.officialWebsiteUrl.ifBlank { strings.standbyBadge }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (channel.isWatchableNow) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_channel_button_${channel.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = strings.editChannel,
                    tint = SignalCyan
                )
            }
        }
    }
}

@Composable
private fun LtrUrlField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            modifier = modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditChannelDialog(
    channel: Channel,
    onDismiss: () -> Unit,
    onSave: (String, String, StreamType, String, Boolean, String, String) -> Unit,
    onValidate: suspend (String, String, StreamType, String, Boolean, String, String) -> StreamValidationResult,
    onDelete: (() -> Unit)?,
    onReset: (() -> Unit)?
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var streamUrl by remember(channel.id) { mutableStateOf(channel.streamUrl) }
    var youtubeLiveUrl by remember(channel.id) { mutableStateOf(channel.youtubeLiveUrl) }
    var youtubeChannelId by remember(channel.id) { mutableStateOf(channel.youtubeChannelId) }
    var websiteUrl by remember(channel.id) { mutableStateOf(channel.officialWebsiteUrl) }
    var httpReferer by remember(channel.id) { mutableStateOf(channel.httpReferer) }
    var streamType by remember(channel.id) {
        mutableStateOf(
            if (channel.streamType == StreamType.NONE) StreamType.HLS else channel.streamType
        )
    }
    var markAuthorized by remember(channel.id) {
        mutableStateOf(channel.authStatus == StreamAuthStatus.PUBLIC_AUTHORIZED)
    }
    var typeExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "${strings.editChannel}: ${channel.displayName(strings.language)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AuthAmberContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, AuthAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = AuthAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.separateUrlHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }

                LtrUrlField(
                    value = youtubeLiveUrl,
                    onValueChange = {
                        youtubeLiveUrl = it
                        errorMessage = null
                    },
                    label = strings.youtubeLiveUrlLabel,
                    placeholder = "https://www.youtube.com/@handle/live",
                    modifier = Modifier.testTag("edit_youtube_url_input")
                )

                LtrUrlField(
                    value = youtubeChannelId,
                    onValueChange = { youtubeChannelId = it },
                    label = strings.youtubeChannelIdLabel,
                    placeholder = "UCxxxxxxxxxxxxxxxxxxxxxx"
                )

                LtrUrlField(
                    value = streamUrl,
                    onValueChange = {
                        streamUrl = it
                        errorMessage = null
                        if (it.contains(".mpd", ignoreCase = true)) streamType = StreamType.DASH
                        else if (it.contains(".m3u8", ignoreCase = true)) streamType = StreamType.HLS
                    },
                    label = strings.streamUrlLabel,
                    placeholder = "https://example.com/live/index.m3u8",
                    modifier = Modifier.testTag("edit_stream_url_input")
                )

                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = it }
                ) {
                    OutlinedTextField(
                        value = streamType.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.streamTypeLabel) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        listOf(StreamType.HLS, StreamType.DASH).forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    streamType = option
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                LtrUrlField(
                    value = websiteUrl,
                    onValueChange = {
                        websiteUrl = it
                        errorMessage = null
                    },
                    label = strings.websiteLabel,
                    placeholder = "https://broadcaster.example/",
                    modifier = Modifier.testTag("edit_website_url_input")
                )

                LtrUrlField(
                    value = httpReferer,
                    onValueChange = { httpReferer = it },
                    label = strings.httpRefererLabel,
                    placeholder = "https://broadcaster.example/"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { markAuthorized = !markAuthorized }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = markAuthorized,
                        onCheckedChange = { markAuthorized = it }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.authorizeToggleLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.authorizeToggleHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = LiveRed
                    )
                }

                if (onDelete != null || onReset != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveRed),
                            border = BorderStroke(1.dp, LiveRed.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.delete)
                        }
                    } else if (onReset != null) {
                        OutlinedButton(
                            onClick = onReset,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.resetDefault)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        val res = onValidate(
                            streamUrl, websiteUrl, streamType, httpReferer, markAuthorized,
                            youtubeLiveUrl, youtubeChannelId
                        )
                        when (res) {
                            is StreamValidationResult.Invalid -> {
                                errorMessage = if (strings.language == AppLanguage.URDU) {
                                    res.reasonUr
                                } else {
                                    res.reasonEn
                                }
                            }
                            else -> onSave(
                                streamUrl, websiteUrl, streamType, httpReferer, markAuthorized,
                                youtubeLiveUrl, youtubeChannelId
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("save_channel_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChannelDialog(
    onDismiss: () -> Unit,
    onSubmit: suspend (
        nameEn: String,
        nameUr: String,
        shortCode: String,
        category: ChannelCategory,
        region: ChannelRegion,
        officialWebsiteUrl: String,
        streamUrl: String,
        streamType: StreamType,
        httpReferer: String,
        markAuthorized: Boolean,
        youtubeLiveUrl: String,
        youtubeChannelId: String
    ) -> StreamValidationResult
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var nameEn by remember { mutableStateOf("") }
    var nameUr by remember { mutableStateOf("") }
    var shortCode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ChannelCategory.PAKISTANI_NEWS) }
    var region by remember { mutableStateOf(ChannelRegion.PAKISTAN) }
    var websiteUrl by remember { mutableStateOf("") }
    var youtubeLiveUrl by remember { mutableStateOf("") }
    var youtubeChannelId by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var streamType by remember { mutableStateOf(StreamType.HLS) }
    var httpReferer by remember { mutableStateOf("") }
    var markAuthorized by remember { mutableStateOf(false) }

    var catExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(strings.addChannel, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameUr,
                    onValueChange = { nameUr = it; errorMessage = null },
                    label = { Text(strings.channelNameUr) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it; errorMessage = null },
                    label = { Text(strings.channelNameEn) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_channel_name_en_input")
                )
                OutlinedTextField(
                    value = shortCode,
                    onValueChange = { shortCode = it.take(4) },
                    label = { Text(strings.channelCode) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    OutlinedTextField(
                        value = strings.categoryLabel(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.categoryLabel) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        ChannelCategory.browsingCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(strings.categoryLabel(cat)) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = region == ChannelRegion.PAKISTAN,
                        onClick = { region = ChannelRegion.PAKISTAN },
                        label = { Text(strings.regionPakistan) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = region == ChannelRegion.INTERNATIONAL,
                        onClick = { region = ChannelRegion.INTERNATIONAL },
                        label = { Text(strings.regionInternational) },
                        modifier = Modifier.weight(1f)
                    )
                }

                LtrUrlField(
                    value = youtubeLiveUrl,
                    onValueChange = { youtubeLiveUrl = it; errorMessage = null },
                    label = strings.youtubeLiveUrlLabel,
                    placeholder = "https://www.youtube.com/@handle/live"
                )

                LtrUrlField(
                    value = youtubeChannelId,
                    onValueChange = { youtubeChannelId = it },
                    label = strings.youtubeChannelIdLabel,
                    placeholder = "UCxxxxxxxxxxxxxxxxxxxxxx"
                )

                LtrUrlField(
                    value = streamUrl,
                    onValueChange = {
                        streamUrl = it
                        errorMessage = null
                        if (it.contains(".mpd", ignoreCase = true)) streamType = StreamType.DASH
                        else if (it.contains(".m3u8", ignoreCase = true)) streamType = StreamType.HLS
                    },
                    label = strings.streamUrlLabel,
                    placeholder = "https://example.com/live/index.m3u8"
                )

                LtrUrlField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it; errorMessage = null },
                    label = strings.websiteLabel,
                    placeholder = "https://broadcaster.example/"
                )

                LtrUrlField(
                    value = httpReferer,
                    onValueChange = { httpReferer = it },
                    label = strings.httpRefererLabel,
                    placeholder = "https://broadcaster.example/"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { markAuthorized = !markAuthorized }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = markAuthorized,
                        onCheckedChange = { markAuthorized = it }
                    )
                    Text(
                        text = strings.authorizeToggleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = LiveRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        val res = onSubmit(
                            nameEn,
                            nameUr,
                            shortCode,
                            category,
                            region,
                            websiteUrl,
                            streamUrl,
                            streamType,
                            httpReferer,
                            markAuthorized,
                            youtubeLiveUrl,
                            youtubeChannelId
                        )
                        if (res is StreamValidationResult.Invalid) {
                            errorMessage = if (strings.language == AppLanguage.URDU) {
                                res.reasonUr
                            } else {
                                res.reasonEn
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_add_channel_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
