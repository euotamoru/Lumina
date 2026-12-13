package com.tmplayer.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.tmplayer.R
import com.tmplayer.data.HomeRow
import com.tmplayer.data.MediaItem
import com.tmplayer.online.MetaQuery
import com.tmplayer.online.MetaResult
import com.tmplayer.online.OnlineMetadata
import com.tmplayer.ui.online.MetaPicture
import com.tmplayer.ui.theme.Tone
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

/** What TMDB answered for a highlight: the title as it is written here, its poster and its logo. */
private class Look(
    val title: String,
    val year: String,
    val posterUrl: String?,
    /** The title's own art, the way the poster writes the name. Null for a title without one. */
    val logoUrl: String?,
)

/** What TMDB answered for a row card: its pictures, the wide one first. */
private class RowLook(val posterUrl: String?, val backdropUrl: String?)

/** How long a page rests in the middle before the next one comes to take its place. */
private const val CAROUSEL_REST_MS = 4_500L

/** How long the page takes to slide over: long enough to read as a movement, not as a jump. */
private const val CAROUSEL_SLIDE_MS = 900

/** The room the row keeps at either edge, and between two cards: what a neighbour shows in. */
private val SIDE_ROOM = 40.dp
private val PAGE_GAP = 10.dp

/** The room the head needs, the air under it, and the ground it fades out over. */
private val HEAD_CLEAR = 74.dp
private val HEAD_AIR = 44.dp
private val HEAD_FADE = 96.dp

/** How far the colour of the page carries below the row before it is plain black. */
private val AMBIENT_TAIL = 30.dp

/** How small a card is drawn at the far side of the row, and how far its light falls. */
private const val SIDE_SCALE = 0.90f
private const val SIDE_ALPHA = 0.45f

/** The card's corner, and how much larger than its card a poster is drawn. */
private val CARD_SHAPE = RoundedCornerShape(24.dp)
private val ROW_SHAPE = RoundedCornerShape(14.dp)

/**
 * How much larger than its card a poster is drawn.
 *
 * The card is cut to a rounded shape, and the cut lands between pixels: without this the card's
 * own colour shows along the curve as a hairline. Drawn a little over, the poster's edge falls
 * outside the cut and the seam with it.
 */
private const val POSTER_OVERSCAN = 1.06f

/** The size segment of a TMDB image address, whatever size the API asked for. */
private val TmdbSize = Regex("/t/p/[^/]+/")

private fun fullSize(url: String): String = url.replace(TmdbSize, "/t/p/original/")

/**
 * Lumina's Home, and the three pages beside it.
 *
 * The head is fixed and holds the wordmark alone; the way around is the bar at the foot, which
 * floats over every page. The Home draws its highlights and rows under that head, and a card
 * opens the title's own page over everything.
 */
@Composable
fun LuminaHome(
    rows: List<HomeRow>,
    onOpenSearch: () -> Unit,
    onPlay: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { LuminaProfiles.load(context) }
    val profiles by LuminaProfiles.list.collectAsState()
    val activeId by LuminaProfiles.active.collectAsState()
    val open = profiles.firstOrNull { it.id == activeId }

    var tab by remember { mutableStateOf(LuminaTab.Home) }
    var editing by remember { mutableStateOf<LuminaProfile?>(null) }
    var creating by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Spec?>(null) }

    val editTarget = if (creating) null else editing
    if (creating || editing != null) {
        ProfileEditScreen(
            existing = editTarget,
            canDelete = profiles.size > 1,
            onSave = { name, color ->
                val target = editTarget
                if (target == null) {
                    val id = LuminaProfiles.add(context, name, color)
                    if (id != null) LuminaProfiles.setActive(context, id)
                } else {
                    LuminaProfiles.update(context, target.id, name, color)
                }
                creating = false
                editing = null
            },
            onDelete = {
                editTarget?.let { LuminaProfiles.remove(context, it.id) }
                creating = false
                editing = null
            },
            onBack = {
                creating = false
                editing = null
            },
        )
        return
    }

    if (open == null) {
        ProfilesScreen(
            profiles = profiles,
            onPick = { LuminaProfiles.setActive(context, it.id) },
            onCreate = { creating = true },
            onEdit = { editing = it },
        )
        return
    }

    Box(Modifier.fillMaxSize()) {
        when (tab) {
            LuminaTab.Home -> Home(
                onOpenTitle = { detail = it },
                modifier = modifier,
            )
            LuminaTab.Search -> LuminaSearch(onOpen = { detail = it })
            LuminaTab.List -> LuminaList(onOpen = { detail = it })
            LuminaTab.Profile -> LuminaProfileTab(
                profile = open,
                profileCount = profiles.size,
                onEdit = { editing = open },
                onSwitch = { LuminaProfiles.setActive(context, null) },
            )
        }

        LuminaBar(
            current = tab,
            profile = open,
            onPick = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        detail?.let { shown ->
            LuminaDetail(
                spec = shown,
                related = LuminaAll.filter { it.title != shown.title }.take(6),
                onBack = { detail = null },
                onOpenRelated = { detail = it },
            )
        }
    }
}

/** The Home itself. */
@Composable
private fun Home(
    onOpenTitle: (Spec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val looks = rememberLooks()
    val count = LuminaFeatured.size
    val pager = rememberPagerState(
        initialPage = endlessStart(count),
        pageCount = { Int.MAX_VALUE },
    )
    val at = pager.currentPage % count
    val current = LuminaFeatured.getOrNull(at)
    val currentLook = looks.getOrNull(at)
    val ambient = currentLook?.posterUrl

    val watchingLooks = rememberRowLooks(LuminaWatching)
    val filmLooks = rememberRowLooks(LuminaFilms)
    val seriesLooks = rememberRowLooks(LuminaSeries)

    val scroll = rememberScrollState()
    val scrolled by remember { derivedStateOf { scroll.value > 0 } }
    val headScrim by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(260),
        label = "headScrim",
    )

    LaunchedEffect(pager.settledPage) {
        delay(CAROUSEL_REST_MS)
        pager.animateScrollToPage(
            pager.currentPage + 1,
            animationSpec = tween(CAROUSEL_SLIDE_MS, easing = FastOutSlowInEasing),
        )
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth()) {
                if (current != null) {
                    Box(Modifier.matchParentSize().background(current.tint)) {
                        if (ambient != null) {
                            MetaPicture(
                                ambient,
                                Modifier.fillMaxSize().blur(72.dp),
                                maxWidth = 420,
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.55f),
                                        0.35f to Color.Black.copy(alpha = 0.72f),
                                        0.72f to Color.Black.copy(alpha = 0.94f),
                                        1f to Color.Black,
                                    ),
                                ),
                        )
                    }
                }

                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(HEAD_CLEAR).windowInsetsPadding(WindowInsets.statusBars))
                    Spacer(Modifier.height(HEAD_AIR))

                    HorizontalPager(
                        state = pager,
                        contentPadding = PaddingValues(horizontal = SIDE_ROOM),
                        pageSpacing = PAGE_GAP,
                    ) { page ->
                        val seed = LuminaFeatured.getOrNull(page % count)
                        if (seed != null) {
                            val away = ((pager.currentPage - page) + pager.currentPageOffsetFraction)
                                .absoluteValue
                                .coerceIn(0f, 1f)
                            Box(
                                Modifier.graphicsLayer {
                                    val scale = lerp(1f, SIDE_SCALE, away)
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = lerp(1f, SIDE_ALPHA, away)
                                },
                            ) {
                                HighlightCard(seed, looks.getOrNull(page % count), onClick = { onOpenTitle(seed) })
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Dots(at, count)
                    Spacer(Modifier.height(AMBIENT_TAIL))
                }
            }

            SectionHeader("Continuar assistindo")
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(LuminaWatching.size) { index ->
                    WatchingRowCard(LuminaWatching[index], watchingLooks.getOrNull(index), onClick = { onOpenTitle(LuminaWatching[index]) })
                }
            }
            Spacer(Modifier.height(34.dp))

            SectionHeader("Filmes")
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(LuminaFilms.size) { index ->
                    PosterRowCard(LuminaFilms[index], filmLooks.getOrNull(index), onClick = { onOpenTitle(LuminaFilms[index]) })
                }
            }
            Spacer(Modifier.height(34.dp))

            SectionHeader("Séries")
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(LuminaSeries.size) { index ->
                    PosterRowCard(LuminaSeries[index], seriesLooks.getOrNull(index), onClick = { onOpenTitle(LuminaSeries[index]) })
                }
            }

            Spacer(Modifier.height(BAR_ROOM))
            Spacer(Modifier.height(20.dp).windowInsetsPadding(WindowInsets.navigationBars))
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(HEAD_FADE)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.95f * headScrim),
                        0.6f to Color.Black.copy(alpha = 0.8f * headScrim),
                        1f to Color.Transparent,
                    ),
                )
                .windowInsetsPadding(WindowInsets.statusBars),
        )
        // The head: the wordmark alone. The way around is the bar.
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painterResource(R.drawable.lumina_wordmark),
                contentDescription = "Lumina",
                modifier = Modifier.height(24.dp).width(96.dp),
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
            )
        }
    }
}

private fun endlessStart(count: Int): Int {
    val middle = Int.MAX_VALUE / 2
    return middle - (middle % count) + count / 2
}

@Composable
private fun rememberLooks(): List<Look?> {
    val online = OnlineMetadata.current
    val looks = remember { mutableStateListOf<Look?>().apply { repeat(LuminaFeatured.size) { add(null) } } }
    LaunchedEffect(online) {
        if (online == null) return@LaunchedEffect
        runCatching { online.setEnabled(true) }
        LuminaFeatured.forEachIndexed { index, seed ->
            val found = runCatching { online.lookup(MetaQuery(seed.title, seed.year.toIntOrNull())) }
                .getOrNull() as? MetaResult.Found ?: return@forEachIndexed
            val info = found.info
            val logo = runCatching { online.logo(info) }.getOrNull()
            looks[index] = Look(
                title = info.title.ifBlank { seed.title },
                year = info.year?.toString() ?: seed.year,
                posterUrl = info.posterUrl?.let(::fullSize),
                logoUrl = logo?.let(::fullSize),
            )
        }
    }
    return looks
}

@Composable
private fun rememberRowLooks(items: List<Spec>): List<RowLook?> {
    val online = OnlineMetadata.current
    val looks = remember { mutableStateListOf<RowLook?>().apply { repeat(items.size) { add(null) } } }
    LaunchedEffect(online, items) {
        if (online == null) return@LaunchedEffect
        runCatching { online.setEnabled(true) }
        items.forEachIndexed { index, item ->
            val found = runCatching { online.lookup(MetaQuery(item.title, item.year.toIntOrNull())) }
                .getOrNull() as? MetaResult.Found ?: return@forEachIndexed
            val info = found.info
            looks[index] = RowLook(
                posterUrl = info.posterUrl?.let(::fullSize),
                backdropUrl = info.backdropUrl?.let(::fullSize),
            )
        }
    }
    return looks
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        )
        Spacer(Modifier.weight(1f))
        Text(
            "Ver todos",
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            modifier = Modifier.clickable { },
        )
    }
}

@Composable
private fun WatchingRowCard(seed: Spec, look: RowLook?, onClick: () -> Unit) {
    Column(Modifier.width(230.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .graphicsLayer {
                    shape = ROW_SHAPE
                    clip = true
                }
                .background(seed.tint)
                .clickable(onClick = onClick),
        ) {
            val picture = look?.backdropUrl ?: look?.posterUrl
            if (picture != null) {
                MetaPicture(
                    picture,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = POSTER_OVERSCAN
                            scaleY = POSTER_OVERSCAN
                        },
                    maxWidth = 780,
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            seed.title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            seed.line,
            color = Color.White.copy(alpha = 0.5f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PosterRowCard(seed: Spec, look: RowLook?, onClick: () -> Unit) {
    Column(Modifier.width(126.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .graphicsLayer {
                    shape = ROW_SHAPE
                    clip = true
                }
                .background(seed.tint)
                .clickable(onClick = onClick),
        ) {
            if (look?.posterUrl != null) {
                MetaPicture(
                    look.posterUrl,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = POSTER_OVERSCAN
                            scaleY = POSTER_OVERSCAN
                        },
                    maxWidth = 500,
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            seed.title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            seed.line,
            color = Color.White.copy(alpha = 0.45f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HighlightCard(seed: Spec, look: Look?, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.68f)
            .graphicsLayer {
                shape = CARD_SHAPE
                clip = true
            }
            .background(seed.tint)
            .clickable(onClick = onClick),
    ) {
        if (look?.posterUrl != null) {
            MetaPicture(
                look.posterUrl,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = POSTER_OVERSCAN
                        scaleY = POSTER_OVERSCAN
                    },
                maxWidth = 1080,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(230.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.42f to Color.Black.copy(alpha = 0.45f),
                        0.78f to Color.Black.copy(alpha = 0.85f),
                        1f to Color.Black,
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (look?.logoUrl != null) {
                MetaPicture(
                    look.logoUrl,
                    Modifier.fillMaxWidth(0.72f).aspectRatio(3.4f),
                    maxWidth = 900,
                    contentScale = ContentScale.Fit,
                )
            } else {
                Text(
                    look?.title ?: seed.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "${seed.genres.split(" • ").firstOrNull().orEmpty()} · ${look?.year ?: seed.year}",
                color = Color.White.copy(alpha = 0.66f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Dots(current: Int, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { page ->
            val on = page == current
            val width by animateDpAsState(
                targetValue = if (on) 22.dp else 8.dp,
                animationSpec = tween(340, easing = FastOutSlowInEasing),
                label = "dotWidth",
            )
            val color by animateColorAsState(
                targetValue = if (on) Color.White else Color.White.copy(alpha = 0.28f),
                animationSpec = tween(340, easing = FastOutSlowInEasing),
                label = "dotColor",
            )
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
