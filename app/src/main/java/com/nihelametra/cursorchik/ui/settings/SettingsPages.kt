@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable

@Composable
fun SettingsPages(
    selectedTabIndex: Int,
    isWidescreen: Boolean,
    triggersScrollState: androidx.compose.foundation.ScrollState,
    cursorScrollState: androidx.compose.foundation.ScrollState,
    actionsScrollState: androidx.compose.foundation.ScrollState,
    moreScrollState: androidx.compose.foundation.ScrollState,
) {
    when (selectedTabIndex) {
        0 -> TriggersSettings(
            isWidescreen = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
                android.content.res.Configuration.ORIENTATION_LANDSCAPE,
            scrollState = triggersScrollState
        )
        1 -> CursorSettings(scrollState = cursorScrollState)
        2 -> ActionsSettings(scrollState = actionsScrollState)
        3 -> MoreSettings(scrollState = moreScrollState)
    }
}
