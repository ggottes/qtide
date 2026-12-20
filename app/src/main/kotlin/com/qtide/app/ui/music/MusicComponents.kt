package com.qtide.app.ui.music

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.qtide.app.R
import com.qtide.app.music.CatalogRepository
import com.qtide.app.music.DownloadManager
import com.qtide.app.music.DownloadState
import com.qtide.app.music.DownloadTask
import com.qtide.app.music.LibraryStore
import com.qtide.app.music.MusicTrack
import com.qtide.app.music.PlayItem
import com.qtide.app.music.PlaybackState
import com.qtide.app.music.PlayerEngine
import com.qtide.app.music.ServiceOffer
import com.qtide.app.music.ServiceTrack
import com.qtide.app.music.playItemFor
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.QualityTags
import java.io.File
import java.util.Locale

/** Cover art: remote URL through Coil or a local cached cover file; album glyph when missing. */
@Composable
fun CoverArt(
    model: String?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    corner: Dp = 10.dp,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (model.isNullOrBlank()) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_album),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.42f),
            )
        } else {
            val data: Any = if (model.startsWith("http", ignoreCase = true)) model else File(model)
            AsyncImage(
                model = data,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSec = ms / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

fun formatDurationSec(sec: Double?): String? {
    if (sec == null || sec <= 0.0) return null
    return formatDuration((sec * 1000.0).toLong())
}

/** Per-service availability row: service tile, brand name and its best quality (or "not found"). */
@Composable
fun ServiceAvailabilityRow(offer: ServiceOffer, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandTile(glyph = BrandGlyph.of(offer.service), size = 28.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = offer.service.brandName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            )
            if (offer.detail != null) {
                Text(
                    text = offer.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (offer.label != null) {
            QualityTags(
                summary = offer.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            )
        } else {
            Text(
                text = stringResource(R.string.library_services_none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Small per-service quality line shown under a grouped track row. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OffersLine(offers: List<ServiceTrack>, modifier: Modifier = Modifier) {
    if (offers.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (offer in offers) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandTile(glyph = BrandGlyph.of(offer.service), size = 18.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = offer.qualitySummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Enqueues [offer] as a download and toasts the result. */
@Composable
fun rememberDownloadAction(downloads: DownloadManager): (ServiceTrack) -> Unit {
    val context = LocalContext.current
    return { offer ->
        val req = CatalogRepository.downloadRequestOf(offer)
        val already = downloads.tasks.value.any {
            it.request.key == req.key && (it.state == DownloadState.QUEUED || it.state == DownloadState.RUNNING)
        }
        val added = downloads.enqueue(req)
        if (added || already) {
            Toast.makeText(context, context.getString(R.string.library_download_queued, offer.candidate.title), Toast.LENGTH_SHORT).show()
        }
    }
}

/** A remote track row: tap to play, trailing download/check button, optional remove button. */
@Composable
fun RemoteTrackRow(
    offer: ServiceTrack,
    modifier: Modifier = Modifier,
    offers: List<ServiceTrack> = listOf(offer),
    library: LibraryStore? = null,
    downloads: DownloadManager? = null,
    onPlay: (() -> Unit)? = null,
    trailingRemove: MusicTrack? = null,
    onRemove: (() -> Unit)? = null,
    requestOverride: com.qtide.app.music.DownloadRequest? = null,
) {
    val context = LocalContext.current
    val downloaded = library?.isDownloaded(offer.service.slug, offer.candidate.id) == true
    val active = downloads?.tasks?.value?.any {
        it.request.service == offer.service.slug && it.request.trackId == offer.candidate.id &&
            (it.state == DownloadState.QUEUED || it.state == DownloadState.RUNNING)
    } == true
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onPlay != null) Modifier.clickable(onClick = onPlay) else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CoverArt(model = offer.candidate.artworkUrl, size = 46.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = offer.candidate.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOfNotNull(
                offer.candidate.artist?.takeIf { it.isNotBlank() },
                offer.candidate.album?.takeIf { it.isNotBlank() },
                formatDurationSec(offer.candidate.durationSec),
            ).joinToString(" · ")
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OffersLine(offers = offers)
            if (trailingRemove != null) {
                Text(
                    text = trailingRemove.storagePath,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (downloads != null && trailingRemove == null) {
            IconButton(
                onClick = {
                    if (!downloaded && !active) {
                        val req = requestOverride ?: CatalogRepository.downloadRequestOf(offer)
                        if (downloads.enqueue(req)) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.library_download_queued, offer.candidate.title),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
            ) {
                val icon = when {
                    downloaded -> R.drawable.ic_symbol_check
                    active -> R.drawable.ic_symbol_download
                    else -> R.drawable.ic_symbol_download
                }
                Icon(
                    painter = painterResource(icon),
                    contentDescription = stringResource(R.string.library_download_all),
                    tint = if (downloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailingRemove != null && onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.ic_symbol_delete),
                    contentDescription = stringResource(R.string.library_remove_download),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A track already in the local library: plays its file, remove button optional. */
@Composable
fun LocalTrackRow(
    track: MusicTrack,
    onPlay: () -> Unit,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CoverArt(model = track.coverModel, size = 46.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOfNotNull(
                track.artist.takeIf { it.isNotBlank() },
                track.album.takeIf { it.isNotBlank() },
                formatDuration(track.durationMs).takeIf { track.durationMs > 0L },
                track.format?.uppercase()?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!track.qualityLabel.isNullOrBlank()) {
                QualityTags(
                    summary = track.qualityLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                )
            }
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.ic_symbol_delete),
                    contentDescription = stringResource(R.string.library_remove_download),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Mini player bar shown above the floating navigation bar while something is loaded. */
@Composable
fun MiniPlayerBar(
    state: PlaybackState,
    player: PlayerEngine,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = state.current ?: return
    val playerContext = LocalContext.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        Column {
            if (state.durationMs > 0L) {
                LinearProgressIndicator(
                    progress = { (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                )
            } else {
                Spacer(Modifier.height(2.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CoverArt(model = item.artworkModel, size = 42.dp, corner = 10.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (state.isLoading) stringResource(R.string.player_loading) else item.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { player.toggle() }) {
                    Icon(
                        painter = painterResource(
                            if (state.isPlaying) R.drawable.ic_symbol_pause else R.drawable.ic_symbol_play_arrow,
                        ),
                        contentDescription = stringResource(
                            if (state.isPlaying) R.string.player_pause else R.string.player_play,
                        ),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = {
                        player.next()
                        Toast.makeText(playerContext, item.title, Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_symbol_skip_next),
                        contentDescription = stringResource(R.string.player_next),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** One row of the download queue with live progress and retry/cancel action. */
@Composable
fun DownloadTaskRow(
    task: DownloadTask,
    downloads: DownloadManager,
    modifier: Modifier = Modifier,
) {
    val req = task.request
    val stateLabel = when (task.state) {
        DownloadState.QUEUED -> if (task.error == "wifi_only") stringResource(R.string.library_wifi_waiting) else stringResource(R.string.download_state_queued)
        DownloadState.RUNNING -> stringResource(R.string.download_state_running)
        DownloadState.DONE -> stringResource(R.string.download_state_done)
        DownloadState.FAILED -> stringResource(R.string.download_state_failed) + (task.error?.takeIf { it != "wifi_only" }?.let { ": $it" } ?: "")
        DownloadState.CANCELED -> stringResource(R.string.download_state_canceled)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CoverArt(model = req.artworkUrl, size = 42.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = req.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(req.artist.takeIf { it.isNotBlank() }, stateLabel).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (task.state == DownloadState.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when (task.state) {
                DownloadState.QUEUED, DownloadState.RUNNING -> {
                    IconButton(onClick = { downloads.cancel(task.id) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_symbol_close),
                            contentDescription = stringResource(R.string.download_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                DownloadState.FAILED, DownloadState.CANCELED -> {
                    IconButton(onClick = { downloads.retry(task.id) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_symbol_refresh),
                            contentDescription = stringResource(R.string.download_retry),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                DownloadState.DONE -> {
                    Icon(
                        painter = painterResource(R.drawable.ic_symbol_check_circle),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
        if (task.state == DownloadState.RUNNING && task.total > 0L) {
            LinearProgressIndicator(
                progress = { (task.bytes.toFloat() / task.total.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Builds a queue of play items for [offers], preferring downloaded local files. */
fun queueFor(offers: List<ServiceTrack>, library: LibraryStore): List<PlayItem> =
    offers.map { library.playItemFor(it) }
