package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.StreamQuality
import com.example.data.model.UserPlaybackPreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.PakistanEmerald
import com.example.ui.theme.PakistanEmeraldContainer
import com.example.ui.theme.SignalCyan

@Composable
fun SettingsScreen(
    preferences: UserPlaybackPreferences,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectQuality: (StreamQuality) -> Unit,
    onAutoPlayChange: (Boolean) -> Unit,
    onRememberChannelChange: (Boolean) -> Unit,
    onMutedDefaultChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }

        // Language Section (Urdu Default RTL / English LTR)
        item {
            SettingsCard(
                title = strings.languageSection,
                icon = Icons.Rounded.Language
            ) {
                LanguageOptionRow(
                    title = "اردو (Urdu)",
                    subtitle = strings.languageUrduDesc,
                    selected = preferences.language == AppLanguage.URDU,
                    onClick = { onSelectLanguage(AppLanguage.URDU) },
                    testTag = "select_language_ur"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LanguageOptionRow(
                    title = "English",
                    subtitle = strings.languageEnglishDesc,
                    selected = preferences.language == AppLanguage.ENGLISH,
                    onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                    testTag = "select_language_en"
                )
            }
        }

        // Stream Quality / Internet Speed Section
        item {
            SettingsCard(
                title = strings.defaultQualityTitle,
                subtitle = strings.defaultQualityDesc,
                icon = Icons.Rounded.Speed
            ) {
                StreamQuality.entries.forEachIndexed { idx, quality ->
                    val selected = preferences.streamQuality == quality
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectQuality(quality) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("quality_option_${quality.key}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectQuality(quality) },
                            colors = RadioButtonDefaults.colors(selectedColor = SignalCyan)
                        )
                        Text(
                            text = strings.qualityName(quality),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = PakistanEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < StreamQuality.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }

        // Playback Preferences
        item {
            SettingsCard(
                title = strings.playbackSection,
                icon = Icons.Rounded.PlayCircle
            ) {
                TogglePreferenceRow(
                    title = strings.autoPlayTitle,
                    subtitle = strings.autoPlayDesc,
                    checked = preferences.autoPlayOnOpen,
                    onCheckedChange = onAutoPlayChange,
                    testTag = "toggle_autoplay"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TogglePreferenceRow(
                    title = strings.rememberChannelTitle,
                    subtitle = strings.rememberChannelDesc,
                    checked = preferences.rememberLastChannel,
                    onCheckedChange = onRememberChannelChange,
                    testTag = "toggle_remember_channel"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TogglePreferenceRow(
                    title = strings.rememberMutedTitle,
                    subtitle = strings.rememberMutedDesc,
                    checked = preferences.isMuted,
                    onCheckedChange = onMutedDefaultChange,
                    testTag = "toggle_start_muted"
                )
            }
        }

        // Legal & Streaming Compliance Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = PakistanEmeraldContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, PakistanEmerald.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.legalSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF6EE7B7),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = strings.legalBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SignalCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun LanguageOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = SignalCyan)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TogglePreferenceRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
