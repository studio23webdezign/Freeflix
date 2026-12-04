package com.studio23webdezign.freeflix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studio23webdezign.freeflix.data.remote.CatalogueCard
import com.studio23webdezign.freeflix.data.remote.SupabaseCatalogueRepository

private val DetailInk = Color(0xFF090D16)
private val DetailPanel = Color(0xFF151D2B)
private val DetailAccent = Color(0xFF35D0C2)
private val DetailMuted = Color(0xFF9AA8BA)

@Composable
fun TitleDetailScreen(titleId: String, onBack: () -> Unit) {
    val repository = remember { SupabaseCatalogueRepository() }
    val uriHandler = LocalUriHandler.current
    var title by remember(titleId) { mutableStateOf<CatalogueCard?>(null) }
    var offers by remember(titleId) { mutableStateOf(emptyList<com.studio23webdezign.freeflix.data.remote.VerifiedOffer>()) }
    var loading by remember(titleId) { mutableStateOf(true) }
    var error by remember(titleId) { mutableStateOf<String?>(null) }
    var offerError by remember(titleId) { mutableStateOf<String?>(null) }

    LaunchedEffect(titleId) {
        repository.loadPublishedTitle(titleId).fold(
            onSuccess = { title = it },
            onFailure = { error = it.message ?: "Could not load this title." }
        )
        repository.loadVerifiedOffers(titleId, "ZA").fold(
            onSuccess = { offers = it },
            onFailure = { offerError = it.message ?: "Availability could not be checked." }
        )
        loading = false
    }

    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp)) {
        TextButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = null, tint = DetailAccent)
            Spacer(Modifier.width(6.dp))
            Text("Back to catalogue", color = DetailAccent)
        }
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DetailAccent)
            }
            error != null -> Text(error.orEmpty(), color = DetailMuted, modifier = Modifier.padding(16.dp))
            title != null -> {
                val item = title!!
                Box(
                    Modifier.fillMaxWidth().height(190.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(Color(0xFF173A4A), Color(0xFF20233C), DetailPanel)
                            ), RoundedCornerShape(20.dp)
                        ).padding(20.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Text(item.kind.uppercase(), color = DetailAccent, fontSize = 11.sp, letterSpacing = 2.sp)
                        Text(item.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text("Released ${item.releaseYear}", color = Color(0xFFD0D9E5), fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("ABOUT THIS TITLE", color = DetailAccent, fontSize = 11.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(item.synopsis ?: "No synopsis has been supplied by the metadata source.", color = DetailMuted, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(26.dp))
                Text("WATCH AVAILABILITY · SOUTH AFRICA", color = DetailAccent, fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                when {
                    offerError != null -> Text(offerError.orEmpty(), color = DetailMuted, fontSize = 12.sp)
                    offers.isEmpty() -> Text(
                        "No currently verified free offer is available for this title in South Africa. This does not rule out availability in other territories.",
                        color = DetailMuted, fontSize = 13.sp, lineHeight = 19.sp
                    )
                    else -> offers.forEach { offer ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            colors = CardDefaults.cardColors(containerColor = DetailPanel),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(offer.sourceName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${offer.offerType.replace('_', ' ').uppercase()} · ${if (offer.accountRequired) "Account required" else "No account flag"}",
                                    color = DetailMuted, fontSize = 11.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { uriHandler.openUri(offer.watchUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DetailAccent, contentColor = DetailInk)
                                ) { Text("Open official provider", fontWeight = FontWeight.Bold) }
                                Text(
                                    if (offer.playbackMethod == "media3_authorized_stream")
                                        "Authorised in-app playback is eligible, but the player connection is not implemented yet. Use the provider link for now."
                                    else "This provider requires its approved playback method; FREEFLIX opens the official provider page.",
                                    color = DetailMuted, fontSize = 10.sp, lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
