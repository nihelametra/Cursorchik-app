package com.nihelametra.cursorchik.ui.tutorial

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.nihelametra.cursorchik.Cursorchik
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.interaction.DRAG_MOVEMENT_DURATION_MS
import com.nihelametra.cursorchik.interaction.LONG_PRESS_REPLAY_DURATION_MS
import com.nihelametra.cursorchik.ui.theme.LocalAppDarkTheme
import kotlin.coroutines.coroutineContext
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive

internal enum class TutorialLesson(val title: Int, val info: Int, val duration: Int) {
    Tap(R.string.single_tap, R.string.single_tap_info, 4600),
    LongPress(R.string.long_tap, R.string.long_tap_info, 5800),
    Drag(R.string.dragging, R.string.dragging_info, 7200),
    TextSelection(R.string.text_selection, R.string.text_selection_info, 7600),
    QuickActions(R.string.actions, R.string.actions_info, 5200),
    MultiTap(R.string.multi_tap_mode, R.string.multi_tap_tutorial_info, 10500)
}

private const val tutorialPointerSize = 32f

/** All scenes use the same 280 × 480 vector stage and gesture timeline. */
@Composable
internal fun TutorialAnimation(lesson: TutorialLesson, active: Boolean, pageOffset: Float) {
    val clock = remember(lesson) { Animatable(0f) }
    val phoneScreen = remember {
        Path().apply { addRoundRect(RoundRect(Rect(22f, 14f, 258f, 466f), CornerRadius(22f))) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lesson, active, lifecycle) {
        clock.snapTo(0f)
        if (active) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val durationScale = coroutineContext[MotionDurationScale]
            snapshotFlow { durationScale?.scaleFactor ?: 1f }.collectLatest { scale ->
                if (scale == 0f) {
                    val stillFrame = when (lesson) {
                        TutorialLesson.Tap, TutorialLesson.QuickActions -> 2100f
                        else -> TutorialScene(lesson, 0f).releaseAt + 500f
                    }
                    clock.snapTo(stillFrame)
                } else {
                    while (isActive) {
                        clock.snapTo(0f)
                        clock.animateTo(lesson.duration.toFloat(), tween(lesson.duration, easing = LinearEasing))
                    }
                }
            }
        }
    }
    val ink = if (LocalAppDarkTheme.current) Color.White else Color.Black
    val paper = if (LocalAppDarkTheme.current) Color(0xFF171717) else Color.White
    val description = stringResource(lesson.title)
    val waitBadge = painterResource(R.drawable.cursor_wait)
    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val width = minOf(360.dp, maxWidth, maxHeight * (280f / 480f))
        Canvas(Modifier.width(width).aspectRatio(280f / 480f)
            .semantics { contentDescription = description }) {
            val unit = size.width / 280f
            val scene = TutorialScene(lesson, clock.value)
            val pageAlpha = (1f - pageOffset * 2f).coerceIn(0f, 1f)
            val fade = pageAlpha * (1f - scene.resetProgress)
            val palette = TutorialPalette(ink.copy(alpha = fade), paper)
            scale(unit, unit, Offset.Zero) {
                drawPhone(palette)
                clipPath(phoneScreen) {
                    when (lesson) {
                        TutorialLesson.TextSelection -> drawDocument(scene, palette)
                        TutorialLesson.MultiTap -> drawMultiTapMenu(scene.time, palette)
                        else -> drawHome(scene, palette)
                    }
                    if (lesson == TutorialLesson.Tap && scene.released) drawClock(scene, palette)
                    if (lesson == TutorialLesson.LongPress && scene.actionComplete) drawContextMenu(scene, palette)
                    if (lesson == TutorialLesson.QuickActions) drawQuickSettings(scene, palette)
                    drawTriggers(palette)
                }
                drawPhoneSystemUi(palette)
                if (scene.trailOpacity > 0f) {
                    drawTrajectory(scene, palette.copy(ink = ink.copy(alpha = fade * scene.trailOpacity)))
                }
                drawFinger(scene, TutorialPalette(ink.copy(alpha = pageAlpha), paper.copy(alpha = pageAlpha)))
                clipPath(phoneScreen) {
                    if (scene.pointerVisible) {
                        val hold = scene.holdProgress
                        if (hold > 0f && hold < 1f) {
                            drawCircle(palette.ink.copy(alpha = fade * (1f - hold)),
                                11f + hold * 18f, scene.cursor, style = Stroke(1.5f))
                        }
                        val pointerSize = if (hold < 0.25f) tutorialPointerSize - hold * 12f else tutorialPointerSize
                        // Match circle.xml directly in vector geometry. Avoid scaling a painter's
                        // cached bitmap, which softens the small pointer at larger canvas sizes.
                        val radius = pointerSize * 37f / 160f
                        drawCircle(Color.White.copy(alpha = fade), radius, scene.cursor)
                        drawCircle(Color.Black.copy(alpha = fade), radius, scene.cursor,
                            style = Stroke(pointerSize * 6f / 160f))
                    }
                }
            }
            if (scene.waitingForReplay) {
                val badgePosition = (scene.cursor + Offset(tutorialPointerSize * 0.16f, -tutorialPointerSize * 0.44f)) * unit
                val badgeSize = tutorialPointerSize * 0.38f * unit
                translate(badgePosition.x, badgePosition.y) {
                    with(waitBadge) { draw(Size(badgeSize, badgeSize), alpha = fade) }
                }
            }
        }
    }
}

private data class TutorialPalette(val ink: Color, val paper: Color) {
    val faint get() = ink.copy(alpha = ink.alpha * 0.22f)
    val muted get() = ink.copy(alpha = ink.alpha * 0.5f)
}

private fun phase(time: Float, start: Float, end: Float): Float =
    ((time - start) / (end - start)).coerceIn(0f, 1f)

private fun smooth(value: Float): Float = value * value * (3f - 2f * value)
private fun between(a: Offset, b: Offset, amount: Float): Offset = a + (b - a) * smooth(amount)

private class TutorialScene(val lesson: TutorialLesson, val time: Float) {
    private val gestures = if (lesson == TutorialLesson.MultiTap) multiTapGestures else emptyList()
    private val gestureIndex = gestures.indexOfLast { time >= it.pressAt }.coerceAtLeast(0)
    private val multiTapGesture = gestures.getOrNull(gestureIndex)
    val start = multiTapGesture?.start ?: Offset(27f, 368f)
    private val aim = when (lesson) {
        TutorialLesson.TextSelection -> Offset(34f, 317f)
        TutorialLesson.QuickActions -> Offset(42f, 250f)
        else -> Offset(70f, 302f)
    }
    private val end = if (lesson == TutorialLesson.TextSelection) Offset(78f, 333f) else Offset(40f, 286f)
    val movingObject = lesson == TutorialLesson.Drag || lesson == TutorialLesson.TextSelection
    private val gestureProgress = phase(time, 3100f, 4500f)
    private val armAt = multiTapGesture?.armAt ?: when (lesson) {
        TutorialLesson.LongPress, TutorialLesson.Drag, TutorialLesson.TextSelection -> 2250f
        else -> null
    }
    val holdProgress = armAt?.let { phase(time, it, it + 450f) } ?: 0f
    val releaseAt = multiTapGesture?.releaseAt ?: when (lesson) {
        TutorialLesson.Tap, TutorialLesson.MultiTap -> 2350f
        TutorialLesson.LongPress -> 3200f
        TutorialLesson.Drag, TutorialLesson.TextSelection -> 4800f
        TutorialLesson.QuickActions -> 2500f
    }
    val released = time >= releaseAt
    private val holdEndsAt = releaseAt + LONG_PRESS_REPLAY_DURATION_MS
    val replayEndsAt = if (movingObject) holdEndsAt + DRAG_MOVEMENT_DURATION_MS else holdEndsAt
    val waitingForReplay = armAt != null && released && time < replayEndsAt
    val actionStarted = time >= holdEndsAt
    val actionComplete = time >= replayEndsAt
    val actionProgress = phase(time, holdEndsAt, holdEndsAt + DRAG_MOVEMENT_DURATION_MS)
    private val pressAt = multiTapGesture?.pressAt ?: 400f
    private val moveAt = multiTapGesture?.moveAt ?: 700f
    val finger = multiTapGesture?.let { between(it.start, it.end, phase(time, moveAt, it.arriveAt)) }
        ?: if (movingObject && time > 3100f) between(aim, end, gestureProgress)
        else between(start, aim, phase(time, moveAt, 2000f))
    // The pointer travels farther than the finger, as it does in the service.
    val cursor = (multiTapGesture?.pointerStart ?: Offset(55f, 352f)) + (finger - start) * 3f
    private val releaseProgress = smooth(phase(time, releaseAt, releaseAt + 450f))
    val touching = time >= moveAt && !released
    val handPress = smooth(phase(time, pressAt, moveAt)) * (1f - releaseProgress)
    val trailOpacity = if (time >= moveAt) 1f - releaseProgress else 0f
    val resetProgress = phase(time, lesson.duration - 350f, lesson.duration.toFloat())
    private val nextGesture = gestures.getOrNull(gestureIndex + 1)
    val handPosition = between(
        finger,
        nextGesture?.start ?: gestures.firstOrNull()?.start ?: start,
        nextGesture?.let { phase(time, it.pressAt - 350f, it.pressAt) } ?: resetProgress
    )
    val pointerVisible = if (multiTapGesture != null) {
        time >= multiTapGestures.first().moveAt && time < multiTapGestures.last().releaseAt
    } else touching || waitingForReplay
    val tracePoints: List<Offset> get() = buildList {
        add(start)
        if (movingObject && time > 3100f) add(aim)
        add(finger)
    }
}

/** Each new touch resumes from the retained pointer position, independently of the finger. */
private data class MultiTapGesture(
    val start: Offset,
    val end: Offset,
    val pointerStart: Offset,
    val pressAt: Float,
    val moveAt: Float,
    val arriveAt: Float,
    val releaseAt: Float,
    val armAt: Float? = null,
)

private val multiTapGestures = listOf(
    // Long press a list item, choose the menu's middle option, then exit through the right edge.
    // New touches begin close to the previous finger endpoint without moving the pointer.
    MultiTapGesture(Offset(27f, 368f), Offset(77f, 321f), Offset(55f, 352f), 400f, 700f, 1800f, 3000f, armAt = 2400f),
    MultiTapGesture(Offset(79f, 324f), Offset(72f, 303f), Offset(205f, 211f), 4600f, 4900f, 6000f, 6300f),
    MultiTapGesture(Offset(74f, 306f), Offset(105f, 306f), Offset(184f, 148f), 7300f, 7600f, 8700f, 9000f)
)

private fun DrawScope.drawMultiTapMenu(time: Float, p: TutorialPalette) {
    val menuAt = multiTapGestures[0].releaseAt + LONG_PRESS_REPLAY_DURATION_MS
    val selectionAt = multiTapGestures[1].releaseAt
    val menuClosesAt = selectionAt + 350f
    line(48f toPoint 64f, 155f toPoint 64f, p.muted, 4f)
    line(38f toPoint 88f, 242f toPoint 88f, p.faint, 1f)

    // The chosen menu option switches the sample content from a list to a grid.
    if (time < menuClosesAt) {
        repeat(3) { row ->
            val y = 126f + row * 64f
            panel(48f, y, 184f, 44f, p, 8f)
            line(64f toPoint (y + 16f), 166f toPoint (y + 16f), p.muted, 2f)
            line(64f toPoint (y + 28f), 126f toPoint (y + 28f), p.faint, 2f)
        }
    } else {
        repeat(4) { index ->
            val x = 48f + index % 2 * 100f
            val y = 126f + index / 2 * 92f
            panel(x, y, 84f, 72f, p, 8f)
            line((x + 14f) toPoint (y + 28f), (x + 70f) toPoint (y + 28f), p.muted, 2f)
            line((x + 14f) toPoint (y + 44f), (x + 50f) toPoint (y + 44f), p.faint, 2f)
        }
    }

    if (time >= menuAt && time < menuClosesAt) {
        val shift = 6f * (1f - smooth(phase(time, menuAt, menuAt + 250f)))
        translate(0f, shift) {
            panel(114f, 88f, 132f, 120f, p, 8f)
            repeat(3) { option ->
                val y = 108f + option * 40f
                if (option == 1 && time >= selectionAt) {
                    drawRect(p.faint, Offset(115f, y - 20f), Size(130f, 40f))
                    line(125f toPoint y, 130f toPoint (y + 5f), p.ink, 1.8f)
                    line(130f toPoint (y + 5f), 138f toPoint (y - 5f), p.ink, 1.8f)
                } else if (option == 1) {
                    repeat(4) { cell ->
                        drawRect(p.muted, Offset(125f + cell % 2 * 7f, y - 6f + cell / 2 * 7f),
                            Size(4f, 4f), style = Stroke(1.2f))
                    }
                } else {
                    repeat(2) { row ->
                        line(125f toPoint (y - 3f + row * 6f), 138f toPoint (y - 3f + row * 6f), p.muted, 1.5f)
                    }
                }
                line(151f toPoint y, 224f toPoint y, p.muted, 2f)
            }
        }
    }
}

private fun DrawScope.line(a: Offset, b: Offset, color: Color, width: Float = 1.6f) =
    drawLine(color, a, b, width, StrokeCap.Round)

private fun DrawScope.panel(x: Float, y: Float, w: Float, h: Float, p: TutorialPalette, radius: Float = 10f) {
    drawRoundRect(p.paper, Offset(x, y), Size(w, h), CornerRadius(radius))
    drawRoundRect(p.ink, Offset(x, y), Size(w, h), CornerRadius(radius), style = Stroke(1.6f))
}

private fun DrawScope.drawPhone(p: TutorialPalette) {
    // Side buttons sit behind the frame so only their outer edges protrude.
    for ((y, height) in listOf(104f to 23f, 133f to 23f, 184f to 32f)) {
        drawRoundRect(p.ink, Offset(259f, y), Size(4f, height), CornerRadius(2f))
    }
    panel(20f, 12f, 240f, 456f, p, 24f)
}

private fun DrawScope.drawPhoneSystemUi(p: TutorialPalette) {
    drawPhoneStatusBar(p)
    line(112f toPoint 454f, 168f toPoint 454f, p.muted, 3f)
}

private fun DrawScope.drawPhoneStatusBar(p: TutorialPalette) {
    // Smaller generic message and mail notifications, anchored to the left.
    scale(0.8f, 0.8f, Offset(42f, 30f)) {
        val message = Path().apply {
            moveTo(42f, 26f)
            lineTo(51f, 26f)
            lineTo(51f, 32f)
            lineTo(46f, 32f)
            lineTo(43f, 35f)
            lineTo(43f, 32f)
            lineTo(42f, 32f)
            close()
        }
        drawPath(message, p.muted, style = Stroke(1.1f))
        drawRoundRect(p.muted, Offset(57f, 26f), Size(10f, 8f), CornerRadius(1f), style = Stroke(1.1f))
        line(57f toPoint 27f, 62f toPoint 31f, p.muted, 1f)
        line(62f toPoint 31f, 67f toPoint 27f, p.muted, 1f)
    }

    drawCircle(p.ink, 5f, Offset(140f, 29f))
    // Keep the smaller signal and battery icons aligned with the right margin.
    scale(0.8f, 0.8f, Offset(238f, 30f)) {
        repeat(4) { bar ->
            val height = 3f + bar * 2f
            drawRect(p.muted, Offset(202f + bar * 4f, 34f - height), Size(2f, height))
        }
        drawRoundRect(p.muted, Offset(222f, 26f), Size(14f, 8f), CornerRadius(1.5f), style = Stroke(1.1f))
        drawRect(p.muted, Offset(224f, 28f), Size(8f, 4f))
        drawRect(p.muted, Offset(236f, 28.5f), Size(2f, 3f))
    }
}

private infix fun Float.toPoint(y: Float) = Offset(this, y)

private fun DrawScope.drawTriggers(p: TutorialPalette) {
    // Same asymmetric round-rect as Cursorchik.createTrigger: flush at the screen edge.
    for (left in listOf(true, false)) {
        val path = Path().apply {
            val inner = CornerRadius(7f)
            addRoundRect(RoundRect(Rect(if (left) 22f else 248f, 330f, if (left) 32f else 258f, 412f),
                topLeft = if (left) CornerRadius.Zero else inner,
                topRight = if (left) inner else CornerRadius.Zero,
                bottomRight = if (left) inner else CornerRadius.Zero,
                bottomLeft = if (left) CornerRadius.Zero else inner))
        }
        drawPath(path, p.muted)
    }
}

private fun DrawScope.drawAppIcon(center: Offset, kind: Int, p: TutorialPalette) {
    panel(center.x - 17f, center.y - 17f, 34f, 34f, p, 9f)
    when (kind % 4) {
        0 -> {
            drawCircle(p.ink, 9f, center, style = Stroke(1.5f))
            line(center, center + Offset(0f, -6f), p.ink)
            line(center, center + Offset(5f, 2f), p.ink)
        }
        1 -> {
            drawRoundRect(p.ink, center - Offset(9f, 7f), Size(18f, 13f), CornerRadius(2f), style = Stroke(1.5f))
            line(center + Offset(-8f, -6f), center + Offset(0f, 1f), p.ink)
            line(center + Offset(0f, 1f), center + Offset(8f, -6f), p.ink)
        }
        2 -> {
            drawCircle(p.ink, 8f, center, style = Stroke(1.5f))
            line(center - Offset(8f, 0f), center + Offset(8f, 0f), p.ink)
            drawOval(p.ink, center - Offset(4f, 8f), Size(8f, 16f), style = Stroke(1.2f))
        }
        else -> {
            drawRoundRect(p.ink, center - Offset(9f, 7f), Size(18f, 14f), CornerRadius(3f), style = Stroke(1.5f))
            drawCircle(p.ink, 4f, center, style = Stroke(1.5f))
        }
    }
}

private fun DrawScope.drawHome(s: TutorialScene, p: TutorialPalette) {
    val target = Offset(184f, 154f)
    if (s.lesson == TutorialLesson.Drag) {
        drawRoundRect(p.faint, Offset(77f, 89f), Size(34f, 34f), CornerRadius(9f),
            style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))))
    }
    val position = if (s.lesson == TutorialLesson.Drag) between(target, Offset(94f, 106f), s.actionProgress) else target
    drawAppIcon(position, 0, p)
    for (i in 0..3) drawAppIcon(Offset(65f + i * 50f, 392f), i + 1, p)
}

// A quick start and a long, gentle settle for surfaces opening across the screen.
private val tutorialExpansionEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun DrawScope.drawClock(s: TutorialScene, p: TutorialPalette) {
    val opening = tutorialExpansionEasing.transform(phase(s.time, s.releaseAt, s.releaseAt + 600f))
    // Begin at the actual clock icon's bounds and finish at the entire screen.
    val origin = Offset(lerp(167f, 22f, opening), lerp(137f, 14f, opening))
    val extent = Size(lerp(34f, 236f, opening), lerp(34f, 452f, opening))
    val corners = CornerRadius(lerp(9f, 22f, opening))
    drawRoundRect(p.paper, origin, extent, corners)
    drawRoundRect(p.ink.copy(alpha = p.ink.alpha * (1f - opening)), origin, extent, corners,
        style = Stroke(1.6f))

    // The icon's clock face grows continuously into the app's clock face.
    val center = Offset(lerp(184f, 140f, opening), lerp(154f, 202f, opening))
    drawCircle(p.ink, lerp(9f, 58f, opening), center, style = Stroke(lerp(1.5f, 2f, opening)))
    val handWidth = lerp(1.6f, 2.5f, opening)
    line(center, center - Offset(0f, lerp(6f, 40f, opening)), p.ink, handWidth)
    line(center, center + Offset(lerp(5f, 29f, opening), lerp(2f, 19f, opening)), p.ink, handWidth)

    val detail = tutorialExpansionEasing.transform(phase(s.time, s.releaseAt + 220f, s.releaseAt + 650f))
    val detailY = 315f + 12f * (1f - detail)
    line(107f toPoint detailY, 173f toPoint detailY, p.faint.copy(alpha = p.faint.alpha * detail), 4f)
}

private fun DrawScope.drawContextMenu(s: TutorialScene, p: TutorialPalette) {
    val y = 187f + (1f - smooth(phase(s.time, s.replayEndsAt, s.replayEndsAt + 300f))) * 8f
    panel(105f, y, 126f, 108f, p)
    repeat(3) { i ->
        drawCircle(p.muted, 3f, Offset(120f, y + 22f + i * 31))
        line(133f toPoint (y + 22f + i * 31), 212f toPoint (y + 22f + i * 31), p.muted, 2f)
    }
}

private fun DrawScope.drawDocument(s: TutorialScene, p: TutorialPalette) {
    panel(43f, 51f, 194f, 27f, p, 7f)
    line(60f toPoint 64f, 176f toPoint 64f, p.faint, 3f)
    val selection = smooth(s.actionProgress)
    if (s.actionStarted) {
        repeat(if (selection > 0.4f) 3 else 1) { row ->
            val w = if (row == 0) 37f + 108f * phase(selection, 0f, 0.4f) else if (row == 1) 165f else 152f * phase(selection, 0.4f, 1f)
            drawRect(p.faint, Offset(if (row == 0) 76f else 56f, 192f + row * 24f), Size(w, 16f))
        }
        line(76f toPoint 192f, 76f toPoint 210f, p.ink)
        drawCircle(p.ink, 3f, Offset(76f, 211f))
        val end = between(Offset(113f, 202f), Offset(208f, 250f), s.actionProgress)
        line(end - Offset(0f, 8f), end + Offset(0f, 8f), p.ink)
        drawCircle(p.ink, 3f, end + Offset(0f, 10f))
    }
    repeat(12) { row ->
        val y = 104f + row * 24f
        val end = if (row % 4 == 3) 177f else 222f
        line(56f toPoint y, end toPoint y, p.muted, 2f)
    }
    if (s.actionComplete) {
        panel(66f, 153f, 148f, 26f, p, 6f)
        repeat(3) { i -> line((80f + i * 44) toPoint 166f, (106f + i * 44) toPoint 166f, p.ink, 2f) }
    }
}

private fun DrawScope.drawQuickSettings(s: TutorialScene, p: TutorialPalette) {
    if (!s.released) return
    val opening = tutorialExpansionEasing.transform(phase(s.time, s.releaseAt, s.releaseAt + 650f))
    clipRect(22f, 14f, 258f, 14f + 452f * opening) {
        drawRect(p.paper, Offset(22f, 14f), Size(236f, 452f))
        translate(0f, -18f * (1f - opening)) {
            repeat(8) { i ->
                val x = 45f + i % 2 * 99f
                val y = 65f + i / 2 * 53f
                panel(x, y, 90f, 40f, p, 12f)
                drawCircle(p.ink, 4f, Offset(x + 15f, y + 20f), style = Stroke(1.5f))
                line((x + 29f) toPoint (y + 20f), (x + 72f) toPoint (y + 20f), p.faint, 3f)
            }
            line(54f toPoint 311f, 226f toPoint 311f, p.muted, 3f)
            drawCircle(p.ink, 5f, Offset(164f, 311f))
            line(82f toPoint 380f, 198f toPoint 380f, p.faint, 3f)
        }
    }
}

private fun DrawScope.drawTrajectory(s: TutorialScene, p: TutorialPalette) {
    val path = Path().apply {
        moveTo(s.start.x, s.start.y)
        s.tracePoints.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(path, p.muted, style = Stroke(1.7f, cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 5f))))
    drawCircle(p.ink, 3f, s.start, style = Stroke(1.3f))
}

private const val fingerWristY = 37f
private const val fingerCameraDistance = 220f
private val fingerPressAngle = Math.toRadians(24.0).toFloat()
private val pressedTipY = fingerTilt(fingerPressAngle).map(Offset(0f, -fingerWristY)).y

private fun fingerTilt(pitch: Float) = Matrix().apply {
    // Points above the wrist recede as the hand rotates toward the screen.
    values[Matrix.ScaleY] = cos(pitch)
    values[Matrix.Perspective1] = -sin(pitch) / fingerCameraDistance
}

private fun DrawScope.drawFinger(s: TutorialScene, p: TutorialPalette) {
    if (s.touching) drawCircle(p.muted, 9f, s.finger, style = Stroke(1.3f))

    val tilt = fingerTilt(s.handPress * fingerPressAngle)
    withTransform({
        // Anchor the wrist so the fully pressed fingertip meets the touch point.
        translate(s.handPosition.x, s.handPosition.y - pressedTipY)
        transform(tilt)
        translate(0f, -fingerWristY)
    }) {
        val finger = Path().apply {
            moveTo(-5f, 20f)
            lineTo(-5f, 5f)
            quadraticTo(-5f, 0f, 0f, 0f)
            quadraticTo(5f, 0f, 5f, 5f)
            lineTo(5f, 13f)
            lineTo(15f, 17f)
            quadraticTo(19f, 19f, 18f, 25f)
            lineTo(15f, fingerWristY)
            lineTo(-2f, fingerWristY)
            lineTo(-12f, 25f)
            cubicTo(-16f, 18f, -10f, 15f, -5f, 20f)
            close()
        }
        drawPath(finger, p.paper)
        drawPath(finger, p.ink, style = Stroke(1.7f, cap = StrokeCap.Round))
    }
}
