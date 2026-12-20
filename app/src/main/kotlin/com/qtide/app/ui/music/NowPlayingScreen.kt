package com.qtide.app.ui.music

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.music.PlayItem
import com.qtide.app.music.PlaybackState
import com.qtide.app.music.PlayerEngine
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.EmptyState
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QualityTags
import com.qtide.app.ui.components.SectionHeader
import com.qtide.core.model.Service

/** Full-screen Now Playing page: big cover, transport controls, seek bar and the play queue. */
@Composable
fun NowPlayingScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val player = container.player
    val state by player.state.collectAsStateWithLifecycle()

    QtideScaffold(
        topBar = { ExpressiveTopBar(title = stringResource(R.string.player_now_playing), onBack = onBack) },
    ) { padding ->
        if (state.current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    iconRes = R.drawable.ic_symbol_queue_music,
                    title = stringResource(R.string.player_empty),
                    text = stringResource(R.string.player_empty_text),
                )
            }
            return@QtideScaffold
        }
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = rememberScrollState(),
        ) {
            Spacer(Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CoverArt(model = state.current?.artworkModel, size = 280.dp, corner = 24.dp)
            }
            Spacer(Modifier.height(20.dp))
            NowPlayingText(state = state)
            Spacer(Modifier.height(4.dp))
            NowPlayingControls(state = state, player = player)
            Spacer(Modifier.height(12.dp))
            QueueList(state = state, player = player)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun NowPlayingText(state: PlaybackState) {
    val current = state.current ?: return
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = current.title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val subtitle = listOfNotNull(
            current.artist.takeIf { it.isNotBlank() },
            current.album.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val service = current.serviceSlug?.let { Service.fromSlug(it) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val quality = state.qualityLabel ?: current.qualityLabel
            if (!quality.isNullOrBlank()) {
                QualityTags(
                    summary = quality,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                )
            }
            if (service != null && !state.isLoading) {
                Text(
                    text = service.brandName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NowPlayingControls(state: PlaybackState, player: PlayerEngine) {
    val durationMs = state.durationMs.coerceAtLeast(0L)
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    if (state.isLoading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
    }
    state.error?.let { error ->
        Text(
            text = stringResource(R.string.player_error, error),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
    val maxSec = (durationMs / 1000f).coerceAtLeast(1f)
    val positionSec = if (dragging) dragValue else (state.positionMs / 1000f).coerceIn(0f, maxSec)
    Slider(
        value = positionSec.coerceIn(0f, maxSec),
        onValueChange = {
            dragging = true
            dragValue = it
        },
        onValueChangeFinished = {
            player.seekTo((dragValue * 1000f).toLong())
            dragging = false
        },
        valueRange = 0f..maxSec,
        enabled = durationMs > 0L,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = formatDuration(if (dragging) (dragValue * 1000f).toLong() else state.positionMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { player.toggleShuffle() }) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_shuffle),
                contentDescription = stringResource(R.string.player_shuffle),
                tint = if (state.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { player.previous() }) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_skip_previous),
                contentDescription = stringResource(R.string.player_previous),
                modifier = Modifier.size(32.dp),
            )
        }
        FilledIconButton(
            onClick = { player.toggle() },
            modifier = Modifier.size(64.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                painter = painterResource(
                    if (state.isPlaying) R.drawable.ic_symbol_pause else R.drawable.ic_symbol_play_arrow,
                ),
                contentDescription = stringResource(
                    if (state.isPlaying) R.string.player_pause else R.string.player_play,
                ),
                modifier = Modifier.size(32.dp),
            )
        }
        IconButton(onClick = { player.next() }) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_skip_next),
                contentDescription = stringResource(R.string.player_next),
                modifier = Modifier.size(32.dp),
            )
        }
        IconButton(onClick = { player.toggleRepeat() }) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_repeat),
                contentDescription = stringResource(R.string.player_repeat),
                tint = if (state.repeat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QueueList(state: PlaybackState, player: PlayerEngine) {
    if (state.queue.isEmpty()) return
    SectionHeader(title = stringResource(R.string.player_queue))
    state.queue.forEachIndexed { index, item ->
        QueueRow(
            index = index,
            item = item,
            current = index == state.index,
            onClick = {
                if (index != state.index) player.playQueue(state.queue, index)
            },
            onRemove = { player.removeFromQueue(index) },
        )
        if (index < state.queue.lastIndex) QtideDivider()
    }
}

@Composable
private fun QueueRow(
    index: Int,
    item: PlayItem,
    current: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CoverArt(model = item.artworkModel, size = 40.dp, corner = 8.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal),
                color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.artist.isNotBlank()) {
                Text(
                    text = item.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                painter = painterResource(R.drawable.ic_symbol_close),
                contentDescription = stringResource(R.string.player_remove_queue),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
