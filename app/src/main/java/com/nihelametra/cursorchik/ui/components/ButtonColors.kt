package com.nihelametra.cursorchik.ui.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.runtime.Composable
import com.nihelametra.cursorchik.ui.theme.LocalAppDarkTheme

// Keep button-specific content and disabled styling while sharing light backgrounds.
@Composable
internal fun appTonalButtonColors() = ButtonDefaults.filledTonalButtonColors().let {
    if (LocalAppDarkTheme.current) it else it.copy(
        containerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
    )
}

@Composable
internal fun appSurfaceButtonColors() = appTonalButtonColors().copy(
    containerColor = settingsSurfaceColor(),
)

@Composable
internal fun appTextButtonColors() = ButtonDefaults.textButtonColors().let {
    if (LocalAppDarkTheme.current) it else it.copy(
        containerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
    )
}

@Composable
internal fun appTonalIconButtonColors() = IconButtonDefaults.filledTonalIconButtonColors().let {
    if (LocalAppDarkTheme.current) it else it.copy(
        containerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun appSegmentedButtonColors() = if (LocalAppDarkTheme.current) {
    SegmentedButtonDefaults.colors()
} else {
    SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.surface,
        inactiveContainerColor = MaterialTheme.colorScheme.surface,
        disabledActiveContainerColor = MaterialTheme.colorScheme.surface,
        disabledInactiveContainerColor = MaterialTheme.colorScheme.surface,
    )
}
