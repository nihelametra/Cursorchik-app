package com.nihelametra.cursorchik

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nihelametra.cursorchik.platform.openDeveloperEmailDraft
import com.nihelametra.cursorchik.ui.components.appTextButtonColors
import com.nihelametra.cursorchik.ui.components.universalTriggerPadding
import com.nihelametra.cursorchik.ui.components.widerDialog
import com.nihelametra.cursorchik.ui.components.widerDialogProperties
import com.nihelametra.cursorchik.ui.theme.CursorchikTheme
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

class TranslationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val entries = loadTranslationEntries()

        setContent {
            CursorchikTheme {
                TranslationScreen(
                    entries = entries,
                    onBack = ::finish,
                    onOpenEmail = { language, translations ->
                        openDeveloperEmailDraft(
                            subject = getString(R.string.translation_email_subject),
                            body = getString(R.string.translation_email_body, language, translations),
                        )
                    },
                )
            }
        }
    }
}

private data class TranslationEntry(val key: String, val source: String, val current: String)

private fun Context.loadTranslationEntries(): List<TranslationEntry> {
    val english = createConfigurationContext(
        Configuration(resources.configuration).apply { setLocale(Locale.ENGLISH) },
    ).resources
    val catalog = resources.obtainTypedArray(R.array.translation_catalog)
    return try {
        List(catalog.length()) { index ->
            val id = catalog.getResourceId(index, 0)
            TranslationEntry(resources.getResourceEntryName(id), english.getString(id), getString(id))
        }.sortedBy { it.source.trimStart().lowercase() }
    } finally {
        catalog.recycle()
    }
}

private val suggestionsSaver = Saver<SnapshotStateMap<String, String>, Bundle>(
    save = { suggestions ->
        Bundle().apply { suggestions.forEach { (key, value) -> putString(key, value) } }
    },
    restore = { saved ->
        mutableStateMapOf<String, String>().apply {
            saved.keySet().forEach { key -> saved.getString(key)?.let { put(key, it) } }
        }
    },
)

@Composable
private fun TranslationScreen(
    entries: List<TranslationEntry>,
    onBack: () -> Unit,
    onOpenEmail: (language: String, translations: String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var editingKey by rememberSaveable { mutableStateOf<String?>(null) }
    var targetLanguageTag by rememberSaveable { mutableStateOf<String?>(null) }
    var showEmailDialog by rememberSaveable { mutableStateOf(false) }
    val suggestions = rememberSaveable(saver = suggestionsSaver) { mutableStateMapOf<String, String>() }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val duplicates = remember(entries) {
        entries.groupingBy { it.source }.eachCount().filterValues { it > 1 }.keys
    }
    val visibleEntries = remember(entries, query) {
        val search = query.trim()
        entries.filter { entry ->
            entry.source.contains(search, ignoreCase = true) ||
                entry.current.contains(search, ignoreCase = true) ||
                entry.key.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) { insets ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .consumeWindowInsets(insets)
                .imePadding()
                .universalTriggerPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                    Text(
                        text = stringResource(R.string.help_translate),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        listState.requestScrollToItem(0)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.translation_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                listState.requestScrollToItem(0)
                            }) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.translation_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                )
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    LazyColumn(state = listState) {
                        if (visibleEntries.isEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.translation_no_results),
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                        items(visibleEntries, key = { it.key }) { entry ->
                            val suggestion = suggestions[entry.key]
                            val secondaryText = suggestion
                                ?: entry.current.takeIf { it != entry.source }
                                ?: entry.key.takeIf { entry.source in duplicates }
                            ListItem(
                                modifier = Modifier.clickable(role = Role.Button) {
                                    focusManager.clearFocus()
                                    editingKey = entry.key
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = {
                                    Text(
                                        entry.source.trim().ifEmpty { entry.key },
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = if (secondaryText != null) {
                                    { Text(secondaryText.trim(), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                                } else null,
                                trailingContent = {
                                    if (suggestion != null) {
                                        Icon(Icons.Rounded.Check, stringResource(R.string.translation_saved))
                                    } else {
                                        Icon(painterResource(R.drawable.chevron_right), contentDescription = null)
                                    }
                                },
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        showEmailDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    enabled = suggestions.isNotEmpty(),
                ) {
                    Text(stringResource(R.string.translation_email_action, suggestions.size))
                }
            }
        }
    }

    entries.firstOrNull { it.key == editingKey }?.let { entry ->
        TranslationEditor(
            entry = entry,
            suggestion = suggestions[entry.key],
            onDismiss = { editingKey = null },
            onSave = { text ->
                if (text.isBlank()) suggestions.remove(entry.key) else suggestions[entry.key] = text
                editingKey = null
            },
        )
    }

    if (showEmailDialog) {
        val currentLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
        val targetLocale = targetLanguageTag?.let(Locale::forLanguageTag) ?: currentLocale
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            properties = widerDialogProperties(),
            modifier = Modifier.widerDialog(),
            title = { Text(stringResource(R.string.translation_email_subject)) },
            text = {
                TranslationLanguageDropdown(
                    displayLocale = currentLocale,
                    selectedLocale = targetLocale,
                    onSelect = { targetLanguageTag = it.toLanguageTag() },
                )
            },
            confirmButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        val translations = entries.mapNotNull { entry ->
                            suggestions[entry.key]?.let { "[${entry.key}]\n$it" }
                        }.joinToString("\n\n")
                        val languageName = targetLocale.getDisplayName(currentLocale)
                        showEmailDialog = false
                        onOpenEmail("$languageName [${targetLocale.toLanguageTag()}]", translations)
                    },
                ) {
                    Text(stringResource(R.string.translation_open_email))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmailDialog = false }, colors = appTextButtonColors()) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

private data class TranslationLanguageOption(val locale: Locale, val name: String, val searchText: String)

private val languageSearchMarks = Regex("""\p{M}+""")
private val languageSearchWhitespace = Regex("""\s+""")

private fun String.normalizeLanguageSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(languageSearchMarks, "")
        .lowercase(Locale.ROOT)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TranslationLanguageDropdown(
    displayLocale: Locale,
    selectedLocale: Locale,
    onSelect: (Locale) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val menuScrollState = rememberScrollState()
    val options = remember(displayLocale) {
        val collator = Collator.getInstance(displayLocale)
        (deviceTranslationLocales() + displayLocale)
            .distinctBy(Locale::toLanguageTag)
            .map { locale ->
                val name = locale.getDisplayName(displayLocale)
                val searchText = listOf(
                    name,
                    locale.getDisplayName(locale),
                    locale.getDisplayName(Locale.ENGLISH),
                    locale.toLanguageTag(),
                ).joinToString(" ").normalizeLanguageSearch()
                TranslationLanguageOption(locale, name, searchText)
            }
            .sortedWith(compareBy(collator) { it.name })
    }
    val filteredOptions = remember(options, query) {
        if (query.isBlank()) {
            options
        } else {
            val terms = query.trim().normalizeLanguageSearch().split(languageSearchWhitespace)
            options.filter { option -> terms.all { it in option.searchText } }
        }
    }

    LaunchedEffect(query, expanded) { menuScrollState.scrollTo(0) }

    fun closeMenu() {
        expanded = false
        query = ""
        focusManager.clearFocus()
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (it) expanded = true else closeMenu() },
    ) {
        OutlinedTextField(
            value = if (expanded) query else selectedLocale.getDisplayName(displayLocale),
            onValueChange = {
                query = it
                expanded = true
            },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth(),
            label = { Text(stringResource(R.string.translation_target_language)) },
            placeholder = { Text(stringResource(R.string.translation_search_languages)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(
                    expanded = expanded,
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.SecondaryEditable),
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = ::closeMenu,
            modifier = Modifier.heightIn(max = 320.dp),
            scrollState = menuScrollState,
        ) {
            if (filteredOptions.isEmpty()) {
                Text(
                    text = stringResource(R.string.translation_no_matching_languages),
                    modifier = Modifier.padding(ExposedDropdownMenuDefaults.ItemContentPadding)
                        .padding(vertical = 12.dp),
                )
            }
            filteredOptions.forEach { (locale, name) ->
                val isSelected = locale == selectedLocale
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(locale)
                        closeMenu()
                    },
                    modifier = Modifier.semantics { selected = isSelected },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null) }
                    } else null,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@SuppressLint("DiscouragedApi")
private fun deviceTranslationLocales(): List<Locale> {
    val system = Resources.getSystem()
    // Android Settings reads its locale list from this framework resource.
    val supported = system.getIdentifier("supported_locales", "array", "android")
    val locales = if (supported != 0) {
        system.getStringArray(supported).map(Locale::forLanguageTag)
    } else {
        Locale.getAvailableLocales().asList()
    }
    val pseudoLocaleTags = setOf("en-XA", "ar-XB")
    return locales.filter { it.language.isNotEmpty() && it.toLanguageTag() !in pseudoLocaleTags }
}

private val formatPlaceholder = Regex("""%\d+\$[a-zA-Z]""")

@Composable
private fun TranslationEditor(
    entry: TranslationEntry,
    suggestion: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by rememberSaveable(entry.key) { mutableStateOf(suggestion.orEmpty()) }
    val removeSuggestion = suggestion != null && text.isBlank()
    val actionLabel = if (removeSuggestion) R.string.translation_remove else R.string.translation_save
    val placeholders = remember(entry.source) {
        formatPlaceholder.findAll(entry.source).map { it.value }.distinct().joinToString(", ")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = widerDialogProperties(),
        modifier = Modifier.widerDialog(),
        title = { Text(stringResource(R.string.translation_edit_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TranslationText(R.string.translation_source_text, entry.source)
                if (entry.current != entry.source) {
                    TranslationText(R.string.translation_current_text, entry.current)
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.translation_suggestion)) },
                    minLines = 2,
                    maxLines = 5,
                )
                if (placeholders.isNotEmpty()) {
                    Text(
                        stringResource(R.string.translation_keep_placeholders, placeholders),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank() || removeSuggestion,
                colors = appTextButtonColors(),
                onClick = { onSave(text) },
            ) {
                Text(stringResource(actionLabel))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = appTextButtonColors()) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun TranslationText(label: Int, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        SelectionContainer { Text(text) }
    }
}
