package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChannelGroup
import com.example.model.SportsChannel

@Composable
fun ChannelsSection(
    channels: List<SportsChannel>,
    allChannelsCount: Int,
    selectedGroup: ChannelGroup?,
    searchQuery: String,
    m3uUrlInput: String,
    isImportingM3u: Boolean,
    m3uImportError: String?,
    hasImportedChannels: Boolean,
    activeChannelId: String?,
    onPlayBein1Quick: () -> Unit,
    onM3uUrlInputChange: (String) -> Unit,
    onSubmitM3uUrl: () -> Unit,
    onImportM3uFile: () -> Unit,
    onClearImportedChannels: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectGroup: (ChannelGroup?) -> Unit,
    onSelectChannel: (SportsChannel) -> Unit,
    onEditChannelUrl: (SportsChannel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasMultipleGroups = channels.map { it.group }.distinct().size > 1

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("channels_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        // 1. Featured beIN SPORTS 1 Hero Showcase
        item(key = "bein_hero_card") {
            BeinSportsHeroCard(
                channelsCount = allChannelsCount,
                onPlayBein1 = onPlayBein1Quick,
            )
        }

        // 2. Dedicated Add M3U Link Panel
        item(key = "add_m3u_panel") {
            AddM3uLinkCard(
                urlInput = m3uUrlInput,
                isImporting = isImportingM3u,
                errorMessage = m3uImportError,
                hasImportedChannels = hasImportedChannels,
                onUrlChange = onM3uUrlInputChange,
                onSubmitUrl = onSubmitM3uUrl,
                onImportFile = onImportM3uFile,
                onClearImported = onClearImportedChannels,
            )
        }

        // 3. Channel Search Bar
        item(key = "channel_search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_search_input"),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "بحث",
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "مسح البحث",
                            )
                        }
                    }
                },
                placeholder = {
                    Text("ابحث في القنوات ($allChannelsCount)...")
                },
                shape = MaterialTheme.shapes.medium,
            )
        }

        // 4. Optional group filter chips when user adds other M3U categories
        if (hasMultipleGroups || selectedGroup != null) {
            item(key = "channel_group_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedGroup == null,
                        onClick = { onSelectGroup(null) },
                        label = { Text("${stringResource(R.string.tab_all)} ($allChannelsCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("channel_group_all"),
                    )
                    ChannelGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { onSelectGroup(if (selectedGroup == group) null else group) },
                            label = { Text(group.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(group.accentHex).copy(alpha = 0.24f),
                                selectedLabelColor = Color(group.accentHex),
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("channel_group_${group.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // 5. Channel list or empty search state
        if (channels.isEmpty()) {
            item(key = "channels_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "لا توجد قنوات مطابقة للبحث",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(channels, key = { it.id }) { channel ->
                ChannelCard(
                    channel = channel,
                    isActive = channel.id == activeChannelId,
                    onClick = { onSelectChannel(channel) },
                    onEditClick = { onEditChannelUrl(channel) },
                )
            }
        }
    }
}

@Composable
private fun BeinSportsHeroCard(
    channelsCount: Int,
    onPlayBein1: () -> Unit,
) {
    val beinPurple = Color(0xFF7C3AED)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bein_hero_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    beinPurple.copy(alpha = 0.7f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                ),
            ),
        ),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            beinPurple.copy(alpha = 0.2f),
                            MaterialTheme.colorScheme.surface,
                        ),
                    ),
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, beinPurple.copy(alpha = 0.65f)),
                modifier = Modifier.size(68.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bein_sports_1_1797091757025),
                    contentDescription = "بي إن سبورت 1",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "قنوات بي إن سبورت",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = "$channelsCount قناة جاهزة للبث المباشر",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            FilledTonalButton(
                onClick = onPlayBein1,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quick_play_bein1_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "beIN 1",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun AddM3uLinkCard(
    urlInput: String,
    isImporting: Boolean,
    errorMessage: String?,
    hasImportedChannels: Boolean,
    onUrlChange: (String) -> Unit,
    onSubmitUrl: () -> Unit,
    onImportFile: () -> Unit,
    onClearImported: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_m3u_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "إضافة قنوات من رابط M3U",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (hasImportedChannels) {
                    TextButton(
                        onClick = onClearImported,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_imported_m3u_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "مسح القنوات المضافة",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("مسح المضافة", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = onUrlChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_m3u_url_input"),
                    singleLine = true,
                    placeholder = {
                        Text("https://example.com/channels.m3u")
                    },
                    trailingIcon = {
                        if (urlInput.isNotEmpty()) {
                            IconButton(
                                onClick = { onUrlChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "مسح الرابط",
                                )
                            }
                        }
                    },
                    isError = errorMessage != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmitUrl() }),
                    shape = MaterialTheme.shapes.small,
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSubmitUrl,
                    enabled = !isImporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("inline_add_m3u_button"),
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.add_channels_from_m3u),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onImportFile,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("import_m3u_file_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = stringResource(R.string.import_m3u_file),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.import_m3u_file),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelCard(
    channel: SportsChannel,
    isActive: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    val accent = Color(channel.group.accentHex)
    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("channel_card_${channel.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChannelLogoBadge(channel = channel)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = accent.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = channel.groupLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }

                    Text(
                        text = channel.streamFormatBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (channel.hasPlayableStream) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("edit_channel_url_${channel.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.edit_stream_link),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                shape = CircleShape,
                color = if (channel.hasPlayableStream) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (channel.hasPlayableStream) Icons.Rounded.PlayArrow else Icons.Rounded.Link,
                        contentDescription = if (channel.hasPlayableStream) {
                            stringResource(R.string.watch_live)
                        } else {
                            stringResource(R.string.assign_stream_link)
                        },
                        tint = if (channel.hasPlayableStream) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelLogoBadge(channel: SportsChannel) {
    val nameLower = channel.name.lowercase()
    val channelNumber = Regex("""\b(\d+)\b""").find(channel.name)?.groupValues?.get(1)
    val isBein1 = nameLower == "bein sports 1" || channel.id.equals("bein1", ignoreCase = true)
    val isBeinAny = "bein" in nameLower || "بي إن" in nameLower || "بي ان" in nameLower
    val isPremierSports = "premier" in nameLower

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(12.dp)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                isBein1 -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_bein_sports_1_1797091757025),
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                isPremierSports -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_premier_sports_logo_1797091758741),
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                isBeinAny -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_bein_sports_logo_1797091756767),
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (channelNumber != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF7C3AED),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp),
                        ) {
                            Text(
                                text = channelNumber,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(channel.group.accentHex).copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LiveTv,
                            contentDescription = channel.name,
                            tint = Color(channel.group.accentHex),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}
