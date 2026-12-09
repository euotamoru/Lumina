package com.tmplayer.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tmplayer.R
import com.tmplayer.data.HomeRow
import com.tmplayer.data.MediaItem
import com.tmplayer.data.ShelfEntry
import com.tmplayer.ui.components.PosterArt
import com.tmplayer.ui.components.rememberCover
import com.tmplayer.ui.icons.TmIcons
import com.tmplayer.ui.online.MetaPicture
import com.tmplayer.ui.theme.Tone

/** What the lookup knows about a highlight: its poster, its year and its genres. */
private class Look(val posterUrl: String?, val year: String?, val genres: List<String>) {
    /** "Drama · 2024", or just the year, or nothing at all. */
    val line: String
        get() = (genres.take(2) + listOfNotNull(year)).joinToString(" · ")
}

/**
 * Lumina's Home: the wordmark and a search, then the highlights.
 *
 * A highlight is a poster shaped card: the artwork sits low and centred in it, over a foot that
 * darkens so the line under the artwork reads, and the line is the work's genres and year. Behind
 * the cards is the current one's own poster, far faded and out of focus, so the page takes the
 * work's colour and changes with it as the pages turn. Nothing else is on this screen yet: the
 * rows below and the bar are the next step.
 */
@Composable
fun LuminaHome(
    rows: List<HomeRow>,
    onOpenSearch: () -> Unit,
    onPlay: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The highlights are Recently added, the row the carousel is drawn from. A show is drawn as
    // its cover, so a folded series still takes one card.
    val featured = remember(rows) {
        rows.filterIsInstance<HomeRow.Recent>().firstOrNull()?.entries
            .orEmpty()
            .mapNotNull { entry ->
                when (entry) {
                    is ShelfEntry.File -> entry.item
                    is ShelfEntry.Show -> entry.series.cover
                }
            }
    }
    val pager = rememberPagerState(pageCount = { featured.size })
    val current = featured.getOrNull(pager.currentPage)

    Box(modifier.fillMaxSize().background(Color.Black)) {
        // The page's own colour: the current poster, huge, faded and out of focus, under a black
        // wash so the cards and the words keep their contrast.
        if (current != null) {
            val ambient = rememberLook(current)
            Box(Modifier.fillMaxSize()) {
                MetaPicture(
                    ambient.posterUrl,
                    Modifier.fillMaxSize().blur(72.dp),
                    maxWidth = 420,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.55f),
                                0.45f to Color.Black.copy(alpha = 0.82f),
                                1f to Color.Black,
                            ),
                        ),
                )
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState()),
        ) {
            Head(onOpenSearch)
            Spacer(Modifier.height(28.dp))

            if (featured.isEmpty()) {
                Box(
                    Modifier.fillMaxWidth().height(360.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Nada por aqui ainda",
                        color = Tone.muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                HorizontalPager(
                    state = pager,
                    contentPadding = PaddingValues(horizontal = 26.dp),
                    pageSpacing = 12.dp,
                ) { page ->
                    featured.getOrNull(page)?.let { item ->
                        HighlightCard(item, onClick = { onPlay(item) })
                    }
                }
                Spacer(Modifier.height(16.dp))
                Dots(pager.currentPage, featured.size)
            }

            Spacer(Modifier.height(40.dp))
            Spacer(Modifier.height(96.dp).windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

/** The wordmark at the start, the search at the end, and the gap between them and the cards. */
@Composable
private fun Head(onOpenSearch: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(R.drawable.lumina_wordmark),
            contentDescription = "Lumina",
            modifier = Modifier.height(24.dp).width(96.dp),
            contentScale = ContentScale.Fit,
            alignment = Alignment.CenterStart,
        )
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .clickable(onClick = onOpenSearch),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                TmIcons.Search,
                contentDescription = "Buscar",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * One highlight: a poster shaped card whose artwork sits low and centred, over a foot that
 * darkens towards the bottom so the line under the artwork reads. Without a poster the artwork
 * is the video's own thumbnail, and without either the card keeps its shape and the line alone.
 */
@Composable
private fun HighlightCard(item: MediaItem, onClick: () -> Unit) {
    val look = rememberLook(item)
    val cover = rememberCover(item)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.70f)
            .clip(RoundedCornerShape(18.dp))
            .background(Tone.surface)
            .clickable(onClick = onClick),
    ) {
        // The artwork: low in the card, centred, three quarters of its width.
        PosterArt(
            miniThumbnail = item.miniThumbnail,
            thumbnailFileId = item.fileId,
            cover = cover,
            posterUrl = look.posterUrl,
            showCoverTitle = false,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.74f)
                .padding(bottom = 58.dp),
        )
        // The foot's shade, so the line below the artwork holds on any picture.
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Black.copy(alpha = 0.72f),
                        1f to Color.Black.copy(alpha = 0.94f),
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                item.title,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (look.line.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    look.line,
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The page indicator: the current page a wide white bar, the rest small dots. */
@Composable
private fun Dots(current: Int, count: Int) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count.coerceAtMost(12)) { page ->
            val on = page == current
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .height(4.dp)
                    .width(if (on) 22.dp else 4.dp)
                    .clip(CircleShape)
                    .background(if (on) Color.White else Color.White.copy(alpha = 0.32f)),
            )
        }
    }
}

/**
 * The lookup for [item]: its poster, its year and its genres, once. Nothing when posters and
 * overviews are off, or when the providers do not know the title — the card then keeps the
 * video's own thumbnail and the line goes, without leaving a hole.
 */
@Composable
private fun rememberLook(item: MediaItem): Look {
    val online = com.tmplayer.online.OnlineMetadata.current
    var look by remember(item.id) { mutableStateOf(Look(null, null, emptyList())) }
    if (online == null) return look
    val settings by online.settings.collectAsState()
    if (!settings.enabled) return look
    LaunchedEffect(item.id, settings.enabled) {
        val query = com.tmplayer.data.VideoCorrections.queryOf(item) ?: return@LaunchedEffect
        val found = runCatching { online.lookup(query) }.getOrNull() as? com.tmplayer.online.MetaResult.Found ?: return@LaunchedEffect
        look = Look(found.info.posterUrl, found.info.year?.toString(), found.info.genres)
    }
    return look
}
