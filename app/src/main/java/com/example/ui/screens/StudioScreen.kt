package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SchedulePeriod
import com.example.data.model.ScheduleResolver
import com.example.ui.MainUiState
import com.example.ui.components.OneUiLargeHeader
import com.example.ui.components.OneUiPhonePreviewStage
import com.example.ui.components.OneUiSectionCard
import com.example.ui.theme.LocalLumaColors
import com.example.wallpaper.WallpaperSystemHelper

@Composable
fun StudioScreen(
    uiState: MainUiState,
    onSetPreviewLockMode: (Boolean) -> Unit,
    onTriggerNextSlide: () -> Unit,
    onApplyLiveWallpaper: () -> Unit,
    onOpenAlbumsTab: () -> Unit,
    onPostMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lumaColors = LocalLumaColors.current

    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val effectiveDim = ScheduleResolver.effectiveDimAmount(
        settings = uiState.settings,
        isKeyguardLocked = uiState.previewLockScreenMode
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiLargeHeader(
                    title = stringResource(R.string.studio_title),
                    subtitle = stringResource(R.string.studio_subtitle),
                    badge = {
                        StatusEngineBadge(
                            isActive = uiState.isLiveWallpaperActive,
                            isBatteryGuardActive = uiState.isBatteryGuardActive
                        )
                    }
                )
            }
        }

        // Interactive One UI 6.1 Live Preview Stage
        item {
            OneUiSectionCard(
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_preview_mode_toggle")
                    ) {
                        SegmentedButton(
                            selected = uiState.previewLockScreenMode,
                            onClick = { onSetPreviewLockMode(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.studio_preview_lock),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SegmentedButton(
                            selected = !uiState.previewLockScreenMode,
                            onClick = { onSetPreviewLockMode(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.studio_preview_home),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    OneUiPhonePreviewStage(
                        currentSlide = uiState.currentPreviewSlide,
                        transitionType = uiState.settings.transitionType,
                        transitionDurationMs = uiState.settings.transitionDurationMs,
                        effectiveDimAmount = effectiveDim,
                        topBottomScrimEnabled = uiState.settings.topBottomScrimEnabled,
                        isLockScreenMock = uiState.previewLockScreenMode,
                        onTapPreview = onTriggerNextSlide,
                        modifier = Modifier.width(196.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onTriggerNextSlide,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("studio_next_slide_button"),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.studio_btn_next_slide),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onApplyLiveWallpaper,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(52.dp)
                                .testTag("apply_live_wallpaper_button"),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = if (uiState.isLiveWallpaperActive) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Wallpaper
                                },
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.isLiveWallpaperActive) {
                                    stringResource(R.string.studio_btn_applied)
                                } else {
                                    stringResource(R.string.studio_btn_apply)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Active Source & Schedule Telemetry Card
        item {
            val activeAlbum = uiState.effectiveAlbum
            val period = uiState.currentSchedulePeriod
            OneUiSectionCard(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .testTag("studio_active_source_card")
                    .clickable(onClick = onOpenAlbumsTab)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (uiState.settings.dayNightScheduleEnabled) {
                                    if (period == SchedulePeriod.DAY) lumaColors.dayContainer else lumaColors.nightContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                !uiState.settings.dayNightScheduleEnabled -> Icons.Rounded.PhotoLibrary
                                period == SchedulePeriod.DAY -> Icons.Rounded.WbSunny
                                else -> Icons.Rounded.DarkMode
                            },
                            contentDescription = null,
                            tint = when {
                                !uiState.settings.dayNightScheduleEnabled -> MaterialTheme.colorScheme.onPrimaryContainer
                                period == SchedulePeriod.DAY -> lumaColors.dayAccent
                                else -> lumaColors.nightAccent
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.studio_card_active_source),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = activeAlbum?.album?.name ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val slideCountLabel = stringResource(
                            R.string.albums_slide_count,
                            activeAlbum?.slides?.size ?: 0
                        )
                        val scheduleTag = if (uiState.settings.dayNightScheduleEnabled) {
                            if (period == SchedulePeriod.DAY) {
                                stringResource(R.string.studio_card_schedule_day)
                            } else {
                                stringResource(R.string.studio_card_schedule_night)
                            }
                        } else {
                            "${uiState.devicePowerStatus.batteryPercent}% pin"
                        }
                        Text(
                            text = "$slideCountLabel • $scheduleTag",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // One UI 6.1 Quick Settings Tile Card
        item {
            OneUiSectionCard(
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(lumaColors.batteryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = lumaColors.batteryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.studio_card_quick_tile_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.studio_card_quick_tile_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val addedMsg = stringResource(R.string.studio_tile_added_toast)
                    val manualHint = stringResource(R.string.studio_tile_manual_hint)
                    FilledTonalButton(
                        onClick = {
                            WallpaperSystemHelper.requestAddQuickSettingsTile(
                                context = context,
                                onSupportedRequested = { onPostMessage(addedMsg) },
                                onFallbackManualHint = { onPostMessage(manualHint) }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("request_qs_tile_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.studio_btn_request_tile))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun StatusEngineBadge(
    isActive: Boolean,
    isBatteryGuardActive: Boolean
) {
    val lumaColors = LocalLumaColors.current
    val (bg, fg, icon, text) = when {
        isBatteryGuardActive -> Quad(
            lumaColors.warningContainer,
            lumaColors.warningAccent,
            Icons.Rounded.BatterySaver,
            stringResource(R.string.studio_status_power_save)
        )
        isActive -> Quad(
            lumaColors.batteryContainer,
            lumaColors.batteryAccent,
            Icons.Rounded.Bolt,
            stringResource(R.string.studio_status_active)
        )
        else -> Quad(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.Wallpaper,
            stringResource(R.string.studio_status_inactive)
        )
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
