package com.nihelametra.cursorchik.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.ui.theme.LocalAppDarkTheme

enum class CardPosition {
    Single, Top, Middle, Bottom
}

@Composable
fun getCardShape(position: CardPosition): RoundedCornerShape {
    return when (position) {
        CardPosition.Single -> RoundedCornerShape(24.dp)
        CardPosition.Top -> RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp
        )

        CardPosition.Middle -> RoundedCornerShape(4.dp)
        CardPosition.Bottom -> RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 4.dp,
            bottomStart = 24.dp,
            bottomEnd = 24.dp
        )
    }
}

@Composable
internal fun settingsSurfaceColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (LocalAppDarkTheme.current) colors.background else colors.surface
}

@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    position: CardPosition = CardPosition.Single,
    containerColor: Color = settingsSurfaceColor(),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    fillHeight: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val shape = getCardShape(position)

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            onClick = onClick,
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = androidx.compose.material3.ripple()
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(vertical = 1.dp),
            shape = shape,
            color = containerColor,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation
        ) {
            Column(
                modifier = Modifier
                    .then(clickableModifier)
                    .padding(contentPadding),
                verticalArrangement = verticalArrangement,
                content = content
            )
        }
    }
}
