@file:OptIn(ExperimentalMaterial3Api::class)

package com.nihelametra.cursorchik

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.nihelametra.cursorchik.settings.SettingsKeys
import com.nihelametra.cursorchik.settings.SettingsRepository
import com.nihelametra.cursorchik.settings.SettingsState
import com.nihelametra.cursorchik.ui.components.gradientOverlay
import com.nihelametra.cursorchik.ui.theme.CursorchikTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExclusionsActivity : ComponentActivity() {
    companion object {
        const val EXTRA_IS_PICKER = "extra_is_picker"
        const val EXTRA_REPO_KEY = "extra_repo_key"
    }

    override fun onPause() {
        SettingsRepository.writeAsync(this, SettingsKeys.EXCLUDED_APPS, SettingsState.excludedApps.value)
        super.onPause()
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isPicker = intent.getBooleanExtra(EXTRA_IS_PICKER, false)
        val repoKeyName = intent.getStringExtra(EXTRA_REPO_KEY) ?: ""

        setContent {
            CursorchikTheme {
                Scaffold { scaffoldPadding ->
                    Box(
                        Modifier
//                            .padding(scaffoldPadding)
//                            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                    ) {
                        var appItems by remember { mutableStateOf<List<AppItem>?>(null) }
                        val scrollState = rememberScrollState()

                        LaunchedEffect(Unit) {
                            appItems = loadAppList(this@ExclusionsActivity, packageManager)
                        }

                        if (appItems == null) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator()
                            }
                        } else {
                            PackageListScreen(
                                appItems = appItems!!,
                                scrollState = scrollState,
                                modifier = Modifier.padding(
                                    start = scaffoldPadding.calculateStartPadding(androidx.compose.ui.platform.LocalLayoutDirection.current),
                                    end = scaffoldPadding.calculateEndPadding(androidx.compose.ui.platform.LocalLayoutDirection.current)
                                ),
                                isPicker = isPicker,
                                repoKeyName = repoKeyName,
                                onFinish = { finish() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PackageListScreen(
    appItems: List<AppItem>,
    scrollState: androidx.compose.foundation.ScrollState,
    modifier: Modifier = Modifier,
    isPicker: Boolean = false,
    repoKeyName: String = "",
    onFinish: () -> Unit = {}
) {
    var items by remember { mutableStateOf(appItems) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .gradientOverlay(
                topHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 24.dp,
                bottomHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp,
                steepness = 0.1f
            )
            .verticalScroll(scrollState)
    ) {
        Spacer(Modifier.height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding()))
        items.forEach { appItem ->
            AppItemRow(
                appItem = appItem,
                isPicker = isPicker,
                onCheckedChange = { isChecked ->
                    if (isPicker) {
                        scope.launch {
                            val key = when (repoKeyName) {
                                SettingsKeys.BELOW_LEFT_PACKAGE.name -> SettingsKeys.BELOW_LEFT_PACKAGE
                                SettingsKeys.BELOW_RIGHT_PACKAGE.name -> SettingsKeys.BELOW_RIGHT_PACKAGE
                                SettingsKeys.ABOVE_LEFT_PACKAGE.name -> SettingsKeys.ABOVE_LEFT_PACKAGE
                                SettingsKeys.ABOVE_RIGHT_PACKAGE.name -> SettingsKeys.ABOVE_RIGHT_PACKAGE
                                else -> null
                            }
                            key?.let {
                                SettingsRepository.write(context, it, appItem.packageName)
                                when (repoKeyName) {
                                    SettingsKeys.BELOW_LEFT_PACKAGE.name -> SettingsState.belowLeftPackage.value = appItem.packageName
                                    SettingsKeys.BELOW_RIGHT_PACKAGE.name -> SettingsState.belowRightPackage.value = appItem.packageName
                                    SettingsKeys.ABOVE_LEFT_PACKAGE.name -> SettingsState.aboveLeftPackage.value = appItem.packageName
                                    SettingsKeys.ABOVE_RIGHT_PACKAGE.name -> SettingsState.aboveRightPackage.value = appItem.packageName
                                }
                            }
                            onFinish()
                        }
                    } else {
                        items = items.map { currentItem ->
                            if (currentItem.packageName == appItem.packageName) currentItem.copy(isChecked = isChecked) else currentItem
                        }
                        val exclusions = items.filter { it.isChecked }.map { it.packageName }
                        SettingsState.excludedApps.value = exclusions.toSet()
                    }
                }
            )

        }
        Spacer(Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
    }
}

data class AppItem(
    val name: String,
    val packageName: String,
    var icon: Drawable,
    var isChecked: Boolean
)

@Composable
fun AppItemRow(
    appItem: AppItem,
    isPicker: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!appItem.isChecked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            bitmap = appItem.icon.toBitmap().asImageBitmap(),
            contentDescription = "${appItem.name} Icon",
            modifier = Modifier
                .size(50.dp)
        )
        Text(
            modifier = Modifier
                .padding(16.dp)
                .weight(1F),
            text = appItem.name,
            style = MaterialTheme.typography.bodyLarge
        )
        if (!isPicker) {
            Checkbox(
                modifier = Modifier.padding(0.dp),
                checked = appItem.isChecked,
                onCheckedChange = null
            )
        }
    }
}

suspend fun loadAppList(
    activity: ExclusionsActivity,
    packageManager: PackageManager
): List<AppItem> = withContext(Dispatchers.IO) {
    val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val currentPackageName = activity.packageName
    val launcherApps: List<ResolveInfo> =
        packageManager.queryIntentActivities(launcherIntent, 0)
    val appItems = launcherApps.mapNotNull { resolveInfo ->
        val packageName = resolveInfo.activityInfo.packageName
        if (packageName == currentPackageName) {
            null
        } else {
            AppItem(
                name = resolveInfo.loadLabel(packageManager).toString(),
                packageName = packageName,
                icon = resolveInfo.loadIcon(packageManager),
                isChecked = false
            )
        }
    }
    val storedExclusions = SettingsState.excludedApps.value
    storedExclusions.let { exclusions ->
        appItems.forEach { item ->
            if (item.packageName in exclusions) {
                item.isChecked = true
            }
        }
    }
    appItems
}
