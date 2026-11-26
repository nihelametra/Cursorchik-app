package com.nihelametra.cursorchik.ui.components

import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.theme.LocalAppDarkTheme
import kotlin.random.Random

@Composable
internal fun AppScaffold(
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().backgroundArt(),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        bottomBar = bottomBar,
        content = content,
    )
}

@Composable
private fun Modifier.backgroundArt(): Modifier {
    val resources = LocalResources.current
    val configuration = LocalConfiguration.current
    val icon = remember(resources, configuration) {
        val foreground = requireNotNull(ResourcesCompat.getDrawable(resources, R.drawable.ic_launcher_foreground, null))
        foreground.mutate().apply {
            setBounds(0, 0, launcherViewportSize, launcherViewportSize)
        }
    }
    val colors = MaterialTheme.colorScheme
    val darkTheme = LocalAppDarkTheme.current

    return drawWithCache {
        val background = Brush.linearGradient(
            colors = listOf(lerp(colors.background, colors.primary, 0.12f), colors.background),
            end = Offset(size.width, size.height),
        )
        icon.colorFilter = iconGradientFilter(
            accent = lerp(colors.background, colors.primary, if (darkTheme) 0.27f else 0.38f),
            highlight = lerp(colors.background, colors.primary, 0.06f),
        )
        val iconScale = size.minDimension * 1.15f / launcherCircleDiameter
        val iconHalfSize = launcherViewportSize * iconScale / 2f
        val centerX = when {
            size.width <= size.height -> 0.35f
            SettingsState.layoutOnRight.value -> 0.21f
            else -> 0.68f
        }
        val iconLeft = size.width * centerX - iconHalfSize
        val iconTop = size.height * 0.21f - iconHalfSize
        val grain = ShaderBrush(ImageShader(grainTile, TileMode.Repeated, TileMode.Repeated))
        val grainScale = 0.7.dp.toPx()
        val grainBounds = Size(size.width / grainScale, size.height / grainScale)

        onDrawBehind {
            drawRect(background)
            clipRect {
                withTransform({
                    translate(iconLeft, iconTop)
                    scale(iconScale, iconScale, Offset.Zero)
                }) {
                    drawIntoCanvas { icon.draw(it.nativeCanvas) }
                }
            }
            scale(grainScale, grainScale, Offset.Zero) {
                drawRect(grain, size = grainBounds, alpha = 0.07f)
            }
        }
    }
}

private const val launcherViewportSize = 108
private const val launcherCircleDiameter = 57.5f * 0.71f

private fun iconGradientFilter(accent: Color, highlight: Color): ColorMatrixColorFilter {
    // The launcher gradients run between #1199E7 and white. The red channel locates
    // each pixel along that gradient so we can apply the same blend of theme colors.
    val blueRed = 17f
    val redRange = 255f - blueRed
    val redScale = (highlight.red - accent.red) * 255f / redRange
    val greenScale = (highlight.green - accent.green) * 255f / redRange
    val blueScale = (highlight.blue - accent.blue) * 255f / redRange

    return ColorMatrixColorFilter(
        floatArrayOf(
            redScale, 0f, 0f, 0f, accent.red * 255f - blueRed * redScale,
            greenScale, 0f, 0f, 0f, accent.green * 255f - blueRed * greenScale,
            blueScale, 0f, 0f, 0f, accent.blue * 255f - blueRed * blueScale,
            0f, 0f, 0f, 1f, 0f,
        )
    )
}

private val grainTile by lazy {
    val tileSize = 128
    val random = Random(0)
    val pixels = IntArray(tileSize * tileSize) {
        val gray = random.nextInt(256)
        0xff000000.toInt() or (gray * 0x010101)
    }
    Bitmap.createBitmap(pixels, tileSize, tileSize, Bitmap.Config.ARGB_8888).asImageBitmap()
}
