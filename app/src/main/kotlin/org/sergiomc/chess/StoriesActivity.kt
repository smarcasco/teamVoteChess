package org.sergiomc.chess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
    val stories by viewModel.stories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    var selected by remember { mutableStateOf<Story?>(null) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var subcategoryExpanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("") }
    var selectedSubcategory by remember { mutableStateOf("") }
    var whiteName by remember { mutableStateOf("") }
    var blackName by remember { mutableStateOf("") }

    fun localized(map: Map<String, String>?, lang: AppLanguage, fallback: String = "") : String {
        if (map == null || map.isEmpty()) return fallback
        return map[lang.code] ?: map[AppLanguage.Spanish.code] ?: map[AppLanguage.English.code] ?: map.values.firstOrNull() ?: fallback
    }

    /** Replaces "white/blanco/blancas" and "black/negro/negras" with the chosen protagonist names. */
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

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        // Top bar
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (uiLanguage == AppLanguage.Spanish) "Historias" else "Stories",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
        }

        // Category / Subcategory filters
        OutlinedCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                // Category selector
                OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { categoryExpanded = true }) {
                    androidx.compose.foundation.layout.Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = if (selectedCategory.isBlank()) (if (uiLanguage == AppLanguage.Spanish) "Todas las categorías" else "All categories") else selectedCategory, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                    DropdownMenuItem(text = { Text(if (uiLanguage == AppLanguage.Spanish) "Todas" else "All") }, onClick = {
                        selectedCategory = ""
                        selectedSubcategory = ""
                        categoryExpanded = false
                    })
                    categories.forEach { cat ->
                        DropdownMenuItem(text = { Text(cat) }, onClick = {
                            selectedCategory = cat
                            selectedSubcategory = ""
                            categoryExpanded = false
                        })
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Subcategory selector
                OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { subcategoryExpanded = true }) {
                    androidx.compose.foundation.layout.Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = if (selectedSubcategory.isBlank()) (if (uiLanguage == AppLanguage.Spanish) "Todas las subcategorías" else "All subcategories") else selectedSubcategory, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(expanded = subcategoryExpanded, onDismissRequest = { subcategoryExpanded = false }) {
                    DropdownMenuItem(text = { Text(if (uiLanguage == AppLanguage.Spanish) "Todas" else "All") }, onClick = {
                        selectedSubcategory = ""
                        subcategoryExpanded = false
                    })
                    subcategories.forEach { sub ->
                        DropdownMenuItem(text = { Text(sub) }, onClick = {
                            selectedSubcategory = sub
                            subcategoryExpanded = false
                        })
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
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

        // Loading / Error / Empty states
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
                    Text(
                        text = error ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { viewModel.loadStories() }) {
                        Text(if (uiLanguage == AppLanguage.Spanish) "Reintentar" else "Retry")
                    }
                }
            }
            !isLoading && stories.isEmpty() -> {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (uiLanguage == AppLanguage.Spanish) "No hay historias disponibles" else "No stories available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val filtered = remember(stories, selectedCategory, selectedSubcategory) {
            stories.filter { s ->
                (selectedCategory.isBlank() || s.category == selectedCategory) &&
                        (selectedSubcategory.isBlank() || s.subcategory == selectedSubcategory)
            }
        }

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(filtered) { story ->
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable {
                            selected = story
                            viewModel.loadMovesFor(story.id)
                        }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = localizedP(story.name, uiLanguage, story.id), style = MaterialTheme.typography.titleMedium)
                        // Show category / subcategory if present
                        if (story.category.isNotBlank() || story.subcategory.isNotBlank()) {
                            val catLabel = if (uiLanguage == AppLanguage.Spanish) "Categoría" else "Category"
                            val subLabel = if (uiLanguage == AppLanguage.Spanish) "Subcategoría" else "Subcategory"
                            val cs = buildList {
                                if (story.category.isNotBlank()) add("$catLabel: ${story.category}")
                                if (story.subcategory.isNotBlank()) add("$subLabel: ${story.subcategory}")
                            }.joinToString("  •  ")
                            Text(text = cs, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (story.description.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = localizedP(story.description, uiLanguage), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Selected story details
        selected?.let { st ->
            val moves by viewModel.selectedStoryMoves.collectAsState()
            OutlinedCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                    Text(text = localizedP(st.name, uiLanguage, st.id), style = MaterialTheme.typography.titleMedium)
                    if (st.category.isNotBlank() || st.subcategory.isNotBlank()) {
                        val catLabel = if (uiLanguage == AppLanguage.Spanish) "Categoría" else "Category"
                        val subLabel = if (uiLanguage == AppLanguage.Spanish) "Subcategoría" else "Subcategory"
                        val cs = buildList {
                            if (st.category.isNotBlank()) add("$catLabel: ${st.category}")
                            if (st.subcategory.isNotBlank()) add("$subLabel: ${st.subcategory}")
                        }.joinToString("  •  ")
                        Text(text = cs, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (st.description.isNotEmpty()) Text(text = localizedP(st.description, uiLanguage), style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (moves.isEmpty()) {
                        Text(text = if (uiLanguage == AppLanguage.Spanish) "Sin movimientos cargados" else "No moves loaded", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        moves.forEach { mv ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(text = "${if (uiLanguage == AppLanguage.Spanish) "Movimiento" else "Move"} ${mv.moveIndex}", style = MaterialTheme.typography.labelLarge)
                                if (mv.description.isNotEmpty()) {
                                    Text(text = localizedP(mv.description, uiLanguage), style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(text = "${if (uiLanguage == AppLanguage.Spanish) "Correcta" else "Correct"}: ${mv.correctMove ?: "-"}", style = MaterialTheme.typography.bodySmall)
                                val defaultMap = mv.moves["default"]
                                mv.moves.filterKeys { it != "default" }.forEach { (san, descMap) ->
                                    Text(text = "$san: ${localizedP(descMap, uiLanguage)}", style = MaterialTheme.typography.bodySmall)
                                }
                                val defaultText = defaultMap?.let { localizedP(it, uiLanguage) }
                                    ?: if (uiLanguage == AppLanguage.Spanish) "No es correcto, inténtalo de nuevo" else "That's not correct, try again"
                                Text(text = "${if (uiLanguage == AppLanguage.Spanish) "Otros" else "Others"}: $defaultText", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
