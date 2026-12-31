package com.example.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Label
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.ContrastMode
import com.example.domain.model.ThemeMode
import com.example.domain.model.TimeLapseQuality
import com.example.ui.theme.AnimatedMaterialDialog
import com.example.ui.theme.ExpressiveLoadingIndicator
import com.example.ui.theme.ExpressiveSwitch
import com.example.ui.theme.StaggeredSettingsCardEntrance
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimationsEnabled
import com.example.ui.theme.rememberExpressiveMorphed
import com.example.ui.theme.rememberGroupedMorphingShape
import com.example.ui.theme.rememberMorphingCornerRadius
import com.example.ui.theme.sliderLabelTransition
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val OuterRadius = 24.dp
private val InnerRadius = 6.dp
private val GroupGap = 4.dp

private fun groupedItemShape(index: Int, count: Int): Shape {
    if (count <= 1) return RoundedCornerShape(OuterRadius)
    val top = if (index == 0) OuterRadius else InnerRadius
    val bottom = if (index == count - 1) OuterRadius else InnerRadius
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val animationsEnabled = rememberAnimationsEnabled()

    var hasPlayedCardEntrance by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(animationsEnabled) {
        if (!hasPlayedCardEntrance) {
            if (animationsEnabled) {
                delay(420L)
            }
            hasPlayedCardEntrance = true
        }
    }

    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showIntervalDialog by rememberSaveable { mutableStateOf(false) }
    var showQualityDialog by rememberSaveable { mutableStateOf(false) }
    var showClearRecentDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteAllProjectsDialog by rememberSaveable { mutableStateOf(false) }
    var licenseExpanded by rememberSaveable { mutableStateOf(false) }

    val themeLabel = when (settings.themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
    }

    val intervalLabel = stringResource(
        R.string.settings_timelapse_interval_value,
        settings.timeLapseIntervalSeconds
    )

    val qualityLabel = when (settings.timeLapseQuality) {
        TimeLapseQuality.QUALITY_720P -> stringResource(R.string.settings_timelapse_quality_720p)
        TimeLapseQuality.QUALITY_1080P -> stringResource(R.string.settings_timelapse_quality_1080p)
    }

    val defaultOpacityPercent = (settings.defaultOpacity * 100f).roundToInt()
    val opacityValueLabel = stringResource(R.string.sheet_opacity_value, defaultOpacityPercent)
    val showDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val showUpdatesSection = BuildConfig.GITHUB_REPO.isNotBlank()
    val backBtnInteraction = remember { MutableInteractionSource() }

    val openDownloadUrl: (String) -> Unit = remember(context) {
        { url ->
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            val collapsedFraction = scrollBehavior.state.collapsedFraction
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.graphicsLayer {
                            val titleScale = 1f - (collapsedFraction * 0.04f)
                            scaleX = titleScale
                            scaleY = titleScale
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                    )
                },
                navigationIcon = {
                    val backMorphed = rememberExpressiveMorphed(backBtnInteraction)
                    val backCorner = rememberMorphingCornerRadius(
                        selected = false,
                        pressed = backMorphed,
                        defaultRadius = 24.dp,
                        pressedRadius = 12.dp
                    )
                    IconButton(
                        onClick = onNavigateBack,
                        interactionSource = backBtnInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(backCorner))
                            .pressScale(backBtnInteraction)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp)
            ) {
                // 1. Appearance Section
                StaggeredSettingsCardEntrance(
                    index = 0,
                    playEntrance = !hasPlayedCardEntrance
                ) {
                    val appearanceCount = if (showDynamicColor) 3 else 2
                    SettingsSection(
                        header = stringResource(R.string.settings_section_appearance),
                        isFirst = true
                    ) {
                        // Contrast card with equal-width connected toggle segments
                        GroupedRowSurface(shape = groupedItemShape(0, appearanceCount)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_contrast),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_contrast_supporting),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                ContrastSegmentedControl(
                                    selectedMode = settings.contrastMode,
                                    onSelectMode = { mode ->
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setContrastMode(mode)
                                    }
                                )
                            }
                        }

                        SettingsActionRow(
                            title = stringResource(R.string.settings_theme),
                            supportingText = themeLabel,
                            onClick = { showThemeDialog = true },
                            index = 1,
                            count = appearanceCount,
                            testTag = "settings_theme_row"
                        )

                        if (showDynamicColor) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.settings_dynamic_color),
                                supportingText = stringResource(R.string.settings_dynamic_color_supporting),
                                checked = settings.dynamicColor,
                                onCheckedChange = { enabled ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setDynamicColor(enabled)
                                },
                                index = 2,
                                count = appearanceCount,
                                testTag = "settings_dynamic_color_row"
                            )
                        }
                    }
                }

                // 2. Trace Section
                StaggeredSettingsCardEntrance(
                    index = 1,
                    playEntrance = !hasPlayedCardEntrance
                ) {
                    SettingsSection(header = stringResource(R.string.settings_section_trace)) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_keep_screen_on),
                            supportingText = stringResource(R.string.settings_keep_screen_on_supporting),
                            checked = settings.keepScreenOn,
                            onCheckedChange = { enabled ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setKeepScreenOn(enabled)
                            },
                            index = 0,
                            count = 3,
                            testTag = "settings_keep_screen_on_row"
                        )

                        GroupedRowSurface(shape = groupedItemShape(1, 3)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_default_opacity_row")
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_default_opacity),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(
                                        R.string.settings_default_opacity_supporting,
                                        defaultOpacityPercent
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val sliderInteraction = remember { MutableInteractionSource() }
                                val sliderState = rememberSliderState(
                                    settings.defaultOpacity,
                                    0,
                                    0.1f..1.0f
                                )
                                LaunchedEffect(settings.defaultOpacity) {
                                    if (!sliderState.isDragging) {
                                        sliderState.value = settings.defaultOpacity
                                    }
                                }
                                Slider(
                                    state = sliderState,
                                    onValueChange = { newValue ->
                                        sliderState.value = newValue
                                        viewModel.setDefaultOpacity(newValue)
                                    },
                                    interactionSource = sliderInteraction,
                                    thumb = {
                                        Label(
                                            label = {
                                                PlainTooltip(
                                                    shape = RoundedCornerShape(12.dp),
                                                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                                                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                                    modifier = Modifier.sliderLabelTransition(sliderInteraction)
                                                ) {
                                                    Text(
                                                        text = opacityValueLabel,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                            },
                                            interactionSource = sliderInteraction
                                        ) {
                                            SliderDefaults.Thumb(interactionSource = sliderInteraction)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_default_opacity_slider")
                                )
                            }
                        }

                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_hide_controls_on_start),
                            supportingText = stringResource(R.string.settings_hide_controls_on_start_supporting),
                            checked = settings.hideControlsOnStart,
                            onCheckedChange = { enabled ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setHideControlsOnStart(enabled)
                            },
                            index = 2,
                            count = 3,
                            testTag = "settings_hide_controls_row"
                        )
                    }
                }

                // 3. Time-lapse Section
                StaggeredSettingsCardEntrance(
                    index = 2,
                    playEntrance = !hasPlayedCardEntrance
                ) {
                    SettingsSection(header = stringResource(R.string.settings_section_timelapse)) {
                        SettingsActionRow(
                            title = stringResource(R.string.settings_timelapse_interval),
                            supportingText = intervalLabel,
                            onClick = { showIntervalDialog = true },
                            index = 0,
                            count = 3,
                            testTag = "settings_timelapse_interval_row"
                        )

                        SettingsActionRow(
                            title = stringResource(R.string.settings_timelapse_quality),
                            supportingText = qualityLabel,
                            onClick = { showQualityDialog = true },
                            index = 1,
                            count = 3,
                            testTag = "settings_timelapse_quality_row"
                        )

                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_timelapse_include_overlay),
                            supportingText = stringResource(R.string.settings_timelapse_include_overlay_supporting),
                            checked = settings.timeLapseIncludeOverlay,
                            onCheckedChange = { enabled ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setTimeLapseIncludeOverlay(enabled)
                            },
                            index = 2,
                            count = 3,
                            testTag = "settings_timelapse_include_overlay_row"
                        )
                    }
                }

                // 4. Data Section
                StaggeredSettingsCardEntrance(
                    index = 3,
                    playEntrance = !hasPlayedCardEntrance
                ) {
                    SettingsSection(header = stringResource(R.string.settings_section_data)) {
                        SettingsActionRow(
                            title = stringResource(R.string.settings_clear_recent),
                            supportingText = stringResource(R.string.settings_clear_recent_supporting),
                            onClick = { showClearRecentDialog = true },
                            index = 0,
                            count = 2,
                            testTag = "settings_clear_recent_row"
                        )

                        SettingsActionRow(
                            title = stringResource(R.string.settings_delete_all_projects),
                            supportingText = stringResource(R.string.settings_delete_all_projects_supporting),
                            onClick = { showDeleteAllProjectsDialog = true },
                            index = 1,
                            count = 2,
                            testTag = "settings_delete_all_projects_row"
                        )
                    }
                }

                // 5. Updates Section (hidden when BuildConfig.GITHUB_REPO is blank)
                if (showUpdatesSection) {
                    StaggeredSettingsCardEntrance(
                        index = 4,
                        playEntrance = !hasPlayedCardEntrance
                    ) {
                        SettingsSection(header = stringResource(R.string.settings_section_updates)) {
                            CheckForUpdatesRow(
                                updateState = updateState,
                                onCheckClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.checkForUpdates()
                                },
                                onUpdateClick = openDownloadUrl,
                                index = 0,
                                count = 2
                            )

                            SettingsSwitchRow(
                                title = stringResource(R.string.settings_check_automatically),
                                supportingText = stringResource(R.string.settings_check_automatically_supporting),
                                checked = settings.autoCheckUpdates,
                                onCheckedChange = { enabled ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setAutoCheckUpdates(enabled)
                                },
                                index = 1,
                                count = 2,
                                testTag = "settings_auto_check_updates_row"
                            )
                        }
                    }
                }

                // 6. About Section
                StaggeredSettingsCardEntrance(
                    index = if (showUpdatesSection) 5 else 4,
                    playEntrance = !hasPlayedCardEntrance
                ) {
                    SettingsSection(header = stringResource(R.string.settings_section_about)) {
                        SettingsActionRow(
                            title = stringResource(R.string.settings_about_version),
                            supportingText = BuildConfig.VERSION_NAME,
                            onClick = {},
                            enabled = false,
                            index = 0,
                            count = 2,
                            testTag = "settings_about_version_row"
                        )

                        val licenseInteraction = remember { MutableInteractionSource() }
                        val licenseShape = rememberGroupedMorphingShape(
                            index = 1,
                            count = 2,
                            interactionSource = licenseInteraction
                        )
                        GroupedRowSurface(
                            shape = licenseShape,
                            modifier = Modifier.pressScale(licenseInteraction)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = licenseInteraction,
                                        indication = LocalIndication.current
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        licenseExpanded = !licenseExpanded
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_font_license_row")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_font_license_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_font_license_supporting),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (licenseExpanded) {
                                            Icons.Rounded.ExpandLess
                                        } else {
                                            Icons.Rounded.ExpandMore
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(
                                    visible = licenseExpanded,
                                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                                    exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_font_license_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Theme Dialog
    SingleChoiceRadioDialog(
        visible = showThemeDialog,
        title = stringResource(R.string.settings_theme),
        options = listOf(
            ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
            ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
            ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
        ),
        selected = settings.themeMode,
        onSelect = { mode ->
            viewModel.setThemeMode(mode)
            showThemeDialog = false
        },
        onDismiss = { showThemeDialog = false },
        tagPrefix = "theme_option"
    )

    // Interval Dialog
    SingleChoiceRadioDialog(
        visible = showIntervalDialog,
        title = stringResource(R.string.settings_timelapse_interval),
        options = AppSettings.SUPPORTED_INTERVALS_SECONDS.map { sec ->
            sec to stringResource(R.string.settings_timelapse_interval_value, sec)
        },
        selected = settings.timeLapseIntervalSeconds,
        onSelect = { seconds ->
            viewModel.setTimeLapseIntervalSeconds(seconds)
            showIntervalDialog = false
        },
        onDismiss = { showIntervalDialog = false },
        tagPrefix = "interval_option"
    )

    // Quality Dialog
    SingleChoiceRadioDialog(
        visible = showQualityDialog,
        title = stringResource(R.string.settings_timelapse_quality),
        options = listOf(
            TimeLapseQuality.QUALITY_720P to stringResource(R.string.settings_timelapse_quality_720p),
            TimeLapseQuality.QUALITY_1080P to stringResource(R.string.settings_timelapse_quality_1080p)
        ),
        selected = settings.timeLapseQuality,
        onSelect = { quality ->
            viewModel.setTimeLapseQuality(quality)
            showQualityDialog = false
        },
        onDismiss = { showQualityDialog = false },
        tagPrefix = "quality_option"
    )

    // Clear Recent Confirmation Dialog
    AnimatedMaterialDialog(
        visible = showClearRecentDialog,
        onDismissRequest = { showClearRecentDialog = false }
    ) {
        val confirmInteraction = remember { MutableInteractionSource() }
        val cancelInteraction = remember { MutableInteractionSource() }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 280.dp, max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.dialog_clear_recent_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.dialog_clear_recent_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    val cancelCorner = rememberMorphingCornerRadius(
                        selected = false,
                        pressed = rememberExpressiveMorphed(cancelInteraction),
                        defaultRadius = 24.dp,
                        pressedRadius = 10.dp
                    )
                    val confirmCorner = rememberMorphingCornerRadius(
                        selected = false,
                        pressed = rememberExpressiveMorphed(confirmInteraction),
                        defaultRadius = 24.dp,
                        pressedRadius = 10.dp
                    )
                    TextButton(
                        onClick = { showClearRecentDialog = false },
                        interactionSource = cancelInteraction,
                        shape = RoundedCornerShape(cancelCorner),
                        modifier = Modifier.pressScale(cancelInteraction)
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_cancel),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = {
                            viewModel.clearRecentImages()
                            showClearRecentDialog = false
                        },
                        interactionSource = confirmInteraction,
                        shape = RoundedCornerShape(confirmCorner),
                        modifier = Modifier
                            .pressScale(confirmInteraction)
                            .testTag("confirm_clear_recent_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_clear),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    // Delete All Projects Confirmation Dialog
    AnimatedMaterialDialog(
        visible = showDeleteAllProjectsDialog,
        onDismissRequest = { showDeleteAllProjectsDialog = false }
    ) {
        val confirmInteraction = remember { MutableInteractionSource() }
        val cancelInteraction = remember { MutableInteractionSource() }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 280.dp, max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_all_projects_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.dialog_delete_all_projects_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    val cancelCorner = rememberMorphingCornerRadius(
                        selected = false,
                        pressed = rememberExpressiveMorphed(cancelInteraction),
                        defaultRadius = 24.dp,
                        pressedRadius = 10.dp
                    )
                    val confirmCorner = rememberMorphingCornerRadius(
                        selected = false,
                        pressed = rememberExpressiveMorphed(confirmInteraction),
                        defaultRadius = 24.dp,
                        pressedRadius = 10.dp
                    )
                    TextButton(
                        onClick = { showDeleteAllProjectsDialog = false },
                        interactionSource = cancelInteraction,
                        shape = RoundedCornerShape(cancelCorner),
                        modifier = Modifier.pressScale(cancelInteraction)
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_cancel),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = {
                            viewModel.deleteAllProjects()
                            showDeleteAllProjectsDialog = false
                        },
                        interactionSource = confirmInteraction,
                        shape = RoundedCornerShape(confirmCorner),
                        modifier = Modifier
                            .pressScale(confirmInteraction)
                            .testTag("confirm_delete_all_projects_button")
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_delete),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContrastSegmentedControl(
    selectedMode: ContrastMode,
    onSelectMode: (ContrastMode) -> Unit
) {
    val options = listOf(
        ContrastMode.DEFAULT to stringResource(R.string.settings_contrast_default),
        ContrastMode.MEDIUM to stringResource(R.string.settings_contrast_medium),
        ContrastMode.HIGH to stringResource(R.string.settings_contrast_high)
    )
    val fontScale = LocalDensity.current.fontScale
    val stackVertically = fontScale > 1.45f

    if (stackVertically) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, (mode, label) ->
                ContrastSegmentButton(
                    mode = mode,
                    label = label,
                    selected = selectedMode == mode,
                    index = index,
                    count = options.size,
                    vertical = true,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, (mode, label) ->
                ContrastSegmentButton(
                    mode = mode,
                    label = label,
                    selected = selectedMode == mode,
                    index = index,
                    count = options.size,
                    vertical = false,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContrastSegmentButton(
    mode: ContrastMode,
    label: String,
    selected: Boolean,
    index: Int,
    count: Int,
    vertical: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isMorphed = rememberExpressiveMorphed(interactionSource)

    val outerCorner = 24.dp
    val innerCorner = 8.dp
    val activeCorner = 24.dp
    val pressedCorner = if (selected) 10.dp else 18.dp

    val targetStart = when {
        isMorphed -> pressedCorner
        selected -> activeCorner
        vertical -> if (index == 0) outerCorner else innerCorner
        else -> if (index == 0) outerCorner else innerCorner
    }
    val targetEnd = when {
        isMorphed -> pressedCorner
        selected -> activeCorner
        vertical -> if (index == 0) outerCorner else innerCorner
        else -> if (index == count - 1) outerCorner else innerCorner
    }
    val targetBottomStart = when {
        isMorphed -> pressedCorner
        selected -> activeCorner
        vertical -> if (index == count - 1) outerCorner else innerCorner
        else -> if (index == 0) outerCorner else innerCorner
    }
    val targetBottomEnd = when {
        isMorphed -> pressedCorner
        selected -> activeCorner
        vertical -> if (index == count - 1) outerCorner else innerCorner
        else -> if (index == count - 1) outerCorner else innerCorner
    }

    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val topStart by animateDpAsState(targetStart, spatialSpec, label = "seg_ts")
    val topEnd by animateDpAsState(targetEnd, spatialSpec, label = "seg_te")
    val bottomStart by animateDpAsState(targetBottomStart, spatialSpec, label = "seg_bs")
    val bottomEnd by animateDpAsState(targetBottomEnd, spatialSpec, label = "seg_be")

    val shape = RoundedCornerShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomStart = bottomStart,
        bottomEnd = bottomEnd
    )

    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "seg_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "seg_fg"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics {
                this.role = Role.RadioButton
                this.selected = selected
            }
            .testTag("contrast_option_${mode.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .pressScale(interactionSource)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun CheckForUpdatesRow(
    updateState: UpdateUiState,
    onCheckClick: () -> Unit,
    onUpdateClick: (String) -> Unit,
    index: Int,
    count: Int
) {
    val interactionSource = remember { MutableInteractionSource() }
    val enabled = updateState !is UpdateUiState.Checking
    val shape = rememberGroupedMorphingShape(
        index = index,
        count = count,
        interactionSource = interactionSource,
        enabled = enabled
    )
    val supportingText = when (updateState) {
        UpdateUiState.Idle -> stringResource(R.string.settings_check_for_updates_supporting)
        UpdateUiState.Checking -> stringResource(R.string.updates_checking)
        UpdateUiState.UpToDate -> stringResource(R.string.updates_up_to_date)
        is UpdateUiState.UpdateAvailable -> stringResource(
            R.string.updates_available_format,
            updateState.version
        )
        UpdateUiState.Unavailable -> stringResource(R.string.updates_unavailable)
    }

    GroupedRowSurface(
        shape = shape,
        modifier = Modifier.pressScale(interactionSource, enabled = enabled)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onCheckClick
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("settings_check_updates_row"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_check_for_updates),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when (updateState) {
                UpdateUiState.Checking -> {
                    ExpressiveLoadingIndicator(modifier = Modifier.size(28.dp))
                }
                is UpdateUiState.UpdateAvailable -> {
                    val updateBtnInteraction = remember { MutableInteractionSource() }
                    val updateBtnCorner = rememberMorphingCornerRadius(
                        selected = false,
                        pressed = rememberExpressiveMorphed(updateBtnInteraction),
                        defaultRadius = 24.dp,
                        pressedRadius = 10.dp
                    )
                    TextButton(
                        onClick = { onUpdateClick(updateState.downloadUrl) },
                        interactionSource = updateBtnInteraction,
                        shape = RoundedCornerShape(updateBtnCorner),
                        modifier = Modifier
                            .pressScale(updateBtnInteraction)
                            .testTag("settings_update_action_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_action),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun SettingsSection(
    header: String,
    isFirst: Boolean = false,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(
                start = 12.dp,
                top = if (isFirst) 8.dp else 24.dp,
                bottom = 8.dp
            )
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GroupGap)
        ) {
            content()
        }
    }
}

@Composable
private fun GroupedRowSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
        content = content
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    supportingText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int,
    count: Int,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberGroupedMorphingShape(
        index = index,
        count = count,
        interactionSource = interactionSource
    )
    GroupedRowSurface(
        shape = shape,
        modifier = Modifier.pressScale(interactionSource)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current
                ) { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag(testTag),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    supportingText: String,
    onClick: () -> Unit,
    index: Int,
    count: Int,
    testTag: String,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberGroupedMorphingShape(
        index = index,
        count = count,
        interactionSource = interactionSource,
        enabled = enabled
    )
    GroupedRowSurface(
        shape = shape,
        modifier = Modifier.pressScale(interactionSource, enabled = enabled)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .then(
                    if (enabled) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current,
                            onClick = onClick
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag(testTag),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun <T> SingleChoiceRadioDialog(
    visible: Boolean,
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    tagPrefix: String
) {
    AnimatedMaterialDialog(
        visible = visible,
        onDismissRequest = onDismiss
    ) {
        val cancelInteraction = remember { MutableInteractionSource() }
        val cancelCorner = rememberMorphingCornerRadius(
            selected = false,
            pressed = rememberExpressiveMorphed(cancelInteraction),
            defaultRadius = 24.dp,
            pressedRadius = 10.dp
        )

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 280.dp, max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(GroupGap)
                ) {
                    options.forEachIndexed { index, (value, label) ->
                        val rowInteraction = remember { MutableInteractionSource() }
                        val rowShape = rememberGroupedMorphingShape(
                            index = index,
                            count = options.size,
                            interactionSource = rowInteraction,
                            outerRadius = 20.dp,
                            innerRadius = 6.dp,
                            pressedGroupRadius = 28.dp,
                            pressedSingleRadius = 12.dp
                        )
                        val isOptionSelected = selected == value
                        Surface(
                            shape = rowShape,
                            color = if (isOptionSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
                            },
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale(rowInteraction)
                                .clip(rowShape)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = rowInteraction,
                                        indication = LocalIndication.current
                                    ) { onSelect(value) }
                                    .padding(vertical = 8.dp, horizontal = 8.dp)
                                    .testTag("${tagPrefix}_${value.toString().lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isOptionSelected,
                                    onClick = { onSelect(value) }
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        interactionSource = cancelInteraction,
                        shape = RoundedCornerShape(cancelCorner),
                        modifier = Modifier.pressScale(cancelInteraction)
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_cancel),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
