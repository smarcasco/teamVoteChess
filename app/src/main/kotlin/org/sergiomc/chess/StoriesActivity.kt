package org.sergiomc.chess

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import org.sergiomc.chess.data.Story
import org.sergiomc.chess.presentation.ui.screens.StoriesViewModel

@AndroidEntryPoint
class StoriesActivity : ComponentActivity() {

    companion object {
        const val EXTRA_LANGUAGE_CODE = "extra_language_code"
    }

    private val viewModel: StoriesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val langCode = intent?.getStringExtra(EXTRA_LANGUAGE_CODE)
            val uiLanguage = AppLanguage.fromCode(langCode)
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                StoriesScreen(
                    viewModel = viewModel,
                    uiLanguage = uiLanguage,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
fun StoriesScreen(viewModel: StoriesViewModel, uiLanguage: AppLanguage, onBack: () -> Unit) {
    val context = LocalContext.current
    val stories by viewModel.stories.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var categoryExpanded by remember { mutableStateOf(false) }
    var subcategoryExpanded by remember { mutableStateOf(false) }
    var storyExpanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("") }
    var selectedSubcategory by remember { mutableStateOf("") }
    var selectedStory by remember { mutableStateOf<Story?>(null) }
    var whiteName by remember { mutableStateOf("") }
    var blackName by remember { mutableStateOf("") }
    var guessOption by remember { mutableStateOf("both") } // "white", "black", "both"

    fun localized(map: Map<String, String>?, lang: AppLanguage, fallback: String = ""): String {
        if (map == null || map.isEmpty()) return fallback
        return map[lang.code] ?: map[AppLanguage.Spanish.code] ?: map[AppLanguage.English.code] ?: map.values.firstOrNull() ?: fallback
    }

    fun replaceProtagonists(text: String): String {
        var result = text
        if (whiteName.isNotBlank()) {
            result = result.replace(Regex("\\bblancas\\b", RegexOption.IGNORE_CASE), whiteName)
            result = result.replace(Regex("\\bblanco\\b", RegexOption.IGNORE_CASE), whiteName)
            result = result.replace(Regex("\\bwhite\\b", RegexOption.IGNORE_CASE), whiteName)
        }
        if (blackName.isNotBlank()) {
            result = result.replace(Regex("\\bnegras\\b", RegexOption.IGNORE_CASE), blackName)
            result = result.replace(Regex("\\bnegro\\b", RegexOption.IGNORE_CASE), blackName)
            result = result.replace(Regex("\\bblack\\b", RegexOption.IGNORE_CASE), blackName)
        }
        return result
    }

    fun localizedP(map: Map<String, String>?, lang: AppLanguage, fallback: String = "") =
        replaceProtagonists(localized(map, lang, fallback))

    val categories = remember(stories) {
        stories.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val subcategories = remember(stories, selectedCategory) {
        if (selectedCategory.isBlank()) emptyList()
        else stories.filter { it.category == selectedCategory }.map { it.subcategory }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(stories, selectedCategory, selectedSubcategory) {
        stories.filter { s ->
            (selectedCategory.isBlank() || s.category == selectedCategory) &&
                    (selectedSubcategory.isBlank() || s.subcategory == selectedSubcategory)
        }.take(50)
    }

    // Reset selected story when filter changes and it no longer matches
    LaunchedEffect(filtered) {
        if (selectedStory != null && filtered.none { it.id == selectedStory!!.id }) {
            selectedStory = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // ── Top bar ──
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (uiLanguage == AppLanguage.Spanish) "Historias" else "Stories",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
        }

        // ── Filters: category & subcategory ──
        OutlinedCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                // Category
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { categoryExpanded = true }) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (selectedCategory.isBlank()) (if (uiLanguage == AppLanguage.Spanish) "Todas las categorías" else "All categories") else selectedCategory,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        DropdownMenuItem(text = { Text(if (uiLanguage == AppLanguage.Spanish) "Todas" else "All") }, onClick = {
                            selectedCategory = ""; selectedSubcategory = ""; categoryExpanded = false
                        })
                        categories.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = {
                                selectedCategory = cat; selectedSubcategory = ""; categoryExpanded = false
                            })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Subcategory
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { subcategoryExpanded = true }) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (selectedSubcategory.isBlank()) (if (uiLanguage == AppLanguage.Spanish) "Todas las subcategorías" else "All subcategories") else selectedSubcategory,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }
                    DropdownMenu(expanded = subcategoryExpanded, onDismissRequest = { subcategoryExpanded = false }) {
                        DropdownMenuItem(text = { Text(if (uiLanguage == AppLanguage.Spanish) "Todas" else "All") }, onClick = {
                            selectedSubcategory = ""; subcategoryExpanded = false
                        })
                        subcategories.forEach { sub ->
                            DropdownMenuItem(text = { Text(sub) }, onClick = {
                                selectedSubcategory = sub; subcategoryExpanded = false
                            })
                        }
                    }
                }
            }
        }

        // ── Protagonist names ──
        OutlinedCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(
                    text = if (uiLanguage == AppLanguage.Spanish) "Nombres de protagonistas" else "Protagonist names",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = whiteName,
                        onValueChange = { whiteName = it },
                        label = { Text(if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = blackName,
                        onValueChange = { blackName = it },
                        label = { Text(if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // ── Loading / Error / Empty states ──
        when {
            isLoading && stories.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            error != null && stories.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "Error al cargar las historias:" else "Error loading stories:",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(text = error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { viewModel.loadStories() }) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Reintentar" else "Retry")
                    }
                }
                return@Column
            }
            !isLoading && stories.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "No hay historias disponibles" else "No stories available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Column
            }
        }

        // ── Story combo (max 50) ──
        val storyLabel = selectedStory
            ?.let { localizedP(it.name, uiLanguage, it.id) }
            ?: if (uiLanguage == AppLanguage.Spanish) "Selecciona una historia…" else "Select a story…"

        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { storyExpanded = true }) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = storyLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            }
            DropdownMenu(
                expanded = storyExpanded,
                onDismissRequest = { storyExpanded = false },
                modifier = Modifier.fillMaxWidth(0.9f)
            ) {
                filtered.forEach { story ->
                    DropdownMenuItem(
                        text = { Text(localizedP(story.name, uiLanguage, story.id)) },
                        onClick = {
                            selectedStory = story
                            storyExpanded = false
                        }
                    )
                }
                if (filtered.size == 50) {
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (uiLanguage == AppLanguage.Spanish) "Máximo 50 resultados. Usa los filtros para refinar." else "Maximum 50 results. Use filters to narrow down.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { storyExpanded = false }
                    )
                }
            }
        }

        // ── Selected story detail ──
        selectedStory?.let { st ->
            OutlinedCard(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    // Name
                    Text(
                        text = localizedP(st.name, uiLanguage, st.id),
                        style = MaterialTheme.typography.titleMedium
                    )

                    // Category / Subcategory
                    if (st.category.isNotBlank() || st.subcategory.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val catLabel = if (uiLanguage == AppLanguage.Spanish) "Categoría" else "Category"
                        val subLabel = if (uiLanguage == AppLanguage.Spanish) "Subcategoría" else "Subcategory"
                        val cs = buildList {
                            if (st.category.isNotBlank()) add("$catLabel: ${st.category}")
                            if (st.subcategory.isNotBlank()) add("$subLabel: ${st.subcategory}")
                        }.joinToString("  •  ")
                        Text(text = cs, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Description
                    if (st.description.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = localizedP(st.description, uiLanguage),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Play button
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "Adivinar movimientos de:" else "Guess moves for:",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("white", "black", "both").forEach { option ->
                            val label = when (option) {
                                "white" -> if (uiLanguage == AppLanguage.Spanish) "Blancas" else "White"
                                "black" -> if (uiLanguage == AppLanguage.Spanish) "Negras" else "Black"
                                else -> if (uiLanguage == AppLanguage.Spanish) "Ambos" else "Both"
                            }
                            Button(
                                onClick = { guessOption = option },
                                modifier = Modifier.weight(1f),
                                colors = if (guessOption == option) {
                                    androidx.compose.material3.ButtonDefaults.buttonColors()
                                } else {
                                    androidx.compose.material3.ButtonDefaults.filledTonalButtonColors()
                                }
                            ) {
                                Text(text = label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val currentUserUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                            // Allow editing if the user created the story OR if the user has the global isCreator flag
                            val isCreator = (st.createdBy.isNotEmpty() && st.createdBy == currentUserUid) || (userProfile?.isCreator == true)

                            val intent = Intent(context, ChessActivity::class.java).apply {
                                putExtra(ChessActivity.EXTRA_STORY_ID, st.id)
                                putExtra(ChessActivity.EXTRA_LANGUAGE_CODE, uiLanguage.code)
                                putExtra(ChessActivity.EXTRA_STORY_WHITE_NAME, whiteName)
                                putExtra(ChessActivity.EXTRA_STORY_BLACK_NAME, blackName)
                                putExtra(ChessActivity.EXTRA_GUESS_MODE_OPTION, guessOption)
                                putExtra(ChessActivity.EXTRA_IS_CREATOR, isCreator)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (uiLanguage == AppLanguage.Spanish) "Jugar" else "Play",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
