package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AlbumWithSlides
import com.example.ui.MainUiState
import com.example.ui.components.OneUiDivider
import com.example.ui.components.OneUiLargeHeader
import com.example.ui.components.OneUiSectionCard
import com.example.ui.components.OneUiSectionHeader
import com.example.ui.components.OneUiSliderRow
import com.example.ui.components.OneUiSwitchRow
import com.example.ui.theme.LocalLumaColors
import kotlin.math.roundToInt

private val INTERVAL_OPTIONS = listOf(0, 5, 15, 30, 60, 180)

@Composable
fun SchedulePowerScreen(
    uiState: MainUiState,
    onIntervalChange: (Int) -> Unit,
    onSwitchOnUnlockToggle: (Boolean) -> Unit,
    onUnlockCooldownChange: (Int) -> Unit,
    onShuffleToggle: (Boolean) -> Unit,
    onDayNightScheduleToggle: (Boolean) -> Unit,
    onDayStartHourChange: (Int) -> Unit,
    onNightStartHourChange: (Int) -> Unit,
    onSelectDayAlbum: (Long) -> Unit,
    onSelectNightAlbum: (Long) -> Unit,
    onNightExtraDimChange: (Float) -> Unit,
    onPauseOnPowerSaveToggle: (Boolean) -> Unit,
    onLowBatteryThresholdChange: (Int) -> Unit,
    onInstantSwapLowBatteryToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val power = uiState.devicePowerStatus
    val lumaColors = LocalLumaColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiLargeHeader(
                    title = stringResource(R.string.power_title),
                    subtitle = stringResource(R.string.power_subtitle)
                )
            }
        }

        // Real-time Battery & LTPO 0-FPS Status Banner
        item {
            val statusColor = if (uiState.isBatteryGuardActive) {
                lumaColors.warningAccent
            } else {
                lumaColors.batteryAccent
            }
            val statusBg = if (uiState.isBatteryGuardActive) {
                lumaColors.warningContainer
            } else {
                lumaColors.batteryContainer
            }

            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = statusBg,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            power.isPowerSaveMode -> Icons.Rounded.BatterySaver
                            power.isCharging -> Icons.Rounded.BatteryChargingFull
                            else -> Icons.Rounded.BatteryStd
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pin hiện tại: ${power.batteryPercent}%${if (power.isCharging) " • Đang sạc" else ""}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (uiState.isBatteryGuardActive) {
                                "Bảo vệ pin đang kích hoạt: tạm đóng băng hiệu ứng chuyển cảnh"
                            } else {
                                "Event-Driven Engine sẵn sàng • 0 FPS khi ảnh đứng yên & tắt màn hình"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Triggers Section
        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiSectionHeader(stringResource(R.string.power_section_triggers))
            }
        }

        item {
            OneUiSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.power_interval_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        INTERVAL_OPTIONS.forEach { minutes ->
                            val label = when (minutes) {
                                0 -> stringResource(R.string.power_interval_manual)
                                60 -> "1 giờ"
                                180 -> "3 giờ"
                                else -> "$minutes phút"
                            }
                            FilterChip(
                                selected = settings.intervalMinutes == minutes,
                                onClick = { onIntervalChange(minutes) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("interval_chip_$minutes")
                            )
                        }
                    }
                }
                OneUiDivider()
                OneUiSwitchRow(
                    title = stringResource(R.string.power_unlock_title),
                    subtitle = stringResource(R.string.power_unlock_desc),
                    checked = settings.switchOnUnlock,
                    onCheckedChange = onSwitchOnUnlockToggle,
                    icon = Icons.Rounded.LockOpen,
                    testTag = "power_unlock_switch"
                )
                AnimatedVisibility(visible = settings.switchOnUnlock) {
                    Column {
                        OneUiDivider()
                        OneUiSliderRow(
                            title = stringResource(R.string.power_unlock_cooldown_label),
                            valueLabel = if (settings.unlockCooldownSec >= 60) {
                                "${settings.unlockCooldownSec / 60} phút"
                            } else {
                                "${settings.unlockCooldownSec} giây"
                            },
                            value = settings.unlockCooldownSec.toFloat(),
                            valueRange = 15f..300f,
                            steps = 18,
                            onValueChange = { onUnlockCooldownChange((it / 15f).roundToInt() * 15) },
                            testTag = "power_unlock_cooldown_slider"
                        )
                    }
                }
                OneUiDivider()
                OneUiSwitchRow(
                    title = stringResource(R.string.power_shuffle_title),
                    subtitle = stringResource(R.string.power_shuffle_desc),
                    checked = settings.shuffleEnabled,
                    onCheckedChange = onShuffleToggle,
                    icon = Icons.Rounded.Shuffle,
                    testTag = "power_shuffle_switch"
                )
            }
        }

        // Day & Night Album Schedule Section
        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiSectionHeader(stringResource(R.string.power_section_daynight))
            }
        }

        item {
            OneUiSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                OneUiSwitchRow(
                    title = stringResource(R.string.power_daynight_enable),
                    subtitle = stringResource(R.string.power_daynight_desc),
                    checked = settings.dayNightScheduleEnabled,
                    onCheckedChange = onDayNightScheduleToggle,
                    icon = Icons.Rounded.Schedule,
                    iconTint = lumaColors.dayAccent,
                    iconContainerColor = lumaColors.dayContainer,
                    testTag = "power_daynight_switch"
                )

                AnimatedVisibility(visible = settings.dayNightScheduleEnabled) {
                    Column {
                        OneUiDivider()
                        HourStepperRow(
                            label = stringResource(R.string.power_day_start_label),
                            hour = settings.dayStartHour,
                            icon = Icons.Rounded.WbSunny,
                            tint = lumaColors.dayAccent,
                            container = lumaColors.dayContainer,
                            onDecrement = { onDayStartHourChange((settings.dayStartHour + 23) % 24) },
                            onIncrement = { onDayStartHourChange((settings.dayStartHour + 1) % 24) },
                            testTagPrefix = "day_hour"
                        )
                        AlbumChipSelectorRow(
                            label = stringResource(R.string.power_day_album_label),
                            albums = uiState.albums,
                            selectedAlbumId = settings.dayAlbumId,
                            onSelect = onSelectDayAlbum,
                            testTagPrefix = "day_album"
                        )
                        OneUiDivider()
                        HourStepperRow(
                            label = stringResource(R.string.power_night_start_label),
                            hour = settings.nightStartHour,
                            icon = Icons.Rounded.DarkMode,
                            tint = lumaColors.nightAccent,
                            container = lumaColors.nightContainer,
                            onDecrement = { onNightStartHourChange((settings.nightStartHour + 23) % 24) },
                            onIncrement = { onNightStartHourChange((settings.nightStartHour + 1) % 24) },
                            testTagPrefix = "night_hour"
                        )
                        AlbumChipSelectorRow(
                            label = stringResource(R.string.power_night_album_label),
                            albums = uiState.albums,
                            selectedAlbumId = settings.nightAlbumId,
                            onSelect = onSelectNightAlbum,
                            testTagPrefix = "night_album"
                        )
                        OneUiDivider()
                        OneUiSliderRow(
                            title = stringResource(R.string.power_night_extra_dim),
                            valueLabel = "+${(settings.nightExtraDimAmount * 100).roundToInt()}%",
                            value = settings.nightExtraDimAmount,
                            valueRange = 0f..0.30f,
                            onValueChange = onNightExtraDimChange,
                            testTag = "night_extra_dim_slider"
                        )
                    }
                }
            }
        }

        // Smart Battery Guard Section
        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiSectionHeader(stringResource(R.string.power_section_battery))
            }
        }

        item {
            OneUiSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                OneUiSwitchRow(
                    title = stringResource(R.string.power_pause_powersave_title),
                    subtitle = stringResource(R.string.power_pause_powersave_desc),
                    checked = settings.pauseOnPowerSaveMode,
                    onCheckedChange = onPauseOnPowerSaveToggle,
                    icon = Icons.Rounded.BatterySaver,
                    iconTint = lumaColors.batteryAccent,
                    iconContainerColor = lumaColors.batteryContainer,
                    testTag = "power_pause_powersave_switch"
                )
                OneUiDivider()
                OneUiSliderRow(
                    title = stringResource(R.string.power_low_battery_label),
                    valueLabel = "${settings.lowBatteryThresholdPercent}%",
                    value = settings.lowBatteryThresholdPercent.toFloat(),
                    valueRange = 5f..40f,
                    steps = 6,
                    onValueChange = { onLowBatteryThresholdChange((it / 5f).roundToInt() * 5) },
                    testTag = "power_low_battery_slider"
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = stringResource(R.string.power_instant_swap_title),
                    subtitle = stringResource(R.string.power_instant_swap_desc),
                    checked = settings.instantSwapWhenLowBattery,
                    onCheckedChange = onInstantSwapLowBatteryToggle,
                    icon = Icons.Rounded.Bolt,
                    testTag = "power_instant_swap_switch"
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun HourStepperRow(
    label: String,
    hour: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    container: androidx.compose.ui.graphics.Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDecrement,
            modifier = Modifier.testTag("${testTagPrefix}_dec")
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Giảm 1 giờ")
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = String.format("%02d:00", hour),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        IconButton(
            onClick = onIncrement,
            modifier = Modifier.testTag("${testTagPrefix}_inc")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Tăng 1 giờ")
        }
    }
}

@Composable
private fun AlbumChipSelectorRow(
    label: String,
    albums: List<AlbumWithSlides>,
    selectedAlbumId: Long,
    onSelect: (Long) -> Unit,
    testTagPrefix: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            albums.forEach { item ->
                FilterChip(
                    selected = item.album.id == selectedAlbumId,
                    onClick = { onSelect(item.album.id) },
                    label = { Text(item.album.name) },
                    modifier = Modifier.testTag("${testTagPrefix}_${item.album.id}")
                )
            }
        }
    }
}
