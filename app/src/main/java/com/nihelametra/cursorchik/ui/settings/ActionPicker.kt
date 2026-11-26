@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
import android.content.Intent
import android.provider.Settings
import android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS
import androidx.compose.animation.core.EaseOutCirc
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.datastore.preferences.core.Preferences
import com.nihelametra.cursorchik.ExclusionsActivity
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.actions.BRIGHTNESS
import com.nihelametra.cursorchik.actions.CAMERA_APP
import com.nihelametra.cursorchik.actions.LOCK_SCREEN_CUSTOM
import com.nihelametra.cursorchik.actions.NO_ACTION
import com.nihelametra.cursorchik.actions.OPEN_APP
import com.nihelametra.cursorchik.actions.VOLUME
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.SettingsCard
import com.nihelametra.cursorchik.ui.components.appTextButtonColors
import com.nihelametra.cursorchik.ui.components.gradientOverlay
import com.nihelametra.cursorchik.ui.components.widerDialog
import com.nihelametra.cursorchik.ui.components.widerDialogProperties
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun ActionsDialogMenu(
    key: Preferences.Key<Int>,
    label: String,
    modifier: Modifier = Modifier,
    packageKey: String = "",
    packageName: String = "",
    position: CardPosition = CardPosition.Single,
    action: (v: Int) -> Unit = {}
) {
    val actionsList = listOf(
        NO_ACTION,
        GLOBAL_ACTION_NOTIFICATIONS,
        GLOBAL_ACTION_QUICK_SETTINGS,
        LOCK_SCREEN_CUSTOM,
        GLOBAL_ACTION_POWER_DIALOG,
        GLOBAL_ACTION_TAKE_SCREENSHOT,
        CAMERA_APP,
        BRIGHTNESS,
        VOLUME,
        OPEN_APP
    )

    var selectedAction by rememberSaveable { mutableIntStateOf(actionsList[0]) }
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current

    val appIcon = remember(packageName) {
        if (packageName.isNotEmpty()) {
            try {
                context.packageManager.getApplicationIcon(packageName)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    val actionLabels = mapOf(
        NO_ACTION to stringResource(R.string.none),
        GLOBAL_ACTION_NOTIFICATIONS to stringResource(R.string.notifications),
        GLOBAL_ACTION_QUICK_SETTINGS to stringResource(R.string.quick_settings),
        GLOBAL_ACTION_TAKE_SCREENSHOT to stringResource(R.string.screenshot),
        GLOBAL_ACTION_POWER_DIALOG to stringResource(R.string.power_dialog),
        LOCK_SCREEN_CUSTOM to stringResource(R.string.lock_screen),
        CAMERA_APP to stringResource(R.string.camera_app),
        BRIGHTNESS to stringResource(R.string.brightness),
        VOLUME to stringResource(R.string.volume),
        OPEN_APP to stringResource(R.string.open_app)
    )


    val flow: Flow<Int> = SettingsRepository.read(context, key, selectedAction)

    LaunchedEffect(null) {
        flow.collect { selectedAction = it }
    }

    SettingsCard(
        modifier = modifier,
        position = position,
        onClick = { showSheet = true },
        verticalArrangement = Arrangement.Center,
        fillHeight = true
    ) {
        Text(text = "$label:", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = actionLabels[selectedAction] ?: stringResource(R.string.none),
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            if (selectedAction == OPEN_APP && appIcon != null) {
                Spacer(Modifier.width(4.dp))
                androidx.compose.foundation.Image(
                    bitmap = appIcon.toBitmap().asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
    if (showSheet) {
        val scrollState = rememberScrollState()
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        )
        val scope = rememberCoroutineScope()


        val customMotionScheme = MaterialTheme.motionScheme.let { scheme ->
            object : androidx.compose.material3.MotionScheme by scheme {
                override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> {
                    return tween<Float>(durationMillis = 400, easing = EaseOutCirc) as FiniteAnimationSpec<T>
                }

                override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> {
                    return tween<Float>(durationMillis = 400, easing = EaseOutCirc) as FiniteAnimationSpec<T>
                }

                override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> {
                    return tween<Float>(durationMillis = 400, easing = EaseOutCirc) as FiniteAnimationSpec<T>
                }
            }
        }

        MaterialTheme(motionScheme = customMotionScheme) {
            ModalBottomSheet(
                modifier = Modifier.statusBarsPadding(),
                onDismissRequest = { showSheet = false },
                sheetState = sheetState,
                containerColor = BottomSheetDefaults.ContainerColor,
                dragHandle = null,
//                scrimColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                CompositionLocalProvider(LocalOverscrollFactory provides null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .gradientOverlay(
                                overlayColor = BottomSheetDefaults.ContainerColor,
                                topHeight = 24.dp,
                                bottomHeight = 24.dp,
                                steepness = 0.1f
                            )
                            .verticalScroll(scrollState)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(16.dp)
                        )

                        actionsList.forEach { actionItem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (actionItem == BRIGHTNESS) {
                                            if (!Settings.System.canWrite(context)) {
                                                showPermissionDialog = true
                                            } else {
                                                selectedAction = actionItem
                                                scope.launch {
                                                    action(selectedAction)
                                                    SettingsRepository.write(context, key, selectedAction)
                                                }
                                            }
                                        } else if (actionItem == OPEN_APP) {
                                            selectedAction = actionItem
                                            scope.launch {
                                                action(selectedAction)
                                                SettingsRepository.write(context, key, selectedAction)
                                                val intent = Intent(
                                                    context,
                                                    ExclusionsActivity::class.java
                                                ).apply {
                                                    putExtra(
                                                        ExclusionsActivity.EXTRA_IS_PICKER,
                                                        true
                                                    )
                                                    putExtra(
                                                        ExclusionsActivity.EXTRA_REPO_KEY,
                                                        packageKey
                                                    )
                                                }
                                                context.startActivity(intent)
                                                sheetState.hide()
                                                showSheet = false
                                            }
                                        } else {
                                            selectedAction = actionItem
                                            scope.launch {
                                                action(selectedAction)
                                                SettingsRepository.write(context, key, selectedAction)
                                            }
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = actionItem == selectedAction,
                                    onClick = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = actionLabels[actionItem]
                                            ?: stringResource(R.string.none)
                                    )
                                    if (actionItem == BRIGHTNESS || actionItem == VOLUME) {
                                        Text(
                                            text = stringResource(
                                                if (actionItem == BRIGHTNESS) R.string.brightness_info
                                                else R.string.volume_info
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                            if (actionItem == LOCK_SCREEN_CUSTOM) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = SettingsState.lockScreenFade.value,
                                            role = Role.Checkbox,
                                            onValueChange = { SettingsRepository.setLockScreenFade(context, it) }
                                        )
                                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = SettingsState.lockScreenFade.value,
                                        onCheckedChange = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.lock_screen_fade_info),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            properties = widerDialogProperties(),
            modifier = Modifier.widerDialog(),
            title = { Text(stringResource(R.string.allow_brightness_adjustment)) },
            text = {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .verticalScroll(scrollState)
                ) {
                    Text(stringResource(R.string.to_let_you_manually_control))
                }
            },
            confirmButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        showPermissionDialog = false
                        SettingsUiState.pendingBrightnessActionKey = key
                        val intent = Intent(ACTION_MANAGE_WRITE_SETTINGS)
                        context.startActivity(intent)
                    }
                ) {
                    Text(stringResource(R.string.continue_button))
                }
            })
    }
}
