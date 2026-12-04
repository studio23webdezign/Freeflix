package com.studio23webdezign.freeflix

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studio23webdezign.freeflix.data.remote.CatalogueCard
import com.studio23webdezign.freeflix.data.remote.SupabaseCatalogueRepository
import kotlinx.coroutines.delay

@Composable
fun CatalogueScreen(
    title: String,
    kind: String? = null,
    showSearch: Boolean = true,
    onTitleClick: (String) -> Unit = {}
) {
    val repository = remember { SupabaseCatalogueRepository() }
    var search by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<CatalogueCard>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(kind, search, refreshKey) {
        delay(300)
        loading = true
        repository.loadPublishedTitles(limit = 50, kind = kind, search = search).fold(
            onSuccess = {
                items = it
                error = null
            },
            onFailure = {
                error = it.message ?: "Could not load titles."
            }
        )
        loading = false
    }

    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Verified free-to-watch titles", color = Color(0xFF9AA8BA), fontSize = 12.sp)
            }
            IconButton(onClick = { refreshKey++ }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh catalogue", tint = Color(0xFF35D0C2))
            }
        }
        if (showSearch) {
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search titles") },
                placeholder = { Text("Movie, series or keyword") }
            )
        }
        Spacer(Modifier.height(16.dp))
        when {
            loading -> CircularProgressIndicator(color = Color(0xFF35D0C2))
            error != null -> {
                Text(error.orEmpty(), color = Color(0xFF9AA8BA), fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Button(onClick = { refreshKey++ }) { Text("Try again") }
            }
            items.isEmpty() -> Text(
                if (search.length >= 2) "No published titles match your search."
                else "No titles have been published yet. The catalogue will fill when an authorised source is connected.",
                color = Color(0xFF9AA8BA),
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            else -> {
                Text("${items.size} titles", color = Color(0xFF35D0C2), fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEach { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onTitleClick(item.id) },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF151D2B)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(item.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(Modifier.height(5.dp))
                                Text("${item.kind.uppercase()}  •  ${item.releaseYear}", color = Color(0xFF35D0C2), fontSize = 11.sp)
                                item.synopsis?.let {
                                    Spacer(Modifier.height(7.dp))
                                    Text(it, color = Color(0xFF9AA8BA), fontSize = 12.sp, lineHeight = 17.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
