@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.service.ServiceSignals
import com.nihelametra.cursorchik.ui.components.AdaptiveSideLayout
import com.nihelametra.cursorchik.ui.components.AppScaffold
import com.nihelametra.cursorchik.ui.components.gradientOverlay
import com.nihelametra.cursorchik.ui.components.isWideScreen
import com.nihelametra.cursorchik.ui.components.settingsSurfaceColor
import com.nihelametra.cursorchik.ui.components.universalTriggerPadding
import com.nihelametra.cursorchik.ui.settings.SettingsPages
import com.nihelametra.cursorchik.ui.theme.CursorchikTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull

private data class NavItem(val label: String, val icon: Painter)

@Composable
internal fun SettingsScreen(initialTabIndex: Int, onTabChanged: (Int) -> Unit) {
    CursorchikTheme() {

        val isWidescreen = isWideScreen()
        val navigationContainerColor = settingsSurfaceColor()

        var selectedIndex by rememberSaveable { mutableIntStateOf(initialTabIndex) }
        val items = listOf(
            NavItem(stringResource(R.string.triggers), painterResource(R.drawable.triggers_icon)),
            NavItem(stringResource(R.string.cursor), painterResource(R.drawable.cursor_icon)),
            NavItem(stringResource(R.string.actions), painterResource(R.drawable.actions_icon)),
            NavItem(stringResource(R.string.more), painterResource(R.drawable.more_icon)),
        )

        val triggersScrollState = rememberScrollState()
        val cursorScrollState = rememberScrollState()
        val actionsScrollState = rememberScrollState()
        val moreScrollState = rememberScrollState()

        val settingsContent = remember {
            movableContentOf { index: Int, wide: Boolean ->
                SettingsPages(
                    selectedTabIndex = index,
                    isWidescreen = wide,
                    triggersScrollState = triggersScrollState,
                    cursorScrollState = cursorScrollState,
                    actionsScrollState = actionsScrollState,
                    moreScrollState = moreScrollState
                )
            }
        }

        LaunchedEffect(selectedIndex) {
            onTabChanged(selectedIndex)
            ServiceSignals.isTriggersSettingsVisible.value = (selectedIndex == 0)
        }

        if (isWidescreen) {
            AppScaffold(
                content = { innerPadding ->
                    AdaptiveSideLayout(
                        modifier = Modifier.fillMaxSize()
                            .gradientOverlay(innerPadding.calculateTopPadding()+12.dp, innerPadding.calculateBottomPadding()+12.dp)
                            .universalTriggerPadding(),
                        navigationRail = {
                            SettingsNavigationRail(
                                items = items,
                                selectedIndex = selectedIndex,
                                onTabSelected = { selectedIndex = it },
                                containerColor = navigationContainerColor,
                                modifier = Modifier
                                    .heightIn(max = 400.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = innerPadding.calculateTopPadding()+12.dp),
                            )
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                        ) {
                            AnimatedContent(
                                targetState = selectedIndex,
                                transitionSpec = {

                                    // Slide vertically:
                                    // forward -> slide up
                                    // backward -> slide down
                                    if (targetState > initialState) {

                                        (slideInVertically { it } + fadeIn()).togetherWith(
                                            slideOutVertically { -it } + fadeOut()
                                        )

                                    } else {

                                        (slideInVertically { -it } + fadeIn()).togetherWith(
                                            slideOutVertically { it } + fadeOut()
                                        )

                                    }.using(
                                        SizeTransform(clip = false)
                                    )
                                },
                                label = "RailContentTransition"
                            ) { targetIndex ->

                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    settingsContent(targetIndex, true)
                                }
                            }
                        }
                    }
                }
            )
        } else {
            AppScaffold(
                bottomBar = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .universalTriggerPadding()
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        SettingsBottomNavigationBar(
                            items = items,
                            selectedIndex = selectedIndex,
                            onTabSelected = { selectedIndex = it },
                            containerColor = navigationContainerColor,
                            modifier = Modifier.widthIn(max = 400.dp),
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(bottom = 12.dp)
                        .gradientOverlay(topHeight = 32.dp, bottomHeight = 32.dp),
                ) {
                    AnimatedContent(
                        targetState = selectedIndex,
                        transitionSpec = {
                            // Slide in from right if moving forward, from left if moving backward
                            if (targetState > initialState) {
                                (slideInHorizontally { it } + fadeIn()).togetherWith(
                                    slideOutHorizontally { -it } + fadeOut()
                                )
                            } else {
                                (slideInHorizontally { -it } + fadeIn()).togetherWith(
                                    slideOutHorizontally { it } + fadeOut()
                                )
                            }.using(
                                // Disable clipping to allow for smoother horizontal transitions
                                SizeTransform(clip = false)
                            )
                        },
                        label = "ContentTransition"
                    ) { targetIndex ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize(), contentAlignment = Alignment.BottomCenter
                        ) {
                            settingsContent(targetIndex, false)
                        }
                    }
                }
            }
        }

    }
}

@Composable
private fun SettingsBottomNavigationBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    val tabBounds = remember { mutableStateMapOf<Int, Rect>() }

    NavigationBar(
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(CircleShape)
            .background(containerColor)
            .settingsTabHighlight(tabBounds[selectedIndex]),
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Spacer(Modifier.width(8.dp))
        items.forEachIndexed { index, item ->
            SettingsNavigationTab(
                item = item,
                selected = selectedIndex == index,
                selectedContentColor = containerColor,
                onClick = { onTabSelected(index) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .onPlaced { tabBounds[index] = it.boundsInParent() },
            )
        }
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
private fun SettingsNavigationRail(
    items: List<NavItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    val tabBounds = remember { mutableStateMapOf<Int, Rect>() }
    val scrollState = rememberScrollState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val railEndPadding = 10.dp
    val railEndPaddingPx = with(LocalDensity.current) { railEndPadding.toPx() }
    val highlightPadding = with(LocalDensity.current) { 2.dp.toPx() }

    LaunchedEffect(selectedIndex, items.lastIndex, highlightPadding, railEndPaddingPx) {
        snapshotFlow {
            val viewportHeight = scrollState.viewportSize
            if (viewportHeight == 0 || scrollState.maxValue == 0) return@snapshotFlow null

            val selected = tabBounds[selectedIndex] ?: return@snapshotFlow null
            val previous = tabBounds[(selectedIndex - 1).coerceAtLeast(0)] ?: return@snapshotFlow null
            val next = tabBounds[(selectedIndex + 1).coerceAtMost(items.lastIndex)] ?: return@snapshotFlow null
            // Keep the end highlights clear of the rail's rounded caps.
            val topPadding = highlightPadding + if (selectedIndex == 0) railEndPaddingPx else 0f
            val bottomPadding = highlightPadding + if (selectedIndex == items.lastIndex) railEndPaddingPx else 0f
            val nearby = selected.copy(top = previous.top - topPadding, bottom = next.bottom + bottomPadding)
            if (nearby.height <= viewportHeight) {
                nearby
            } else {
                selected.copy(top = selected.top - topPadding, bottom = selected.bottom + bottomPadding)
            }
        }.filterNotNull().collectLatest { bounds ->
            bringIntoViewRequester.bringIntoView(bounds)
        }
    }

    Surface(
        modifier = modifier.width(96.dp),
        shape = CircleShape,
        color = containerColor,
    ) {
        BoxWithConstraints {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .heightIn(min = maxHeight)
                    .padding(vertical = railEndPadding)
                    .bringIntoViewRequester(bringIntoViewRequester)
                    .settingsTabHighlight(tabBounds[selectedIndex])
                    .selectableGroup()
                    .semantics { isTraversalGroup = true },
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items.forEachIndexed { index, item ->
                    SettingsNavigationTab(
                        item = item,
                        selected = selectedIndex == index,
                        selectedContentColor = containerColor,
                        onClick = { onTabSelected(index) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .onPlaced { tabBounds[index] = it.boundsInParent() },
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.settingsTabHighlight(selectedBounds: Rect?): Modifier {
    val highlightColor = MaterialTheme.colorScheme.onSecondaryContainer
    val highlightBounds = selectedBounds?.let { bounds ->
        animateRectAsState(
            targetValue = bounds,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = Rect.VisibilityThreshold,
            ),
            label = "Settings tab highlight bounds",
        )
    }

    return drawBehind {
        highlightBounds?.value?.let { bounds ->
            val horizontalPadding = 4.dp.toPx()
            val verticalPadding = 2.dp.toPx()
            val paddedSize = Size(
                width = bounds.width + horizontalPadding * 2,
                height = bounds.height + verticalPadding * 2,
            )
            drawRoundRect(
                color = highlightColor,
                topLeft = bounds.topLeft - Offset(horizontalPadding, verticalPadding),
                size = paddedSize,
                cornerRadius = CornerRadius(paddedSize.minDimension / 2f),
            )
        }
    }
}

@Composable
private fun SettingsNavigationTab(
    item: NavItem,
    selected: Boolean,
    selectedContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NavigationBarItemDefaults.colors()
    val contentColor by animateColorAsState(
        targetValue = if (selected) selectedContentColor else colors.unselectedIconColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "Settings tab content color",
    )

    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Tab },
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) {
                Icon(item.icon, contentDescription = null)
            }
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
