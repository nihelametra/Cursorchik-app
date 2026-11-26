@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.HowToUseActivity
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.settings.SettingsKeys
import com.nihelametra.cursorchik.settings.SettingsKeys.ABOVE_LEFT_ACTION
import com.nihelametra.cursorchik.settings.SettingsKeys.ABOVE_RIGHT_ACTION
import com.nihelametra.cursorchik.settings.SettingsKeys.BELOW_LEFT_ACTION
import com.nihelametra.cursorchik.settings.SettingsKeys.BELOW_RIGHT_ACTION
import com.nihelametra.cursorchik.settings.SettingsKeys.QUICK_ACTION_ON_BOUNDARY_CROSSING
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.adaptiveContentPadding
import com.nihelametra.cursorchik.ui.components.appTonalButtonColors
import com.nihelametra.cursorchik.ui.components.settingsContentInsets

@Composable
fun ActionsSettings(scrollState: androidx.compose.foundation.ScrollState) {
    val context = LocalContext.current
    val contentInsets = settingsContentInsets()
    val topPadding = contentInsets.calculateTopPadding()
    val bottomPadding = contentInsets.calculateBottomPadding()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .adaptiveContentPadding(),
    ) {
        Spacer(Modifier.height(topPadding))
        Row(Modifier.height(IntrinsicSize.Min)) {
            key(ABOVE_LEFT_ACTION.name) {
                ActionsDialogMenu(
                    key = ABOVE_LEFT_ACTION,
                    label = stringResource(R.string.above_the_left),
                    packageKey = SettingsKeys.ABOVE_LEFT_PACKAGE.name,
                    packageName = SettingsState.aboveLeftPackage.value,
                    position = CardPosition.Top,
                    modifier = Modifier.weight(1f)
                ) {
                    SettingsState.aboveLeftAction.intValue = it
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            key(ABOVE_RIGHT_ACTION.name) {
                ActionsDialogMenu(
                    key = ABOVE_RIGHT_ACTION,
                    label = stringResource(R.string.above_the_right),
                    packageKey = SettingsKeys.ABOVE_RIGHT_PACKAGE.name,
                    packageName = SettingsState.aboveRightPackage.value,
                    position = CardPosition.Top,
                    modifier = Modifier.weight(1f)
                ) {
                    SettingsState.aboveRightAction.intValue = it
                }
            }
        }
        Row(Modifier.height(IntrinsicSize.Min)) {
            key(BELOW_LEFT_ACTION.name) {
                ActionsDialogMenu(
                    key = BELOW_LEFT_ACTION,
                    label = stringResource(R.string.below_the_left),
                    packageKey = SettingsKeys.BELOW_LEFT_PACKAGE.name,
                    packageName = SettingsState.belowLeftPackage.value,
                    position = CardPosition.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    SettingsState.belowLeftAction.intValue = it
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            key(BELOW_RIGHT_ACTION.name) {
                ActionsDialogMenu(
                    key = BELOW_RIGHT_ACTION,
                    label = stringResource(R.string.below_the_right),
                    packageKey = SettingsKeys.BELOW_RIGHT_PACKAGE.name,
                    packageName = SettingsState.belowRightPackage.value,
                    position = CardPosition.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    SettingsState.belowRightAction.intValue = it
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            FilledTonalButton(onClick = {
                val intent = Intent(context, HowToUseActivity::class.java).apply {
                    putExtra(HowToUseActivity.EXTRA_INITIAL_PAGE, 4)
                    putExtra(HowToUseActivity.EXTRA_LOCK_PAGE, true)
                }
                context.startActivity(intent)
            }, colors = appTonalButtonColors()) { Text(stringResource(R.string.how_it_works)) }
        }
        Spacer(Modifier.height(12.dp))
        SettingSwitch(
            default = SettingsState.quickActionOnBoundaryCrossing.value,
            key = SettingsKeys.QUICK_ACTION_ON_BOUNDARY_CROSSING,
            title = stringResource(R.string.quick_action_on_boundary_crossing),
            info = stringResource(R.string.quick_action_on_boundary_crossing_info),
            position = CardPosition.Single,
            action = {
                SettingsState.quickActionOnBoundaryCrossing.value = it
            }
        )
        Spacer(Modifier.height(bottomPadding))
    }
}
