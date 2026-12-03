package com.studio23webdezign.freeflix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
            Column(Modifier.fillMaxSize().background(Ink).padding(padding).padding(horizontal = 20.dp)) {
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
                when (selectedTab) {
                    0 -> HomeScreen()
                    1 -> CataloguePlaceholder("Movies", "Explore free-to-watch films from verified sources.")
                    2 -> CataloguePlaceholder("Series", "Discover series, seasons and episodes from verified sources.")
                    3 -> CataloguePlaceholder("Search", "Search the FREEFLIX catalogue.")
                    else -> CataloguePlaceholder("My List", "Your saved titles will appear here.")
                }
            }
        }
    }
}

@Composable
private fun HomeScreen() {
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
    Text("SOURCE DISCOVERY", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Your catalogue starts here", color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("No providers have been connected yet. The source scanner will populate this area as approved integrations are added.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            Button(onClick = {}, enabled = false) { Text("Scan for updates") }
            Text("Scanner setup is the next development milestone.", color = Muted, fontSize = 10.sp)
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
