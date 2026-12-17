package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AlooshGradients
import com.example.ui.theme.FloodlightCyan
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceElevated
import com.example.ui.theme.StadiumSurfaceVariant
import com.example.ui.theme.StreamUrlTextStyle

@Composable
fun CustomStreamDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onPlayStream: (url: String, title: String) -> Unit,
) {
    var streamUrl by rememberSaveable { mutableStateOf("") }
    var streamTitle by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StadiumSurface,
        title = {
            Text(
                text = stringResource(R.string.custom_stream_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = streamTitle,
                    onValueChange = { streamTitle = it },
                    label = { Text(stringResource(R.string.custom_stream_label_hint)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = StadiumSurfaceVariant.copy(alpha = 0.65f),
                        unfocusedContainerColor = StadiumSurfaceElevated.copy(alpha = 0.55f),
                        focusedBorderColor = PitchEmerald,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_stream_title_input"),
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text(stringResource(R.string.custom_stream_hint)) },
                        placeholder = {
                            Text(
                                text = "https://example.com/live/stream.m3u8",
                                style = StreamUrlTextStyle,
                            )
                        },
                        textStyle = StreamUrlTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { err ->
                            { Text(text = err, color = MaterialTheme.colorScheme.error) }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = StadiumSurfaceVariant.copy(alpha = 0.65f),
                            unfocusedContainerColor = StadiumSurfaceElevated.copy(alpha = 0.55f),
                            focusedBorderColor = FloodlightCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_stream_url_input"),
                    )
                }

                // Quick sample stream pills for easy testing
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = {
                            streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
                            if (streamTitle.isBlank()) streamTitle = "قناة تجربة Mux HD"
                        },
                        label = { Text("بث تجريبي Mux") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = FloodlightCyan.copy(alpha = 0.12f),
                            labelColor = FloodlightCyan,
                        ),
                        border = BorderStroke(1.dp, FloodlightCyan.copy(alpha = 0.35f)),
                    )
                    AssistChip(
                        onClick = {
                            streamUrl =
                                "https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8"
                            if (streamTitle.isBlank()) streamTitle = "بث مباشر Akamai"
                        },
                        label = { Text("بث مباشر Akamai") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = PitchEmerald.copy(alpha = 0.12f),
                            labelColor = PitchEmerald,
                        ),
                        border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.35f)),
                    )
                }
            }
        },
        confirmButton = {
            Surface(
                onClick = { onPlayStream(streamUrl, streamTitle) },
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("confirm_custom_stream_button"),
            ) {
                Box(
                    modifier = Modifier
                        .background(AlooshGradients.PrimaryCta)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.play_now),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
