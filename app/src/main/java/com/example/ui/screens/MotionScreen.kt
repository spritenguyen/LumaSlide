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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ScheduleResolver
import com.example.data.model.TransitionType
import com.example.ui.MainUiState
import com.example.ui.components.OneUiDivider
import com.example.ui.components.OneUiLargeHeader
import com.example.ui.components.OneUiPhonePreviewStage
import com.example.ui.components.OneUiSectionCard
import com.example.ui.components.OneUiSectionHeader
import com.example.ui.components.OneUiSliderRow
import com.example.ui.components.OneUiSwitchRow
import kotlin.math.roundToInt

@Composable
fun MotionScreen(
    uiState: MainUiState,
    onSelectTransition: (TransitionType) -> Unit,
    onDurationChange: (Int) -> Unit,
    onDimChange: (Float) -> Unit,
    onScrimToggle: (Boolean) -> Unit,
    onLockExtraDimToggle: (Boolean) -> Unit,
    onParallaxToggle: (Boolean) -> Unit,
    onMaterialYouToggle: (Boolean) -> Unit,
    onTestTransition: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val effectiveDim = ScheduleResolver.effectiveDimAmount(
        settings = settings,
        isKeyguardLocked = uiState.previewLockScreenMode
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiLargeHeader(
                    title = stringResource(R.string.motion_title),
                    subtitle = stringResource(R.string.motion_subtitle)
                )
            }
        }

        // Compact live transition & readability test strip
        item {
            OneUiSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OneUiPhonePreviewStage(
                        currentSlide = uiState.currentPreviewSlide,
                        transitionType = settings.transitionType,
                        transitionDurationMs = settings.transitionDurationMs,
                        effectiveDimAmount = effectiveDim,
                        topBottomScrimEnabled = settings.topBottomScrimEnabled,
                        isLockScreenMock = uiState.previewLockScreenMode,
                        onTapPreview = onTestTransition,
                        modifier = Modifier.width(106.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = transitionTitle(settings.transitionType),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${settings.transitionDurationMs}ms • Tối phủ ${(effectiveDim * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = onTestTransition,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("motion_test_transition_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.studio_btn_next_slide))
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiSectionHeader(stringResource(R.string.motion_section_transition))
            }
        }

        item {
            OneUiSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                TransitionOptionRow(
                    title = stringResource(R.string.motion_crossfade),
                    subtitle = stringResource(R.string.motion_crossfade_desc),
                    icon = Icons.Rounded.AutoAwesomeMotion,
                    selected = settings.transitionType == TransitionType.CROSSFADE,
                    onClick = { onSelectTransition(TransitionType.CROSSFADE) },
                    testTag = "transition_option_crossfade"
                )
                OneUiDivider()
                TransitionOptionRow(
                    title = stringResource(R.string.motion_slide),
                    subtitle = stringResource(R.string.motion_slide_desc),
                    icon = Icons.Rounded.Swipe,
                    selected = settings.transitionType == TransitionType.SLIDE_PUSH,
                    onClick = { onSelectTransition(TransitionType.SLIDE_PUSH) },
                    testTag = "transition_option_slide"
                )
                OneUiDivider()
                TransitionOptionRow(
                    title = stringResource(R.string.motion_zoom),
                    subtitle = stringResource(R.string.motion_zoom_desc),
                    icon = Icons.Rounded.ZoomIn,
                    selected = settings.transitionType == TransitionType.ZOOM_FADE,
                    onClick = { onSelectTransition(TransitionType.ZOOM_FADE) },
                    testTag = "transition_option_zoom"
                )
                OneUiDivider()
                TransitionOptionRow(
                    title = stringResource(R.string.motion_blur),
                    subtitle = stringResource(R.string.motion_blur_desc),
                    icon = Icons.Rounded.BlurOn,
                    selected = settings.transitionType == TransitionType.SOFT_BLUR,
                    onClick = { onSelectTransition(TransitionType.SOFT_BLUR) },
                    testTag = "transition_option_blur"
                )
                OneUiDivider()
                OneUiSliderRow(
                    title = stringResource(R.string.motion_duration_label),
                    valueLabel = String.format("%.1fs", settings.transitionDurationMs / 1000f),
                    value = settings.transitionDurationMs.toFloat(),
                    valueRange = 400f..2000f,
                    steps = 15,
                    onValueChange = { onDurationChange((it / 100f).roundToInt() * 100) },
                    testTag = "motion_duration_slider"
                )
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                OneUiSectionHeader(stringResource(R.string.motion_section_oneui))
            }
        }

        item {
            OneUiSectionCard(modifier = Modifier.widthIn(max = 600.dp)) {
                OneUiSliderRow(
                    title = stringResource(R.string.motion_dim_label),
                    subtitle = stringResource(R.string.motion_dim_desc),
                    valueLabel = "${(settings.dimAmount * 100).roundToInt()}%",
                    value = settings.dimAmount,
                    valueRange = 0f..0.55f,
                    onValueChange = onDimChange,
                    testTag = "motion_dim_slider"
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = stringResource(R.string.motion_scrim_title),
                    subtitle = stringResource(R.string.motion_scrim_desc),
                    checked = settings.topBottomScrimEnabled,
                    onCheckedChange = onScrimToggle,
                    icon = Icons.Rounded.Gradient,
                    testTag = "motion_scrim_switch"
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = stringResource(R.string.motion_lock_extra_dim_title),
                    subtitle = stringResource(R.string.motion_lock_extra_dim_desc),
                    checked = settings.lockScreenExtraDimEnabled,
                    onCheckedChange = onLockExtraDimToggle,
                    icon = Icons.Rounded.Lock,
                    testTag = "motion_lock_dim_switch"
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = stringResource(R.string.motion_parallax_title),
                    subtitle = stringResource(R.string.motion_parallax_desc),
                    checked = settings.parallaxEnabled,
                    onCheckedChange = onParallaxToggle,
                    icon = Icons.Rounded.Contrast,
                    testTag = "motion_parallax_switch"
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = stringResource(R.string.motion_material_you_title),
                    subtitle = stringResource(R.string.motion_material_you_desc),
                    checked = settings.materialYouSyncOnAlbumChange,
                    onCheckedChange = onMaterialYouToggle,
                    icon = Icons.Rounded.Palette,
                    testTag = "motion_material_you_switch"
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun TransitionOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = if (selected) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            } else null
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RadioButton(
            selected = selected,
            onClick = onClick
        )
    }
}

@Composable
private fun transitionTitle(type: TransitionType): String = when (type) {
    TransitionType.CROSSFADE -> stringResource(R.string.motion_crossfade)
    TransitionType.SLIDE_PUSH -> stringResource(R.string.motion_slide)
    TransitionType.ZOOM_FADE -> stringResource(R.string.motion_zoom)
    TransitionType.SOFT_BLUR -> stringResource(R.string.motion_blur)
}
