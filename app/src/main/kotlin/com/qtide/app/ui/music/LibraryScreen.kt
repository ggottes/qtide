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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.qtide.app.music.CatalogSearch
import com.qtide.app.music.DownloadState
import com.qtide.app.music.LibraryStore
import com.qtide.app.music.LocalAlbum
import com.qtide.app.music.LocalArtist
import com.qtide.app.music.MusicTrack
import com.qtide.app.music.PlayItem
import com.qtide.app.music.RemoteAlbum
import com.qtide.app.music.RemoteArtist
import com.qtide.app.music.ReleaseKind
import com.qtide.app.music.ServiceTrack
import com.qtide.app.music.TrackGroup
import com.qtide.app.music.playItemFor
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.EmptyState
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.LoadingState
import com.qtide.app.ui.components.PillSegmentedControl
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QualityTags
import com.qtide.app.ui.components.RootTopBarActions
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.ui.navigation.FloatingNavBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.core.model.Service
import kotlinx.coroutines.delay

@Composable
fun kindLabel(kind: ReleaseKind): String = stringResource(
    when (kind) {
        ReleaseKind.ALBUM -> R.string.library_kind_album
        ReleaseKind.SINGLE -> R.string.library_kind_single
        ReleaseKind.EP -> R.string.library_kind_ep
    },
)

/**
 * Library root tab: searches the connected services and filters the local library (albums,
 * singles, artists, songs) with the download queue under its own filter.
 */
@Composable
fun LibraryScreen(
    onSelectTab: (RootTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenAlbum: (Service, String, String) -> Unit,
    onOpenArtist: (Service, String) -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val library = container.library
    val downloads = container.downloads
    val player = container.player

    val tracks by library.tracks.collectAsStateWithLifecycle()
    val tasks by downloads.tasks.collectAsStateWithLifecycle()
    val scanning by library.scanning.collectAsStateWithLifecycle()
    val playState by player.state.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<CatalogSearch?>(null) }
    var searching by remember { mutableStateOf(false) }
    var expandedAlbum by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedArtist by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRemove by remember { mutableStateOf<MusicTrack?>(null) }

    LaunchedEffect(Unit) {
        library.scan(container.storageNow())
    }
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isEmpty()) {
            result = null
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(450)
        result = container.catalog.search(q)
        searching = false
    }

    val albums = remember(tracks) { LibraryStore.albumsOf(tracks) }
    val artists = remember(tracks) { LibraryStore.artistsOf(tracks) }
    val activeTasks = tasks.filter { it.state == DownloadState.QUEUED || it.state == DownloadState.RUNNING }
    val finishedTasks = tasks.any { it.state == DownloadState.DONE || it.state == DownloadState.FAILED || it.state == DownloadState.CANCELED }

    fun playLocal(list: List<MusicTrack>, start: Int) {
        player.playQueue(list.map { PlayItem.of(it) }, start)
    }

    fun removeTrack(track: MusicTrack) {
        container.storageNow().delete(track.storagePath)
        library.remove(track.id)
        Toast.makeText(context, context.getString(R.string.library_deleted), Toast.LENGTH_SHORT).show()
    }

    QtideScaffold(
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.library_title),
                actions = {
                    RootTopBarActions(onOpenDiagnostics = onOpenDiagnostics, onOpenSettings = onOpenSettings)
                },
            )
        },
        bottomBar = {
            Column {
                MiniPlayerBar(state = playState, player = player, onOpen = onOpenPlayer)
                FloatingNavBar(selected = RootTab.LIBRARY, onSelect = onSelectTab)
            }
        },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = rememberScrollState(),
        ) {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.library_search_hint)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_symbol_search), contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(painterResource(R.drawable.ic_symbol_close), contentDescription = stringResource(R.string.cancel))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
            )
            Spacer(Modifier.height(6.dp))

            if (activeTasks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { filter = 4; query = "" }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_symbol_download),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.library_active_downloads, activeTasks.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (query.isNotBlank()) {
                SearchResults(
                    query = query.trim(),
                    searching = searching,
                    result = result,
                    hasServices = container.connectedServices().isNotEmpty(),
                    localTracks = tracks,
                    library = library,
                    downloads = downloads,
                    onPlayLocal = { list, start -> playLocal(list, start) },
                    onPlayRemote = { offers, start ->
                        player.playQueue(offers.map { library.playItemFor(it) }, start)
                    },
                    onOpenAlbum = onOpenAlbum,
                    onOpenArtist = onOpenArtist,
                )
            } else {
                PillSegmentedControl(
                    options = listOf(
                        stringResource(R.string.library_filter_all),
                        stringResource(R.string.library_filter_albums),
                        stringResource(R.string.library_filter_singles),
                        stringResource(R.string.library_filter_artists),
                        stringResource(R.string.library_filter_downloads),
                    ),
                    selectedIndex = filter.coerceIn(0, 4),
                    onSelect = { filter = it },
                )
                if (scanning) {
                    Text(
                        text = stringResource(R.string.library_scanning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                    )
                }
                when (filter) {
                    1, 2 -> {
                        val wanted = if (filter == 1) albums.filter { it.kind != ReleaseKind.SINGLE } else albums.filter { it.kind == ReleaseKind.SINGLE }
                        if (wanted.isEmpty()) {
                            EmptyState(
                                iconRes = R.drawable.ic_symbol_library_music,
                                title = stringResource(R.string.library_empty_title),
                                text = stringResource(R.string.library_empty_text),
                            )
                        } else {
                            wanted.forEachIndexed { index, album ->
                                LocalAlbumRow(
                                    album = album,
                                    expanded = expandedAlbum == album.key,
                                    onToggle = { expandedAlbum = if (expandedAlbum == album.key) null else album.key },
                                    onPlayAll = { playLocal(album.tracks, 0) },
                                    onPlayTrack = { track -> playLocal(album.tracks, album.tracks.indexOf(track)) },
                                    onRemove = { pendingRemove = it },
                                )
                                if (index < wanted.lastIndex) QtideDivider()
                            }
                        }
                    }
                    3 -> {
                        if (artists.isEmpty()) {
                            EmptyState(
                                iconRes = R.drawable.ic_symbol_person,
                                title = stringResource(R.string.library_empty_title),
                                text = stringResource(R.string.library_empty_text),
                            )
                        } else {
                            artists.forEachIndexed { index, artist ->
                                LocalArtistRow(
                                    artist = artist,
                                    expanded = expandedArtist == artist.key,
                                    onToggle = { expandedArtist = if (expandedArtist == artist.key) null else artist.key },
                                    onPlayAll = { playLocal(artist.tracks, 0) },
                                    onPlayTrack = { track -> playLocal(artist.tracks, artist.tracks.indexOf(track)) },
                                    onRemove = { pendingRemove = it },
                                )
                                if (index < artists.lastIndex) QtideDivider()
                            }
                        }
                    }
                    4 -> {
                        if (tasks.isEmpty()) {
                            EmptyState(
                                iconRes = R.drawable.ic_symbol_download,
                                title = stringResource(R.string.download_unknown),
                                text = stringResource(R.string.download_unknown_text),
                            )
                        } else {
                            if (finishedTasks) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextActionButton(
                                        text = stringResource(R.string.download_clear_finished),
                                        onClick = { downloads.clearFinished() },
                                    )
                                }
                            }
                            tasks.forEach { task ->
                                DownloadTaskRow(task = task, downloads = downloads)
                                QtideDivider()
                            }
                        }
                    }
                    else -> {
                        if (albums.isEmpty()) {
                            EmptyState(
                                iconRes = R.drawable.ic_symbol_library_music,
                                title = stringResource(R.string.library_empty_title),
                                text = stringResource(R.string.library_empty_text),
                            )
                        } else {
                            SectionHeader(title = stringResource(R.string.library_section_albums))
                            albums.forEachIndexed { index, album ->
                                LocalAlbumRow(
                                    album = album,
                                    expanded = expandedAlbum == album.key,
                                    onToggle = { expandedAlbum = if (expandedAlbum == album.key) null else album.key },
                                    onPlayAll = { playLocal(album.tracks, 0) },
                                    onPlayTrack = { track -> playLocal(album.tracks, album.tracks.indexOf(track)) },
                                    onRemove = { pendingRemove = it },
                                )
                                if (index < albums.lastIndex) QtideDivider()
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }

    pendingRemove?.let { track ->
        ConfirmDialog(
            title = stringResource(R.string.library_remove_confirm_title),
            text = stringResource(R.string.library_remove_confirm_text, track.title),
            confirmLabel = stringResource(R.string.library_remove_download),
            onConfirm = {
                pendingRemove = null
                removeTrack(track)
            },
            onDismiss = { pendingRemove = null },
        )
    }
}

@Composable
private fun LocalAlbumRow(
    album: LocalAlbum,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayTrack: (MusicTrack) -> Unit,
    onRemove: (MusicTrack) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CoverArt(model = album.artworkModel, size = 56.dp, corner = 12.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        album.artist.takeIf { it.isNotBlank() },
                        album.year?.toString(),
                        kindLabel(album.kind),
                        stringResource(R.string.library_artist_tracks_count, album.tracks.size),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LibraryStore.bestQualityLabel(album.tracks)?.let { label ->
                    QualityTags(
                        summary = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.Start),
                    )
                }
            }
            IconButton(onClick = onPlayAll) {
                Icon(
                    painter = painterResource(R.drawable.ic_symbol_play_arrow),
                    contentDescription = stringResource(R.string.library_play_all),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (expanded) {
            Column(modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                album.tracks.forEach { track ->
                    LocalTrackRow(track = track, onPlay = { onPlayTrack(track) }, onRemove = { onRemove(track) })
                }
            }
        }
    }
}

@Composable
private fun LocalArtistRow(
    artist: LocalArtist,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayTrack: (MusicTrack) -> Unit,
    onRemove: (MusicTrack) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CoverArt(model = artist.artworkModel, size = 50.dp, corner = 25.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.library_artist_tracks_count, artist.tracks.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onPlayAll) {
                Icon(
                    painter = painterResource(R.drawable.ic_symbol_play_arrow),
                    contentDescription = stringResource(R.string.library_play_all),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (expanded) {
            Column(modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                artist.tracks.forEach { track ->
                    LocalTrackRow(track = track, onPlay = { onPlayTrack(track) }, onRemove = { onRemove(track) })
                }
            }
        }
    }
}

@Composable
private fun SearchResults(
    query: String,
    searching: Boolean,
    result: CatalogSearch?,
    hasServices: Boolean,
    localTracks: List<MusicTrack>,
    library: LibraryStore,
    downloads: com.qtide.app.music.DownloadManager,
    onPlayLocal: (List<MusicTrack>, Int) -> Unit,
    onPlayRemote: (List<ServiceTrack>, Int) -> Unit,
    onOpenAlbum: (Service, String, String) -> Unit,
    onOpenArtist: (Service, String) -> Unit,
) {
    val norm = query.lowercase()
    val localMatches = remember(query, localTracks) {
        localTracks.filter { t ->
            t.title.lowercase().contains(norm) || t.artist.lowercase().contains(norm) || t.album.lowercase().contains(norm)
        }
    }
    if (localMatches.isNotEmpty()) {
        SectionHeader(title = stringResource(R.string.library_section_local))
        localMatches.forEach { track ->
            LocalTrackRow(
                track = track,
                onPlay = { onPlayLocal(localMatches, localMatches.indexOf(track)) },
            )
            QtideDivider()
        }
    }
    if (searching) {
        LoadingState(label = stringResource(R.string.library_searching))
        return
    }
    val res = result ?: return
    val groups = res.tracks
    val primaries = remember(groups) { groups.map { it.primary } }
    if (groups.isNotEmpty()) {
        SectionHeader(title = stringResource(R.string.library_section_tracks))
        groups.forEachIndexed { index, group ->
            RemoteTrackRow(
                offer = group.primary,
                offers = group.offers,
                library = library,
                downloads = downloads,
                onPlay = { onPlayRemote(primaries, index) },
            )
            QtideDivider()
        }
    }
    if (res.albums.isNotEmpty()) {
        SectionHeader(title = stringResource(R.string.library_section_albums))
        res.albums.forEachIndexed { index, album ->
            RemoteAlbumRow(album = album, onClick = { onOpenAlbum(album.service, album.title, album.artist) })
            if (index < res.albums.lastIndex) QtideDivider()
        }
    }
    if (res.artists.isNotEmpty()) {
        SectionHeader(title = stringResource(R.string.library_section_artists))
        res.artists.forEachIndexed { index, artist ->
            RemoteArtistRow(artist = artist, onClick = { onOpenArtist(artist.service, artist.name) })
            if (index < res.artists.lastIndex) QtideDivider()
        }
    }
    if (groups.isEmpty() && res.albums.isEmpty() && res.artists.isEmpty() && localMatches.isEmpty()) {
        EmptyState(
            iconRes = R.drawable.ic_symbol_search,
            title = stringResource(if (hasServices) R.string.library_no_results else R.string.library_remote_offline),
            text = if (hasServices) stringResource(R.string.library_no_results_text) else null,
        )
    }
}

@Composable
private fun RemoteAlbumRow(album: RemoteAlbum, onClick: () -> Unit) {
    val best = album.tracks.maxByOrNull { com.qtide.app.music.qualityRank(it.candidate) }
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
                    album.artist.takeIf { it.isNotBlank() },
                    kindLabel(album.kind),
                    stringResource(R.string.library_artist_tracks_count, album.tracks.size),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (best != null) {
                OffersLine(offers = album.tracks.distinctBy { it.service })
                Text(
                    text = best.qualitySummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_symbol_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RemoteArtistRow(artist: RemoteArtist, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CoverArt(model = artist.artworkUrl, size = 48.dp, corner = 24.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.library_artist_tracks_count, artist.tracks.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_symbol_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
