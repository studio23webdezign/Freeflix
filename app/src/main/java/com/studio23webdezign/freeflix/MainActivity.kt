package com.studio23webdezign.freeflix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.studio23webdezign.freeflix.data.remote.CatalogueCard
import com.studio23webdezign.freeflix.data.remote.SupabaseCatalogueRepository
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF090D16)
private val Panel = Color(0xFF151D2B)
private val Accent = Color(0xFF35D0C2)
private val Muted = Color(0xFF9AA8BA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FreeflixApp() }
    }
}

@Composable
fun FreeflixApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedTitleId by remember { mutableStateOf<String?>(null) }
    MaterialTheme {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    val tabs = listOf(
                        "Home" to Icons.Default.Home,
                        "Movies" to Icons.Default.Movie,
                        "Series" to Icons.Default.Tv,
                        "Search" to Icons.Default.Search,
                        "My List" to Icons.Default.FavoriteBorder
                    )
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(selected = selectedTab == index, onClick = { selectedTab = index },
                            icon = { Icon(tab.second, contentDescription = tab.first) }, label = { Text(tab.first) })
                    }
                }
            }
        ) { padding ->
            if (selectedTab == 3 && selectedTitleId == null) {
                AudioSearchScreen(Modifier.padding(padding))
            } else {
            Column(Modifier.fillMaxSize().background(Ink).padding(padding).padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("FREEFLIX", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("FREE ENTERTAINMENT, DISCOVERED.", color = Muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
                    }
                    Surface(color = Panel, shape = RoundedCornerShape(50)) {
                        Text("1990 — TODAY", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
                if (selectedTitleId != null) {
                    TitleDetailScreen(titleId = selectedTitleId!!, onBack = { selectedTitleId = null })
                } else when (selectedTab) {
                    0 -> HomeScreen(onTitleClick = { selectedTitleId = it })
                    1 -> CatalogueScreen(title = "Movies", kind = "movie", showSearch = true, onTitleClick = { selectedTitleId = it })
                    2 -> CatalogueScreen(title = "Series", kind = "series", showSearch = true, onTitleClick = { selectedTitleId = it })
                    3 -> AudioSearchScreen()
                    else -> CataloguePlaceholder("My List", "Saved titles will appear here when watchlist sync is connected.")
                }
            }
            }
        }
    }
}

@Composable
private fun HomeScreen(onTitleClick: (String) -> Unit) {
    val repository = remember { SupabaseCatalogueRepository() }
    var catalogue by remember { mutableStateOf<List<CatalogueCard>>(emptyList()) }
    var loadingCatalogue by remember { mutableStateOf(true) }
    var catalogueError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repository.loadPublishedTitles().fold(
            onSuccess = { catalogue = it; catalogueError = null },
            onFailure = { catalogueError = it.message ?: "Could not load the catalogue." }
        )
        loadingCatalogue = false
    }
    Text("YOUR NEXT WATCH", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Box(Modifier.fillMaxWidth().height(205.dp)
        .background(Brush.linearGradient(listOf(Color(0xFF173A4A), Color(0xFF20233C), Color(0xFF111827))), RoundedCornerShape(22.dp))
        .padding(20.dp), contentAlignment = Alignment.BottomStart) {
        Column {
            Text("A world of free streaming.", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Movies and series from trusted UK and US sources.", color = Color(0xFFD0D9E5), fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)) {
                Text("Explore catalogue", fontWeight = FontWeight.Bold)
            }
        }
    }
    Spacer(Modifier.height(26.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Browse collections", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("1990+", color = Accent, fontSize = 12.sp)
    }
    Spacer(Modifier.height(12.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(listOf("Classic films", "TV series", "Documentaries", "Recently added")) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Text(item, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp))
            }
        }
    }
    Spacer(Modifier.height(24.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Recently added", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("${catalogue.size} titles", color = Accent, fontSize = 12.sp)
    }
    Spacer(Modifier.height(10.dp))
    when {
        loadingCatalogue -> CircularProgressIndicator(color = Accent, modifier = Modifier.size(24.dp))
        catalogueError != null -> Text("Catalogue connection: ${catalogueError}", color = Muted, fontSize = 12.sp)
        catalogue.isEmpty() -> Text(
            "No titles have been published yet. Approved sources will populate the catalogue after the first scan.",
            color = Muted, fontSize = 12.sp, lineHeight = 18.sp
        )
        else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(catalogue, key = { it.id }) { title ->
                Card(
                    modifier = Modifier.width(210.dp).clickable { onTitleClick(title.id) },
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(title.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2)
                        Spacer(Modifier.height(6.dp))
                        Text("${title.kind.uppercase()}  •  ${title.releaseYear}", color = Accent, fontSize = 10.sp)
                        title.synopsis?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = Muted, fontSize = 11.sp, maxLines = 3, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
    Text("SOURCE DISCOVERY", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Your catalogue starts here", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("The backend is connected. Provider discovery will activate when a source has passed its terms and playback review.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = {}, enabled = false) { Text("Scan for updates") }
            Text("The scan endpoint and approved provider connectors are still being built.", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun CataloguePlaceholder(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(top = 28.dp)) {
        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(20.dp))
        Text("Your verified catalogue will appear here once source integrations are connected.", color = Muted, fontSize = 12.sp)
    }
}
