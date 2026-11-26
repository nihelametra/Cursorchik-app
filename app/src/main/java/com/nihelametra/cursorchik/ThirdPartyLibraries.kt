package com.nihelametra.cursorchik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.ui.compose.android.rememberLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.nihelametra.cursorchik.ui.components.gradientOverlay
import com.nihelametra.cursorchik.ui.theme.CursorchikTheme

class ThirdPartyLibraries : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CursorchikTheme {
                Scaffold { scaffoldPadding ->
                    Box(
                        Modifier.padding(
                            start = scaffoldPadding.calculateStartPadding(LocalLayoutDirection.current),
                            end = scaffoldPadding.calculateEndPadding(LocalLayoutDirection.current),
                        )
                    ) {
                        val libraries by rememberLibraries(R.raw.aboutlibraries)
                        LibrariesContainer(
                            libraries,
                            Modifier
                                .fillMaxSize()
                                .gradientOverlay(
                                    topHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 24.dp,
                                    bottomHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp,
                                    steepness = 0.1f
                                ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            )
                        )

                    }
                }
            }
        }
    }
}
