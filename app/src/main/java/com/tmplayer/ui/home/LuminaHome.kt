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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import com.tmplayer.ui.icons.TmIcons
import com.tmplayer.ui.online.MetaPicture
import com.tmplayer.ui.theme.Tone
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

/**
 * One title the Home is dressed with, before TMDB has answered for it.
 *
 * [title] and [year] are what is drawn until the lookup comes back; [genre] is the line's other
 * half, written here because a genre is not worth a second call for a screen that is only being
 * looked at. [tint] is the card's own colour under the artwork, so the card holds its shape and
 * its shade while the poster is on its way, and keeps it if TMDB has none.
 */
private class Seed(
    val title: String,
    val year: String,
    val genre: String,
    val tint: Color,
)

/** What TMDB answered for a seed: the title as it is written here, its poster and its logo. */
private class Look(
    val title: String,
    val year: String,
    val posterUrl: String?,
    /** The title's own art, the way the poster writes the name. Null for a title without one. */
    val logoUrl: String?,
)

/**
 * One card of a row below the highlights: a title, the line under it and, for a show already
 * being watched, the episode. Nothing of Telegram yet, as with the highlights.
 */
private class RowSeed(
    val title: String,
    val year: String,
    /** What the card says under it: an episode for the row being watched, the year for a poster. */
    val line: String,
    val tint: Color,
)

/** What TMDB answered for a row card: its pictures, the wide one first. */
private class RowLook(val posterUrl: String?, val backdropUrl: String?)

/**
 * The titles the Home is dressed with.
 *
 * Real ones, asked of TMDB by their original names so the match is the title itself and not
 * something near it, then drawn with the names TMDB gives back in the app's language. Nothing of
 * Telegram is involved: this is the design, on its own, before any chat is read.
 */
private val Seeds = listOf(
    Seed("Dune: Part Two", "2024", "Ficção científica", Color(0xFF3A2A1C)),
    Seed("Oppenheimer", "2023", "Drama", Color(0xFF241F1B)),
    Seed("Interstellar", "2014", "Aventura", Color(0xFF1B2430)),
    Seed("The Batman", "2022", "Ação", Color(0xFF301A1A)),
    Seed("Blade Runner 2049", "2017", "Ficção científica", Color(0xFF2A2113)),
)

/** Half-watched shows, for the row under the highlights. */
private val Watching = listOf(
    RowSeed("Severance", "2022", "T1 E7 • Episódio 7", Color(0xFF1B2430)),
    RowSeed("Dark", "2017", "T2 E3 • Episódio 3", Color(0xFF241F1B)),
    RowSeed("The Bear", "2022", "T2 E4 • Episódio 4", Color(0xFF3A2213)),
    RowSeed("Andor", "2022", "T1 E5 • Episódio 5", Color(0xFF2A2113)),
)

/** The Films row. */
private val Films = listOf(
    RowSeed("The Nice Guys", "2016", "2016", Color(0xFF301A1A)),
    RowSeed("Sicario", "2015", "2015", Color(0xFF241C22)),
    RowSeed("Prisoners", "2013", "2013", Color(0xFF1F2A2C)),
    RowSeed("Nightcrawler", "2014", "2014", Color(0xFF2A2113)),
    RowSeed("Gone Girl", "2014", "2014", Color(0xFF3A2A1C)),
)

/** The Séries row. */
private val Series = listOf(
    RowSeed("Chernobyl", "2019", "2019", Color(0xFF241F1B)),
    RowSeed("Severance", "2022", "2022", Color(0xFF1B2430)),
    RowSeed("Dark", "2017", "2017", Color(0xFF301A1A)),
    RowSeed("The Bear", "2022", "2022", Color(0xFF3A2213)),
    RowSeed("Andor", "2022", "2022", Color(0xFF1F2A2C)),
)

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
private val AMBIENT_TAIL = 110.dp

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

/**
 * The same address at the largest size TMDB holds.
 *
 * The API hands out posters and logos at a thumbnail's width, which a phone screen then stretches
 * and softens. The address names its own size, so it is the address that is changed, not the
 * picture: the same art, at the resolution it was uploaded in.
 */
private fun fullSize(url: String): String = url.replace(TmdbSize, "/t/p/original/")

/**
 * Lumina's Home: the wordmark and a search, then the highlights, then the rows.
 *
 * A highlight is a poster shaped card: the artwork is the card, bleeding to every edge, under a
 * foot that darkens towards the bottom so the words hold. The words are the title's own art and,
 * beneath it, its genre and year; a title without art falls back to its name. Behind the cards is
 * the current one's own poster, far faded and out of focus, so the page takes the work's colour and
 * changes with it as the pages turn.
 *
 * That colour belongs to the row alone: it fills the top of the page and runs out to black below
 * the dots, and everything under it is black ground.
 *
 * The head is fixed: it sits over the page on its own ground, which fades to nothing a little below
 * it, so the rows pass under it while the wordmark and the search stay put. Its ground only comes
 * on once the page has been scrolled away from the top, so the opening is the picture alone. At its
 * end is the open profile's avatar, and under it the way to change that profile or to leave it.
 *
 * The row is a stair: the card in the middle is drawn whole, and the ones to either side are
 * smaller and dimmer the further they stand from it, so the middle is what the eye lands on. It
 * opens on its middle title and the pages are counted without end, so the card to either side
 * always comes to the middle and the last one hands over to the first. It moves on by itself after
 * [CAROUSEL_REST_MS], and a hand on it starts that wait again.
 *
 * [rows] and [onPlay] are kept for the wiring that comes after the design; the screen itself draws
 * its own titles, looked up on TMDB, and a card is not pressable yet.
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

    // The profile page being changed: null is nothing open, and a profile without an id is a new
    // one. Held here so the picker, the page and the Home are one screen's states.
    var editing by remember { mutableStateOf<LuminaProfile?>(null) }
    var creating by remember { mutableStateOf(false) }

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

    Home(
        profile = open,
        onEditProfile = { editing = open },
        onLeave = { LuminaProfiles.setActive(context, null) },
        onOpenSearch = onOpenSearch,
        modifier = modifier,
    )
}

/** The Home itself, for the profile that is open. */
@Composable
private fun Home(
    profile: LuminaProfile,
    onEditProfile: () -> Unit,
    onLeave: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val looks = rememberLooks()
    val count = Seeds.size
    // A page count without end, opened in the middle so there is a card on either side from the
    // first frame and the row never runs out at its ends.
    val pager = rememberPagerState(
        initialPage = endlessStart(count),
        pageCount = { Int.MAX_VALUE },
    )
    val at = pager.currentPage % count
    val current = Seeds.getOrNull(at)
    val currentLook = looks.getOrNull(at)
    // The page's own picture: the poster once there is one, and never a hole before it.
    val ambient = currentLook?.posterUrl

    val watchingLooks = rememberRowLooks(Watching)
    val filmLooks = rememberRowLooks(Films)
    val seriesLooks = rememberRowLooks(Series)

    val scroll = rememberScrollState()
    // The head's ground comes on with the first pixel of scrolling and goes at the top again, so
    // the opening frame is the picture and nothing else.
    val scrolled by remember { derivedStateOf { scroll.value > 0 } }
    val headScrim by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(260),
        label = "headScrim",
    )

    // The page moving on by itself, once it has rested. Keyed on where it settled, so a hand on
    // the row pushes the wait back rather than being overrun by it.
    LaunchedEffect(pager.settledPage) {
        delay(CAROUSEL_REST_MS)
        pager.animateScrollToPage(
            pager.currentPage + 1,
            animationSpec = tween(CAROUSEL_SLIDE_MS, easing = FastOutSlowInEasing),
        )
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            // The head and the row, on the work's own colour. Everything below this block is
            // plain black: the colour is the row's, and it ends with the row.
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
                        // Dark at the top for the head, and to black at the foot of the block.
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
                    // The room the fixed head takes, and the air under it.
                    Spacer(Modifier.height(HEAD_CLEAR).windowInsetsPadding(WindowInsets.statusBars))
                    Spacer(Modifier.height(HEAD_AIR))

                    HorizontalPager(
                        state = pager,
                        contentPadding = PaddingValues(horizontal = SIDE_ROOM),
                        pageSpacing = PAGE_GAP,
                    ) { page ->
                        val seed = Seeds.getOrNull(page % count)
                        if (seed != null) {
                            // How far this card stands from the middle, following the finger: 0
                            // in the centre, 1 a whole page away. It is what makes the stair, and
                            // what makes it climb and fall smoothly rather than snap.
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
                                HighlightCard(seed, looks.getOrNull(page % count))
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Dots(at, count)
                    // The colour running out, past the dots.
                    Spacer(Modifier.height(AMBIENT_TAIL))
                }
            }

            // Watching: wide cards, the episode under each.
            SectionHeader("Continuar assistindo")
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(Watching.size) { index ->
                    WatchingRowCard(Watching[index], watchingLooks.getOrNull(index))
                }
            }
            Spacer(Modifier.height(34.dp))

            // Films: posters, the name and the year under each.
            SectionHeader("Filmes")
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(Films.size) { index ->
                    PosterRowCard(Films[index], filmLooks.getOrNull(index))
                }
            }
            Spacer(Modifier.height(34.dp))

            // Séries: the same model as Films.
            SectionHeader("Séries")
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(Series.size) { index ->
                    PosterRowCard(Series[index], seriesLooks.getOrNull(index))
                }
            }

            Spacer(Modifier.height(40.dp))
            Spacer(Modifier.height(40.dp).windowInsetsPadding(WindowInsets.navigationBars))
        }

        // The head's ground, over the page, in step with the scroll: nothing at the top, its
        // black once the page has moved, so the rows pass under without running into the wordmark.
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
        Head(profile, onOpenSearch, onEditProfile, onLeave)
    }
}

/**
 * The page the row opens on: the middle of a count without end, brought down to the middle title,
 * so the first card drawn is the one in the centre and there is one to each side.
 */
private fun endlessStart(count: Int): Int {
    val middle = Int.MAX_VALUE / 2
    return middle - (middle % count) + count / 2
}

/**
 * The lookups for the highlights, one seed at a time, in the order they are drawn.
 *
 * Posters and overviews are turned on first: the lookups are refused while that switch is off, and
 * this screen is not the place to ask the viewer to find it. One at a time rather than all at
 * once, so the first card is dressed before the last has been asked for. The title's own art is
 * asked for after the match, since it is the match that names it. Both pictures are taken at full
 * size: a poster drawn a card wide on a phone is a large picture, and the API's thumbnails are not.
 */
@Composable
private fun rememberLooks(): List<Look?> {
    val online = OnlineMetadata.current
    val looks = remember { mutableStateListOf<Look?>().apply { repeat(Seeds.size) { add(null) } } }
    LaunchedEffect(online) {
        if (online == null) return@LaunchedEffect
        runCatching { online.setEnabled(true) }
        Seeds.forEachIndexed { index, seed ->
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

/** The pictures for one row of cards, the same way as the highlights and one at a time. */
@Composable
private fun rememberRowLooks(items: List<RowSeed>): List<RowLook?> {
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

/**
 * The fixed head: the wordmark at the start, the search at the end and the open profile's avatar
 * after it. The avatar holds its own menu: change the profile, or leave it.
 */
@Composable
private fun Head(
    profile: LuminaProfile,
    onOpenSearch: () -> Unit,
    onEditProfile: () -> Unit,
    onLeave: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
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
        Spacer(Modifier.weight(1f))
        HeadButton(onOpenSearch) {
            Icon(TmIcons.Search, contentDescription = "Buscar", tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Box {
            Box(Modifier.clip(CircleShape).clickable { menu = true }) {
                Avatar(profile, 34.dp)
            }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Editar perfil") },
                    onClick = {
                        menu = false
                        onEditProfile()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Sair") },
                    onClick = {
                        menu = false
                        onLeave()
                    },
                )
            }
        }
    }
}

/** One round button of the head. */
@Composable
private fun HeadButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A section's name, and the way to all of it at the end of the line. */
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

/**
 * One card of the watching row: a wide picture, the title under it and the episode beneath that.
 * The picture is the work's backdrop, which is the shape a still is, and its poster when it has
 * no backdrop.
 */
@Composable
private fun WatchingRowCard(seed: RowSeed, look: RowLook?) {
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
                .clickable { },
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

/** One poster of the Films and Séries rows: the artwork, the name under it and the year beneath. */
@Composable
private fun PosterRowCard(seed: RowSeed, look: RowLook?) {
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
                .clickable { },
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

/**
 * One highlight: the poster is the card, edge to edge, under a foot that darkens towards the
 * bottom so the words hold on any picture. The words are the title's own art, centred and low, and
 * beneath it its genre and year; until the art arrives, and for a title without one, the name is
 * written instead.
 *
 * The card is drawn from the seed alone until TMDB answers, and from the answer when it does, so
 * the row is never a row of holes and the words are never invented by the lookup.
 *
 * Its shape is cut in the card's own layer rather than with a clip on the modifier: a layer cuts
 * on the drawing itself, and the hairline a clipped edge leaves along the curve goes with it.
 */
@Composable
private fun HighlightCard(seed: Seed, look: Look?) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.68f)
            .graphicsLayer {
                shape = CARD_SHAPE
                clip = true
            }
            .background(seed.tint)
            .clickable { },
    ) {
        // The artwork: the whole card, cropped to it, a hair over so the cut never shows its edge.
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
        // The foot's shade: nothing at the top, black by the words, so they read on any picture.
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
                // The title as its own artwork, the way the poster writes it. Fitted, never
                // cropped: a logo cut at its edges reads as a typo.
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
                "${seed.genre} · ${look?.year ?: seed.year}",
                color = Color.White.copy(alpha = 0.66f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The page indicator: the current page a short white bar, the rest round dots.
 *
 * A dot grows into the bar and back as the row moves, rather than the pair swapping places in one
 * step, so the mark travels with the card instead of blinking after it.
 */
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
