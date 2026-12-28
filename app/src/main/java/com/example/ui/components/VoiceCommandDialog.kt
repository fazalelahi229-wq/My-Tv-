package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.model.AppLanguage
import com.example.data.model.Channel
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuthAmber
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PakistanEmerald
import com.example.ui.theme.SignalCyan
import com.example.voice.VoiceCommandMatcher
import kotlinx.coroutines.delay

sealed interface VoiceDialogState {
    data object Idle : VoiceDialogState
    data class Listening(val partialText: String = "") : VoiceDialogState
    data class Matched(val channel: Channel, val spokenText: String) : VoiceDialogState
    data class NoMatch(val spokenText: String) : VoiceDialogState
    data object PermissionDenied : VoiceDialogState
    data object Unavailable : VoiceDialogState
    data class Error(val detail: String) : VoiceDialogState
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceCommandDialog(
    channels: List<Channel>,
    language: AppLanguage,
    onChannelMatched: (Channel) -> Unit,
    onBackCommand: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var voiceState by remember { mutableStateOf<VoiceDialogState>(VoiceDialogState.Idle) }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun handleCommandResults(candidates: List<String>) {
        val primary = candidates.firstOrNull().orEmpty()
        if (onBackCommand != null && candidates.any { VoiceCommandMatcher.isBackCommand(it) }) {
            onDismiss()
            onBackCommand()
            return
        }
        val matched = VoiceCommandMatcher.matchChannel(candidates, channels)
        if (matched != null) {
            voiceState = VoiceDialogState.Matched(matched, primary)
        } else {
            voiceState = VoiceDialogState.NoMatch(primary)
        }
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceState = VoiceDialogState.Unavailable
            return
        }
        runCatching { recognizer?.destroy() }
        val newRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = newRecognizer

        newRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                voiceState = VoiceDialogState.Listening("")
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                rmsLevel = 0f
            }

            override fun onError(error: Int) {
                rmsLevel = 0f
                voiceState = when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceDialogState.PermissionDenied
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceDialogState.Error(strings.voiceErrorGeneric)
                    else -> VoiceDialogState.Error(strings.voiceErrorGeneric)
                }
            }

            override fun onResults(results: Bundle?) {
                rmsLevel = 0f
                val matches = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.toList()
                    .orEmpty()
                if (matches.isEmpty()) {
                    voiceState = VoiceDialogState.Error(strings.voiceErrorGeneric)
                } else {
                    handleCommandResults(matches)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank() && voiceState is VoiceDialogState.Listening) {
                    voiceState = VoiceDialogState.Listening(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val localeTag = if (language == AppLanguage.URDU) "ur-PK" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.voiceListeningTitle)
        }

        voiceState = VoiceDialogState.Listening("")
        runCatching {
            newRecognizer.startListening(intent)
        }.onFailure {
            voiceState = VoiceDialogState.Unavailable
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListening()
        } else {
            voiceState = VoiceDialogState.PermissionDenied
        }
    }

    fun requestOrStart() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) {
        requestOrStart()
    }

    // Automatically open matched channel after brief visual confirmation
    LaunchedEffect(voiceState) {
        val state = voiceState
        if (state is VoiceDialogState.Matched) {
            delay(850L)
            onChannelMatched(state.channel)
            onDismiss()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recognizer?.cancel() }
            runCatching { recognizer?.destroy() }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val isListening = voiceState is VoiceDialogState.Listening
    val isMatched = voiceState is VoiceDialogState.Matched

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("voice_command_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = NavySurface,
            border = BorderStroke(
                1.5.dp,
                when {
                    isMatched -> PakistanEmerald
                    isListening -> SignalCyan.copy(alpha = 0.7f)
                    else -> MaterialTheme.colorScheme.outline
                }
            ),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.voiceCommandLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = SignalCyan,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("voice_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.cancel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Animated microphone radar ring
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isListening) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(pulseScale + (rmsLevel * 0.22f))
                                .clip(CircleShape)
                                .background(SignalCyan.copy(alpha = 0.20f))
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isMatched -> PakistanEmerald
                            isListening -> BroadcastBlue
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            2.dp,
                            when {
                                isMatched -> Color(0xFF6EE7B7)
                                isListening -> SignalCyan
                                else -> AuthAmber.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isMatched) { requestOrStart() }
                            .testTag("voice_mic_trigger")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.background(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)
                                )
                            )
                        ) {
                            Icon(
                                imageVector = when {
                                    isMatched -> Icons.Rounded.CheckCircle
                                    voiceState is VoiceDialogState.PermissionDenied ||
                                        voiceState is VoiceDialogState.Unavailable -> Icons.Rounded.MicOff
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = strings.voiceCommandLabel,
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                // Dynamic state label
                when (val current = voiceState) {
                    is VoiceDialogState.Idle,
                    is VoiceDialogState.Listening -> {
                        Text(
                            text = strings.voiceListeningTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        val partial = (current as? VoiceDialogState.Listening)?.partialText.orEmpty()
                        Text(
                            text = if (partial.isNotBlank()) "“$partial”" else strings.voiceHintExamples,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (partial.isNotBlank()) SignalCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    is VoiceDialogState.Matched -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ChannelLogoBadge(channel = current.channel, size = 40.dp)
                            Column {
                                Text(
                                    text = strings.voiceOpeningPrefix,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF6EE7B7)
                                )
                                Text(
                                    text = current.channel.displayName(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is VoiceDialogState.NoMatch -> {
                        Text(
                            text = "${strings.voiceNoMatchPrefix} “${current.spokenText}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AuthAmber,
                            textAlign = TextAlign.Center
                        )
                        RetryVoiceButton(label = strings.voiceTryAgain, onClick = { requestOrStart() })
                    }

                    is VoiceDialogState.PermissionDenied -> {
                        Text(
                            text = strings.voicePermissionDenied,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AuthAmber,
                            textAlign = TextAlign.Center
                        )
                        RetryVoiceButton(label = strings.retry, onClick = { requestOrStart() })
                    }

                    is VoiceDialogState.Unavailable -> {
                        Text(
                            text = strings.voiceUnavailable,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    is VoiceDialogState.Error -> {
                        Text(
                            text = current.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AuthAmber,
                            textAlign = TextAlign.Center
                        )
                        RetryVoiceButton(label = strings.voiceTryAgain, onClick = { requestOrStart() })
                    }
                }

                // Quick voice command chips (works instantly even if mic service is unavailable)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.voiceQuickCommandsTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            strings.voiceExample1,
                            strings.voiceExample2,
                            strings.voiceExample3
                        ).forEach { phrase ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, SignalCyan.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { handleCommandResults(listOf(phrase)) }
                            ) {
                                Text(
                                    text = phrase,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SignalCyan,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun RetryVoiceButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label)
    }
}
