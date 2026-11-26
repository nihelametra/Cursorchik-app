@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nihelametra.cursorchik.CursorchikTile
import com.nihelametra.cursorchik.ExclusionsActivity
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.settings.SettingsKeys
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.SettingsCard
import com.nihelametra.cursorchik.ui.components.adaptiveContentPadding
import com.nihelametra.cursorchik.ui.components.settingsContentInsets

@Composable
fun MoreSettings(scrollState: androidx.compose.foundation.ScrollState) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val contentInsets = settingsContentInsets()
    val topPadding = contentInsets.calculateTopPadding()
    val bottomPadding = contentInsets.calculateBottomPadding()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .adaptiveContentPadding()
    ) {
        Spacer(Modifier.height(topPadding))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SettingsCard(
                position = CardPosition.Top,
                onClick = {
                    val statusBarManager = context.getSystemService(StatusBarManager::class.java)
                    val component = ComponentName(context, CursorchikTile::class.java)
                    val executor = ContextCompat.getMainExecutor(context)

                    statusBarManager.requestAddTileService(
                        component,
                        appContext.getString(R.string.app_name),
                        Icon.createWithResource(context, R.drawable.quick_tile),
                        executor
                    ) { result ->
                        val message = when (result) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                                appContext.getString(R.string.added_successfully)

                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                appContext.getString(R.string.tile_was_already_added)

                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED ->
                                appContext.getString(R.string.canceled_or_denied_request)

                            else -> null
                        }
                        message?.let {
                            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add_tile),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.add_quick_settings_tile),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        SettingSwitch(
            default = SettingsState.useWithKeyboard.value,
            key = SettingsKeys.USE_WITH_KEYBOARD,
            title = stringResource(R.string.use_with_soft_keyboard),
            position = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) CardPosition.Middle else CardPosition.Top,
            action = {
                SettingsState.useWithKeyboard.value = it
            }
        )

        SettingsCard(
            position = CardPosition.Bottom,
            onClick = {
                val intent = Intent(
                    context,
                    ExclusionsActivity::class.java
                )
                context.startActivity(intent)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            )
            {
                val excludedAppsCountValue =
                    rememberUpdatedState(SettingsState.excludedApps.value.size)
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.excluded_applications),
                    )
                    Text(
                        text = stringResource(
                            R.string.selected_excluded_apps,
                            excludedAppsCountValue.value
                        ),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Icon(
                    painterResource(R.drawable.chevron_right),
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(bottomPadding))
    }
}
