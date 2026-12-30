package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CoreState
import com.example.data.model.DefaultQuickProtocols
import com.example.data.model.QuickProtocol
import com.example.ui.JarvisUiState
import com.example.ui.components.ArcReactorCore
import com.example.ui.components.HudPanel
import com.example.ui.components.SampleModeBanner
import com.example.ui.components.StatusBeaconChip
import com.example.ui.components.VoiceWaveformStrip
import com.example.ui.components.formatHudTime
import com.example.ui.theme.jarvisColors

@Composable
fun CommandDeckScreen(
    state: JarvisUiState,
    onInputChange: (String) -> Unit,
    onSendCommand: () -> Unit,
    onRunProtocol: (QuickProtocol) -> Unit,
    onCoreTap: () -> Unit,
    onAttachImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onCopiedFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val jarvis = MaterialTheme.jarvisColors
    val displayText = when {
        state.isThinking && state.streamingResponse.isNotBlank() -> state.streamingResponse
        state.isThinking -> "Synthesizing response…"
        state.latestAssistantMessage != null -> state.latestAssistantMessage.content
        else -> null
    }

    val coreBeaconColor = when (state.coreState) {
        CoreState.IDLE -> MaterialTheme.colorScheme.primary
        CoreState.LISTENING -> jarvis.onlineGreen
        CoreState.THINKING -> MaterialTheme.colorScheme.secondary
        CoreState.SPEAKING -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top Command Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "JARVIS AI",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Standing by, ${state.preferences.operatorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBeaconChip(
                    label = state.coreState.label,
                    dotColor = coreBeaconColor,
                    pulsing = state.coreState != CoreState.IDLE
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Telemetry Micro Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniTelemetryPill(
                    icon = if (state.telemetry.isCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    },
                    text = "${state.telemetry.batteryPercent}%",
                    tint = if (state.telemetry.batteryPercent < 20) {
                        MaterialTheme.colorScheme.error
                    } else {
                        jarvis.onlineGreen
                    },
                    modifier = Modifier.weight(1f)
                )
                MiniTelemetryPill(
                    icon = if (state.telemetry.isNetworkConnected) {
                        Icons.Rounded.Wifi
                    } else {
                        Icons.Rounded.WifiOff
                    },
                    text = state.telemetry.networkStatus,
                    tint = if (state.telemetry.isNetworkConnected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1.4f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!state.isLiveAiConnected) {
                SampleModeBanner(expanded = false)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Center Holographic Arc Reactor Core
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_jarvis_hud_banner_1797999123519),
                    contentDescription = stringResource(R.string.hud_banner_desc),
                    contentScale = ContentScale.Crop,
                    alpha = 0.22f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                ArcReactorCore(
                    coreState = state.coreState,
                    rmsLevel = state.voiceState.rmsDb,
                    onClick = onCoreTap
                )
            }

            VoiceWaveformStrip(
                coreState = state.coreState,
                rmsLevel = state.voiceState.rmsDb
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Live partial speech transcript
            AnimatedVisibility(
                visible = state.voiceState.isListening || state.voiceState.partialTranscript.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = jarvis.onlineContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, jarvis.onlineGreen.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = state.voiceState.partialTranscript.ifBlank { "Listening… speak your command" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Active Response Panel
            HudPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (state.isThinking) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.jarvisColors.hudBorder
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.isThinking) "TRANSMISSION LIVE" else "LAST RESPONSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isThinking) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        state.latestAssistantMessage?.let { msg ->
                            if (!state.isThinking) {
                                Text(
                                    text = formatHudTime(msg.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = jarvis.mutedText
                                )
                            }
                        }
                    }

                    if (displayText != null && !state.isThinking) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(displayText))
                                    onCopiedFeedback()
                                },
                                modifier = Modifier.testTag("copy_response_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.copy_response),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (state.voiceState.isSpeaking) {
                                        onStopSpeaking()
                                    } else {
                                        onSpeakText(displayText)
                                    }
                                },
                                modifier = Modifier.testTag("speak_response_button")
                            ) {
                                Icon(
                                    imageVector = if (state.voiceState.isSpeaking) {
                                        Icons.Rounded.Stop
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (state.voiceState.isSpeaking) {
                                        stringResource(R.string.stop_speaking)
                                    } else {
                                        stringResource(R.string.speak_response)
                                    },
                                    tint = if (state.voiceState.isSpeaking) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = displayText ?: "Ready for your command. Tap the core above to speak, attach an image, or trigger a quick protocol below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (displayText != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Tactical Protocols
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUICK PROTOCOLS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${DefaultQuickProtocols.size} READY",
                    style = MaterialTheme.typography.labelSmall,
                    color = jarvis.mutedText
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(DefaultQuickProtocols, key = { it.id }) { protocol ->
                    ProtocolActionChip(
                        protocol = protocol,
                        onClick = { onRunProtocol(protocol) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Docked Command Input Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.jarvisColors.hudBorder),
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(visible = state.attachedImageUri != null) {
                    state.attachedImageUri?.let { uriString ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            AsyncImage(
                                model = uriString,
                                contentDescription = "Attached image preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Image Attached",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Ready for sample visual preview",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onRemoveImage,
                                modifier = Modifier.testTag("remove_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.remove_image),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onAttachImage,
                        modifier = Modifier.testTag("attach_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = stringResource(R.string.attach_image),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = state.inputText,
                        onValueChange = onInputChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.command_input_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = jarvis.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSendCommand() }),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.jarvisColors.hudBorder,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_input_field")
                    )

                    val hasPayload = state.inputText.isNotBlank() || state.attachedImageUri != null
                    Surface(
                        onClick = if (hasPayload) onSendCommand else onCoreTap,
                        shape = CircleShape,
                        color = if (hasPayload) {
                            MaterialTheme.colorScheme.primary
                        } else if (state.voiceState.isListening) {
                            jarvis.onlineGreen
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(if (hasPayload) "send_command_button" else "mic_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    hasPayload -> Icons.AutoMirrored.Rounded.Send
                                    state.voiceState.isListening -> Icons.Rounded.Stop
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = when {
                                    hasPayload -> stringResource(R.string.send_command)
                                    state.voiceState.isListening -> stringResource(R.string.stop_listening)
                                    else -> stringResource(R.string.start_listening)
                                },
                                tint = if (hasPayload || state.voiceState.isListening) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTelemetryPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.jarvisColors.hudBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProtocolActionChip(
    protocol: QuickProtocol,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.jarvisColors.hudBorder),
        modifier = Modifier
            .testTag("protocol_${protocol.id}")
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .width(136.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = protocol.code,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = protocol.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
