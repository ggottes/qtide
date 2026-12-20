package com.qtide.app.ui.music

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.music.CatalogRepository
import com.qtide.app.music.DownloadRequest
import com.qtide.app.music.RemoteAlbum
import com.qtide.app.music.ServiceOffer
import com.qtide.app.music.ServiceTrack
import com.qtide.app.music.bestQualityLabelOf
import com.qtide.app.music.playItemFor
import com.qtide.app.music.releaseKindOf
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.LoadingState
import com.qtide.app.ui.components.PillButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QualityTags
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.core.model.Service
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun PlayerBottomBar(onOpenPlayer: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val playState by container.player.state.collectAsStateWithLifecycle()
    Column(modifier = Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
        MiniPlayerBar(state = playState, player = container.player, onOpen = onOpenPlayer)
    }
}

/** Album / single / EP page: header, per-service availability with quality, track list. */
@Composable
fun AlbumDetailScreen(
    service: Service,
    title: String,
    artist: String,
    onBack: () -> Unit,
    onOpenArtist: (Service, String) -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val library = container.library
    val downloads = container.downloads
    val player = container.player
    val tracks by library.tracks.collectAsStateWithLifecycle()

    var allTracks by remember { mutableStateOf<List<ServiceTrack>>(emptyList()) }
    var offers by remember { mutableStateOf<List<ServiceOffer>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(service, title, artist) {
        loading = true
        coroutineScope {
            val t = async { container.catalog.albumTracks(service, title, artist) }
            val o = async { container.catalog.albumAvailability(title, artist) }
            allTracks = t.await()
            offers = o.await()
        }
        loading = false
    }

    val artwork = remember(allTracks) { allTracks.firstNotNullOfOrNull { it.candidate.artworkUrl } }
    val kind = releaseKindOf(allTracks.size.takeIf { it > 0 } ?: 1)
    val artistName = artist.ifBlank { allTracks.firstOrNull()?.candidate?.artist?.trim().orEmpty() }

    fun requestFor(track: ServiceTrack, index: Int): DownloadRequest =
        CatalogRepository.downloadRequestOf(track, trackNumber = index + 1)

    QtideScaffold(
        topBar = { ExpressiveTopBar(title = title, onBack = onBack) },
        bottomBar = { PlayerBottomBar(onOpenPlayer) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = rememberScrollState(),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArt(model = artwork, size = 116.dp, corner = 18.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (artistName.isNotBlank()) {
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenArtist(service, artistName) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = listOfNotNull(
                            kindLabel(kind),
                            stringResource(R.string.library_artist_tracks_count, allTracks.size),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    bestQualityLabelOf(allTracks)?.let { label ->
                        QualityTags(
                            summary = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.Start),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    text = stringResource(R.string.library_play_all),
                    onClick = {
                        if (allTracks.isNotEmpty()) {
                            player.playQueue(allTracks.map { library.playItemFor(it) }, 0)
                        }
                    },
                    iconRes = R.drawable.ic_symbol_play_arrow,
                    enabled = allTracks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    text = stringResource(R.string.library_download_all),
                    onClick = {
                        var added = 0
                        allTracks.forEachIndexed { index, track ->
                            if (downloads.enqueue(requestFor(track, index))) added++
                        }
                        Toast.makeText(
                            context,
                            context.getString(R.string.library_download_queued, title),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    iconRes = R.drawable.ic_symbol_download,
                    variant = ButtonVariant.TONAL,
                    enabled = allTracks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                )
            }

            if (loading) {
                LoadingState()
            } else {
                SectionHeader(title = stringResource(R.string.library_services_title))
                offers.forEach { offer ->
                    ServiceAvailabilityRow(offer = offer)
                }

                SectionHeader(title = stringResource(R.string.library_section_tracks))
                if (allTracks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.library_no_results_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    allTracks.forEachIndexed { index, track ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%02d", index + 1),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, end = 6.dp),
                            )
                            RemoteTrackRow(
                                offer = track,
                                modifier = Modifier.weight(1f),
                                offers = emptyList(),
                                library = library,
                                downloads = downloads,
                                onPlay = {
                                    player.playQueue(allTracks.map { library.playItemFor(it) }, index)
                                },
                                requestOverride = requestFor(track, index),
                            )
                        }
                        if (index < allTracks.lastIndex) QtideDivider()
                    }
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

/** Artist page: per-service availability, releases (albums/singles/EPs) and songs. */
@Composable
fun ArtistDetailScreen(
    service: Service,
    name: String,
    onBack: () -> Unit,
    onOpenAlbum: (Service, String, String) -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val library = container.library
    val downloads = container.downloads
    val player = container.player

    var tracks by remember { mutableStateOf<List<ServiceTrack>>(emptyList()) }
    var perService by remember { mutableStateOf<List<Pair<Service, List<ServiceTrack>>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(service, name) {
        loading = true
        val services = container.connectedServices().ifEmpty { listOf(service) }
        val result: List<Pair<Service, List<ServiceTrack>>> = coroutineScope {
            services.map { svc ->
                async { svc to container.catalog.artistTracks(svc, name) }
            }.map { it.await() }
        }
        perService = result
        val primary = result.firstOrNull { it.first == service }?.second?.takeIf { it.isNotEmpty() }
            ?: result.maxByOrNull { it.second.size }?.second.orEmpty()
        tracks = primary.distinctBy { it.candidate.id }
        loading = false
    }

    val offers = perService.map { (svc, list) ->
        if (list.isEmpty()) {
            ServiceOffer(svc, null)
        } else {
            ServiceOffer(svc, bestQualityLabelOf(list), stringResource(R.string.library_artist_tracks_count, list.size))
        }
    }
    val releases = remember(tracks) { container.catalog.albumsFrom(tracks) }
    val artwork = remember(tracks) { tracks.firstNotNullOfOrNull { it.candidate.artworkUrl } }
    val primaries = remember(tracks) { tracks }

    QtideScaffold(
        topBar = { ExpressiveTopBar(title = name, onBack = onBack) },
        bottomBar = { PlayerBottomBar(onOpenPlayer) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = rememberScrollState(),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverArt(model = artwork, size = 92.dp, corner = 46.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            stringResource(R.string.library_artist_tracks_count, tracks.size),
                            stringResource(R.string.library_artist_releases) + ": " + releases.size,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (loading) {
                LoadingState()
            } else {
                SectionHeader(title = stringResource(R.string.library_services_title))
                offers.forEach { offer -> ServiceAvailabilityRow(offer = offer) }

                if (releases.isNotEmpty()) {
                    SectionHeader(title = stringResource(R.string.library_artist_releases))
                    releases.forEachIndexed { index, album ->
                        ReleaseRow(album = album, onClick = { onOpenAlbum(album.service, album.title, album.artist) })
                        if (index < releases.lastIndex) QtideDivider()
                    }
                }

                if (tracks.isNotEmpty()) {
                    SectionHeader(title = stringResource(R.string.library_artist_popular))
                    tracks.forEachIndexed { index, track ->
                        RemoteTrackRow(
                            offer = track,
                            offers = listOf(track),
                            library = library,
                            downloads = downloads,
                            onPlay = { player.playQueue(primaries.map { library.playItemFor(it) }, index) },
                        )
                        if (index < tracks.lastIndex) QtideDivider()
                    }
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun ReleaseRow(album: RemoteAlbum, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CoverArt(model = album.artworkUrl, size = 52.dp, corner = 12.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    kindLabel(album.kind),
                    stringResource(R.string.library_artist_tracks_count, album.tracks.size),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        bestQualityLabelOf(album.tracks)?.let { label ->
            QualityTags(
                summary = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_symbol_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
