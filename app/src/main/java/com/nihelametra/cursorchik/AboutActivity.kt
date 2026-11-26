package com.nihelametra.cursorchik

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.platform.openDeveloperEmailDraft
import com.nihelametra.cursorchik.ui.components.AdaptiveSideLayout
import com.nihelametra.cursorchik.ui.components.AppScaffold
import com.nihelametra.cursorchik.ui.components.CardPosition
import com.nihelametra.cursorchik.ui.components.appSurfaceButtonColors
import com.nihelametra.cursorchik.ui.components.appTextButtonColors
import com.nihelametra.cursorchik.ui.components.getCardShape
import com.nihelametra.cursorchik.ui.components.gradientOverlay
import com.nihelametra.cursorchik.ui.components.heightFraction
import com.nihelametra.cursorchik.ui.components.isWideScreen
import com.nihelametra.cursorchik.ui.components.universalTriggerPadding
import com.nihelametra.cursorchik.ui.components.widerDialog
import com.nihelametra.cursorchik.ui.components.widerDialogProperties
import com.nihelametra.cursorchik.ui.theme.CursorchikTheme

@OptIn(ExperimentalMaterial3Api::class)
class AboutActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CursorchikTheme {
                AppScaffold { scaffoldPadding ->
                    val isWidescreen = isWideScreen()
                    val topInset = scaffoldPadding.calculateTopPadding()
                    val bottomInset = scaffoldPadding.calculateBottomPadding()
                    val buttonPadding = if (isWidescreen) 24.dp else 0.dp
                    val contentScrollState = rememberScrollState()
                    val surfaceButtonColors = appSurfaceButtonColors()
                    val context = LocalContext.current
                    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    val buildConfig = if (BuildConfig.DEBUG) "debug" else "release"

                    var showPrivacyDialog by remember { mutableStateOf(false) }
                    var showDeveloperEmailDialog by rememberSaveable { mutableStateOf(false) }
                    val privacyScrollState = rememberScrollState()

                    if (showPrivacyDialog) {
                        AlertDialog(
                            onDismissRequest = { showPrivacyDialog = false },
                            properties = widerDialogProperties(),
                            modifier = Modifier.widerDialog(),
                            title = {
                                Text(text = stringResource(R.string.privacy_security))
                            },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .gradientOverlay(overlayColor = AlertDialogDefaults.containerColor)
                                        .verticalScroll(privacyScrollState),
                                ) {
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.privacy_security_info)
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    colors = appTextButtonColors(),
                                    onClick = {
                                        showPrivacyDialog = false
                                    }
                                ) {
                                    Text(stringResource(R.string.close))
                                }
                            }
                        )
                    }

                    if (showDeveloperEmailDialog) {
                        AlertDialog(
                            onDismissRequest = { showDeveloperEmailDialog = false },
                            properties = widerDialogProperties(),
                            modifier = Modifier.widerDialog(),
                            title = { Text(stringResource(R.string.developer_email_details_title)) },
                            text = {
                                Text(
                                    text = stringResource(R.string.developer_email_details_prompt),
                                    modifier = Modifier.verticalScroll(rememberScrollState()),
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    colors = appTextButtonColors(),
                                    onClick = {
                                        showDeveloperEmailDialog = false
                                        openDeveloperEmail(includeDetails = true)
                                    },
                                ) {
                                    Text(stringResource(R.string.developer_email_include_details))
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    colors = appTextButtonColors(),
                                    onClick = {
                                        showDeveloperEmailDialog = false
                                        openDeveloperEmail(includeDetails = false)
                                    },
                                ) {
                                    Text(stringResource(R.string.developer_email_skip_details))
                                }
                            },
                        )
                    }

                    AdaptiveSideLayout(
                        modifier = Modifier
                            .fillMaxSize()
                            .universalTriggerPadding()
                    ) {
                        Column(
                            modifier = Modifier
                                .align(if (isWidescreen) Alignment.Center else Alignment.BottomCenter)
                                .gradientOverlay(
                                    topHeight = topInset + 12.dp,
                                    bottomHeight = bottomInset + 12.dp,
                                    scrollState = contentScrollState,
                                )
                                .verticalScroll(contentScrollState)
                                .padding(top = topInset + buttonPadding, bottom = bottomInset + buttonPadding),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                                AssistChip(
                                    modifier = Modifier.padding(bottom = 8.dp),
                                    onClick = { },
                                    label = {
                                        Text(
                                            text = stringResource(
                                                R.string.current_version,
                                                version.toString()
                                            ) + "_" + buildConfig,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        labelColor = MaterialTheme.colorScheme.onBackground
                                    )
                                )
                            }

                            FilledTonalButton(
                                colors = surfaceButtonColors,
                                modifier = Modifier
                                    .widthIn(max = 400.dp)
                                    .fillMaxWidth()
                                    .padding(vertical = 1.dp)
                                    .height(80.dp),
                                shape = getCardShape(CardPosition.Top),
                                onClick = {
                                    showPrivacyDialog = true
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.privacy_tip),
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(
                                        stringResource(R.string.privacy_security),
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
                                onClick = { showDeveloperEmailDialog = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.mail),
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(
                                        stringResource(R.string.write_to_developer),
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
                                    startActivity(Intent(context, TranslationActivity::class.java))
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(
                                        stringResource(R.string.help_translate),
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
                                shape = getCardShape(CardPosition.Bottom),
                                onClick = {
                                    context.startActivity(
                                        Intent(
                                            context,
                                            ThirdPartyLibraries::class.java
                                        )
                                    )
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.rounded_license_24),
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(
                                        stringResource(R.string.third_party_licenses),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            Spacer(Modifier.height(heightFraction(0.01f)))
                        }
                    }
                }
            }
        }
    }

    private fun openDeveloperEmail(includeDetails: Boolean) {
        val body = if (includeDetails) {
            getString(
                R.string.developer_email_details_body,
                Build.MANUFACTURER,
                Build.MODEL,
                Build.VERSION.RELEASE,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE,
                BuildConfig.BUILD_TYPE,
            )
        } else {
            null
        }
        openDeveloperEmailDraft(subject = "Feedback for the Cursorchik app", body = body)
    }
}
