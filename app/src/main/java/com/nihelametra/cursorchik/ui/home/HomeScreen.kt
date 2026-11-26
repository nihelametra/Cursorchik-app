@file:OptIn(ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik.ui.home

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.AboutActivity
import com.nihelametra.cursorchik.HowToUseActivity
import com.nihelametra.cursorchik.R
import com.nihelametra.cursorchik.SettingsActivity
import com.nihelametra.cursorchik.service.ServiceSignals
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.components.AdaptiveSideLayout
import com.nihelametra.cursorchik.ui.components.AppScaffold
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.appSurfaceButtonColors
import com.nihelametra.cursorchik.ui.components.getCardShape
import com.nihelametra.cursorchik.ui.components.gradientOverlay
import com.nihelametra.cursorchik.ui.components.heightFraction
import com.nihelametra.cursorchik.ui.components.isWideScreen
import com.nihelametra.cursorchik.ui.components.settingsSurfaceColor
import com.nihelametra.cursorchik.ui.components.universalTriggerPadding
import com.nihelametra.cursorchik.ui.theme.CursorchikTheme
import com.nihelametra.cursorchik.ui.theme.LocalAppDarkTheme

@Composable
internal fun HomeScreen() {
    CursorchikTheme {
        AppScaffold { scaffoldPadding ->
            val isWidescreen = isWideScreen()
            val scrollState = rememberScrollState()
            val topInset = scaffoldPadding.calculateTopPadding()
            val bottomInset = scaffoldPadding.calculateBottomPadding()
            val buttonPadding = if (isWidescreen) 24.dp else 0.dp
            val surfaceButtonColors = appSurfaceButtonColors()
            val serviceButtonColors = if (LocalAppDarkTheme.current) {
                ButtonDefaults.buttonColors(
                    containerColor = settingsSurfaceColor(),
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            } else {
                ButtonDefaults.buttonColors()
            }
            AdaptiveSideLayout(
                Modifier
                    .fillMaxSize()
                    .universalTriggerPadding()
            ) {
                val context = LocalContext.current
                Column(
                    modifier = Modifier
                        .align(if (isWidescreen) Alignment.Center else Alignment.BottomCenter)
                        .gradientOverlay(
                            topHeight = topInset + 12.dp,
                            bottomHeight = bottomInset + 12.dp,
                            scrollState = scrollState,
                        )
                        .verticalScroll(scrollState)
                        .padding(top = topInset + buttonPadding, bottom = bottomInset + buttonPadding),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val serviceState = ServiceSignals.serviceEnabled.collectAsState(false)
                    val text = if (!serviceState.value) stringResource(R.string.go_to_accessibility_settings)
                    else if (serviceState.value && SettingsState.triggersWereAdded.collectAsState().value) stringResource(R.string.disable_service)
                    else if (serviceState.value && !SettingsState.triggersWereAdded.collectAsState().value) stringResource(R.string.enable_service)
                    else "ERROR"

                    if (!serviceState.value) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                                AssistChip(
                                    modifier = Modifier,
                                    onClick = { },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.first_turn_on_the_service),
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        labelColor = MaterialTheme.colorScheme.onBackground
                                    ),
                                    contentPadding = PaddingValues(2.dp, 8.dp)
                                )
                            }
                            BouncingArrow()
                        }
                    }
                    Button(
                        colors = serviceButtonColors,
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                            .padding(vertical = 1.dp)
                            .height(80.dp),
                        shape = getCardShape(CardPosition.Top),
                        onClick = {
                            if (!serviceState.value) goToAccessibilitySettings(context)
                            else {
                                SettingsRepository.setTriggersEnabled(context, !SettingsState.triggersWereAdded.value)
                            }
                        }) {
                        AnimatedContent(
                            targetState = text,
                        )
                        { text ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                when (text) {
                                    stringResource(R.string.go_to_accessibility_settings) ->
                                        Icon(
                                            painter = painterResource(R.drawable.round_accessibility),
                                            contentDescription = null,
                                        )

                                    stringResource(R.string.enable_service) ->
                                        Icon(
                                            painter = painterResource(R.drawable.play_arrow),
                                            contentDescription = null,
                                        )

                                    stringResource(R.string.disable_service) ->
                                        Icon(
                                            painter = painterResource(R.drawable.round_pause),
                                            contentDescription = null,
                                        )
                                }
                                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                Text(
                                    text,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }


                    val targetWeight = if (serviceState.value && SettingsState.triggersWereAdded.collectAsState().value) 1f else 0f
                    val animatedWeight by animateFloatAsState(targetWeight)
                    if (animatedWeight > 0f) {
                        FilledTonalButton(
                            colors = surfaceButtonColors,
                            modifier = Modifier
                                .widthIn(max = 400.dp)
                                .fillMaxWidth()
                                .padding(vertical = 1.dp)
                                .height(80.dp * animatedWeight),
                            shape = getCardShape(CardPosition.Middle),
                            enabled = serviceState.value,
                            onClick = {
                                val intent = Intent(
                                    context,
                                    SettingsActivity::class.java
                                )
                                context.startActivity(intent)
                            }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.settings),
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                            Text(
                                stringResource(R.string.settings),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }


                    FilledTonalButton(
                        colors = surfaceButtonColors,
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                            .padding(vertical = 1.dp)
                            .height(80.dp),
                        shape = getCardShape(CardPosition.Middle),
                        onClick = {
                            val intent = Intent(
                                context,
                                HowToUseActivity::class.java
                            )
                            context.startActivity(intent)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.round_school),
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(
                            stringResource(R.string.how_to_use),
                            textAlign = TextAlign.Center,
                        )
                    }

                    FilledTonalButton(
                        colors = surfaceButtonColors,
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                            .padding(vertical = 1.dp)
                            .height(80.dp),
                        shape = getCardShape(CardPosition.Bottom),
                        onClick = {
                            val intent = Intent(
                                context,
                                AboutActivity::class.java
                            )
                            context.startActivity(intent)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.info),
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(
                            stringResource(R.string.about_the_app),
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(heightFraction(0.01f)))
                }
            }
        }
    }
}

fun goToAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    context.startActivity(intent)
}


@Composable
private fun BouncingArrow() {
    val infiniteTransition = rememberInfiniteTransition(label = "arrow_bounce")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = 0F,
        targetValue = 5F,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_offset"
    )

    Icon(
        painter = painterResource(R.drawable.keyboard_arrow_down),
        tint = MaterialTheme.colorScheme.primary,
        contentDescription = null,
        modifier = Modifier.offset(y = offsetY.dp)
    )
}
