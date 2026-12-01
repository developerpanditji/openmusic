package com.openbeat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openbeat.app.R
import com.openbeat.app.data.Song
import com.openbeat.app.ui.theme.LocalPalette
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** The panel at the bottom of the player showing what comes next. Tap or swipe up on it. */
@Composable
fun UpNextPreview(items: List<QueueItem>, rows: Int, onOpen: () -> Unit) {
    val palette = LocalPalette.current
    val open by rememberUpdatedState(onOpen)
    Surface(
        onClick = onOpen,
        modifier = Modifier.pointerInput(Unit) {
            var dragged = 0f
            detectVerticalDragGestures(
                onDragStart = { dragged = 0f },
                onDragEnd = { if (dragged < -40.dp.toPx()) open() },
            ) { _, amount -> dragged += amount }
        },
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = palette.sheet,
        contentColor = palette.text,
        shadowElevation = 8.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(palette.handle),
            )
            Spacer(Modifier.height(8.dp))
            Text("Up next", style = MaterialTheme.typography.titleSmall)
            if (items.isEmpty()) {
                Text(
                    "Nothing else in the queue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            items.take(rows).forEach { item ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(item.song.thumbnailUrl, Modifier.size(48.dp))
                    Spacer(Modifier.width(12.dp))
                    SongText(item.song, palette.text, palette.muted)
                }
            }
        }
    }
}

/** The whole queue: tap to jump, drag the handle to reorder, or remove songs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<QueueItem>,
    currentIndex: Int,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    // A copy we can reorder at once while dragging; the player's version follows.
    var items by remember(queue) { mutableStateOf(queue) }
    val currentKey = queue.getOrNull(currentIndex)?.key
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentIndex)
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        items = items.toMutableList().apply { add(to.index, removeAt(from.index)) }
        onMove(from.index, to.index)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = palette.sheet,
        contentColor = palette.text,
    ) {
        Column(Modifier.fillMaxHeight(0.85f)) {
            Text(
                "Queue",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            LazyColumn(state = listState) {
                items(items, key = { it.key }) { item ->
                    ReorderableItem(reorder, key = item.key) { dragging ->
                        val current = item.key == currentKey
                        val highlight = current || dragging
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (highlight) palette.bar else Color.Transparent)
                                // The position in what is on screen, which a drag may have changed.
                                .clickable { onJump(items.indexOf(item)) }
                                .heightIn(min = 64.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.draggableHandle().size(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_drag),
                                    contentDescription = "Move ${item.song.title}",
                                )
                            }
                            Artwork(item.song.thumbnailUrl, Modifier.size(48.dp))
                            Spacer(Modifier.width(12.dp))
                            SongText(
                                item.song,
                                title = if (current) palette.accent else palette.text,
                                subtitle = if (highlight) palette.barMuted else palette.muted,
                            )
                            IconAction(
                                R.drawable.ic_close,
                                "Remove ${item.song.title} from queue",
                                onClick = { onRemove(items.indexOf(item)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.SongText(
    song: Song,
    title: Color,
    subtitle: Color,
) {
    Column(Modifier.weight(1f)) {
        Text(
            song.title,
            style = MaterialTheme.typography.bodyLarge,
            color = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            songSubtitle(song),
            style = MaterialTheme.typography.bodyMedium,
            color = subtitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
