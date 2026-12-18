package com.example.videohub

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore("videohub")

private val bookmarksKey = stringPreferencesKey("bookmarks")
private val recentKey = stringPreferencesKey("recent")
private val homepageKey = stringPreferencesKey("homepage")
private const val DEFAULT_HOMEPAGE = "https://www.youtube.com"

@Serializable
data class Bookmark(val title: String, val url: String)

private val json = Json { ignoreUnknownKeys = true }

private suspend fun loadList(context: Context, key: Preferences.Key<String>): List<Bookmark> {
    val storedValue = context.dataStore.data.first()[key].orEmpty()
    return runCatching {
        if (storedValue.isBlank()) emptyList() else json.decodeFromString<List<Bookmark>>(storedValue)
    }.getOrDefault(emptyList())
}

private suspend fun saveList(
    context: Context,
    key: Preferences.Key<String>,
    items: List<Bookmark>
) {
    context.dataStore.edit { preferences ->
        preferences[key] = json.encodeToString(items)
    }
}

private suspend fun pushRecent(context: Context, bookmark: Bookmark) {
    val existing = loadList(context, recentKey)
    val updated = buildList {
        add(bookmark)
        addAll(existing.filterNot { it.url.equals(bookmark.url, ignoreCase = true) })
    }.take(30)
    saveList(context, recentKey, updated)
}

private suspend fun deleteBookmark(context: Context, url: String) {
    val updated = loadList(context, bookmarksKey).filterNot {
        it.url.equals(url, ignoreCase = true)
    }
    saveList(context, bookmarksKey, updated)
}

private fun normalizedUrl(value: String): String {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return trimmed
    return if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

object BrowserLauncher {
    private val bravePackages = listOf(
        "com.brave.browser",
        "com.brave.browser_beta",
        "com.brave.browser_nightly"
    )

    fun findBrave(ctx: Context): String? {
        return bravePackages.firstOrNull { packageName ->
            runCatching {
                ctx.packageManager.getPackageInfo(packageName, 0)
            }.isSuccess
        }
    }

    fun open(ctx: Context, url: String) {
        val bravePackage = findBrave(ctx)
        if (bravePackage != null) {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setUrlBarHidingEnabled(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .build()

            customTabsIntent.intent.setPackage(bravePackage)
            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(ctx, Uri.parse(url))
            return
        }

        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=com.brave.browser")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            ctx.startActivity(marketIntent)
        } catch (_: Exception) {
            val webStoreIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=com.brave.browser")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(webStoreIntent)
        }
    }
}

private val VideoHubColors = darkColorScheme(
    primary = Color(0xFFFF0033),
    onPrimary = Color.White,
    secondary = Color(0xFFFF5275),
    onSecondary = Color.White,
    background = Color(0xFF090909),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF151515),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF252525),
    onSurfaceVariant = Color(0xFFD0D0D0)
)

@Composable
private fun VideoHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VideoHubColors,
        content = content
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VideoHubTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = "dashboard"
    ) {
        composable("dashboard") {
            Dashboard(nav = navController)
        }
        composable("settings") {
            Settings(nav = navController)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dashboard(nav: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var bookmarks by remember { mutableStateOf<List<Bookmark>>(emptyList()) }
    var recent by remember { mutableStateOf<List<Bookmark>>(emptyList()) }
    var homepage by remember { mutableStateOf(DEFAULT_HOMEPAGE) }
    var showAddDialog by remember { mutableStateOf(false) }
    val currentBackStackEntry by nav.currentBackStackEntryAsState()

    LaunchedEffect(currentBackStackEntry) {
        bookmarks = loadList(context, bookmarksKey)
        recent = loadList(context, recentKey)
        homepage = context.dataStore.data.first()[homepageKey] ?: DEFAULT_HOMEPAGE
    }

    fun openAndRecord(bookmark: Bookmark) {
        BrowserLauncher.open(context, bookmark.url)
        scope.launch {
            pushRecent(context, bookmark)
            recent = loadList(context, recentKey)
        }
    }

    fun submitSearch() {
        val entered = query.trim()
        if (entered.isNotEmpty()) {
            val url = if (entered.startsWith("http", ignoreCase = true)) {
                entered
            } else {
                "https://www.youtube.com/results?search_query=${Uri.encode(entered)}"
            }
            openAndRecord(Bookmark(title = entered, url = url))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("VideoHub") },
                actions = {
                    IconButton(onClick = { nav.navigate("settings") }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add bookmark")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search YouTube or paste URL") },
                trailingIcon = {
                    IconButton(onClick = { submitSearch() }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        openAndRecord(
                            Bookmark(
                                title = "Home",
                                url = homepage.ifBlank { DEFAULT_HOMEPAGE }
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Home")
                }
                Button(
                    onClick = {
                        openAndRecord(Bookmark("m.YouTube", "https://m.youtube.com"))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("m.YouTube")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bookmarks", style = MaterialTheme.typography.titleMedium)
            }

            if (bookmarks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No bookmarks — tap + to add",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(bookmarks, key = { it.url }) { bookmark ->
                        ListItem(
                            headlineContent = { Text(bookmark.title, maxLines = 1) },
                            supportingContent = {
                                Text(
                                    bookmark.url,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingContent = {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            deleteBookmark(context, bookmark.url)
                                            bookmarks = loadList(context, bookmarksKey)
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete bookmark"
                                    )
                                }
                            },
                            modifier = Modifier.clickable { openAndRecord(bookmark) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.weight(1f))
                if (recent.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                saveList(context, recentKey, emptyList())
                                recent = emptyList()
                            }
                        }
                    ) {
                        Text("Clear")
                    }
                }
            }

            if (recent.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No recent links yet",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(recent, key = { it.url }) { item ->
                        ListItem(
                            headlineContent = { Text(item.title, maxLines = 1) },
                            supportingContent = {
                                Text(
                                    item.url,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.clickable { openAndRecord(item) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBookmarkDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, enteredUrl ->
                val bookmark = Bookmark(
                    title = title.trim().ifBlank { enteredUrl },
                    url = normalizedUrl(enteredUrl)
                )
                scope.launch {
                    val existing = loadList(context, bookmarksKey)
                    val updated = buildList {
                        add(bookmark)
                        addAll(existing.filterNot {
                            it.url.equals(bookmark.url, ignoreCase = true)
                        })
                    }
                    saveList(context, bookmarksKey, updated)
                    bookmarks = loadList(context, bookmarksKey)
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun AddBookmarkDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, url: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("URL") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), url.trim()) },
                enabled = url.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Settings(nav: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var homepage by remember { mutableStateOf(DEFAULT_HOMEPAGE) }
    var bravePackage by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        homepage = context.dataStore.data.first()[homepageKey] ?: DEFAULT_HOMEPAGE
        bravePackage = BrowserLauncher.findBrave(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Homepage URL", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = homepage,
                onValueChange = {
                    homepage = it
                    saved = false
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("https://www.youtube.com") }
            )
            Button(
                onClick = {
                    val valueToSave = normalizedUrl(homepage)
                    scope.launch {
                        context.dataStore.edit { preferences ->
                            preferences[homepageKey] = valueToSave
                        }
                        homepage = valueToSave
                        saved = true
                    }
                },
                enabled = homepage.trim().isNotEmpty()
            ) {
                Text(if (saved) "Saved ✓" else "Save")
            }

            Text(
                text = bravePackage?.let { "✓ Brave detected: $it" }
                    ?: "Brave not installed — links will open Play Store",
                color = if (bravePackage != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Text(
                text = "Note: Brave's internal settings (shields, search engine) can only be changed inside Brave itself.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
