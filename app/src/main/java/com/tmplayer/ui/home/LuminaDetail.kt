package com.tmplayer.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tmplayer.online.MetaEpisode
import com.tmplayer.online.MetaInfo
import com.tmplayer.online.MetaQuery
import com.tmplayer.online.MetaResult
import com.tmplayer.online.OnlineMetadata
import com.tmplayer.ui.online.MetaPicture
import com.tmplayer.ui.theme.Tone

/** A film or a show: which one changes what the page offers. */
internal enum class TitleKind { Film, Show }

/**
 * One title as the pages know it: what is written about it here, and what TMDB is asked for it.
 *
 * The words that do not change (the genres, the length, the certificate, the rating) are carried,
 * because a genre is not worth a call and the rating is not in the metadata at all. The pictures,
 * the logo, the synopsis and the episodes come from the lookup.
 */
internal class Spec(
    val title: String,
    val year: String,
    val kind: TitleKind,
    /** The genres, already written the way the line reads them. */
    val genres: String,
    /** What a row card says under it: an episode when it is being watched, the year otherwise. */
    val line: String,
    val tint: Color,
    /** The length, for a film. */
    val runtime: String? = null,
    /** The age certificate, as a chip. */
    val cert: String? = null,
    val imdb: String? = null,
    /** How many seasons a show has. Nothing for a film. */
    val seasons: Int = 0,
)

/**
 * How much of the page the head block takes.
 *
 * It carries the artwork and, under it, the genres and the way in: both live inside the block so
 * the picture's fade and the page's ground meet nowhere, and no seam is drawn between them.
 */
private const val HEAD_SHARE = 0.70f

/** The head's height, and the ground it darkens over once the page has moved. */
private val HEAD_HEIGHT = 96.dp

/** How far the ground takes to end in black at the foot of the page. */
private val FOOT_FADE = 240.dp

private val CARD_SHAPE = RoundedCornerShape(14.dp)

/** The button's own shape: a soft card, not a pill. */
private val BUTTON_SHAPE = RoundedCornerShape(16.dp)

/** The size segment of a TMDB image address, whatever size the API asked for. */
private val TmdbSize = Regex("/t/p/[^/]+/")

private fun fullSize(url: String): String = url.replace(TmdbSize, "/t/p/original/")

/**
 * The page's ground, from the work's own colour.
 *
 * The artwork's colour, lifted a little so it reads as a colour at all: the picture runs out into
 * it, the head darkens over it, and the page ends in black far below. A page that faded to black
 * instead cut the picture off from everything under it.
 */
private fun groundOf(tint: Color): Color = lerp(tint, Color.White, 0.10f)

/**
 * One title's page.
 *
 * The artwork takes the head and runs out, in its own colour, into the ground the page is drawn
 * on. The title's own art sits at the foot of it, with the genres and the way in under it, all
 * inside the same block. The page goes on with what is known about the work: the year and the
 * rating, the synopsis and, for a show, its seasons and episodes.
 *
 * The ground is one flat colour for the whole page, and only the very foot of it runs to black:
 * a gradient behind the scrolling column would be measured against the screen rather than the
 * page and would darken early, drawing a line where the head block ends.
 *
 * The way in is one card for every title: Play for a film, and for a show that has been started,
 * the place it stopped.
 *
 * The head is fixed, as on the Home, and holds the way back, the title's art and the way to the
 * list. Its ground only comes on once the page has been scrolled away from the top.
 *
 * [onBack] closes the page. [onOpenRelated] swaps it for another title, which is what the row at
 * the foot is for.
 */
@Composable
internal fun LuminaDetail(
    spec: Spec,
    related: List<Spec>,
    onBack: () -> Unit,
    onOpenRelated: (Spec) -> Unit,
) {
    val online = OnlineMetadata.current
    var info by remember(spec.title) { mutableStateOf<MetaInfo?>(null) }
    var logo by remember(spec.title) { mutableStateOf<String?>(null) }
    var expanded by remember(spec.title) { mutableStateOf(false) }
    var season by remember(spec.title) { mutableStateOf(1) }
    var episodes by remember(spec.title) { mutableStateOf<List<MetaEpisode>>(emptyList()) }

    LaunchedEffect(spec.title, online) {
        val provider = online ?: return@LaunchedEffect
        runCatching { provider.setEnabled(true) }
        val found = runCatching { provider.lookup(MetaQuery(spec.title, spec.year.toIntOrNull())) }
            .getOrNull() as? MetaResult.Found ?: return@LaunchedEffect
        info = found.info
        // The title's own art, which the answer does not carry: it is asked for separately.
        logo = runCatching { provider.logo(found.info) }.getOrNull()?.let(::fullSize)
    }

    // The episodes of the season on show, asked for once that season is the one wanted.
    LaunchedEffect(spec.title, season, info, online) {
        val provider = online ?: return@LaunchedEffect
        val known = info ?: return@LaunchedEffect
        if (spec.kind != TitleKind.Show) return@LaunchedEffect
        episodes = runCatching { provider.season(known, season) }.getOrNull().orEmpty()
    }

    val art = info?.backdropUrl?.let(::fullSize) ?: info?.posterUrl?.let(::fullSize)
    val ground = groundOf(spec.tint)

    // A show whose card carries an episode has been started: the card says where to go back to.
    val resuming = if (spec.kind == TitleKind.Show && spec.line.startsWith("T")) {
        spec.line.substringBefore(" •")
    } else {
        null
    }

    val scroll = rememberScrollState()
    val scrolled by remember { derivedStateOf { scroll.value > 0 } }
    val headScrim by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(260),
        label = "headScrim",
    )

    Box(Modifier.fillMaxSize().background(ground)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            // The artwork, and under it the genres and the way in, all in one block: the fade ends
            // on the page's own colour, and there is no edge for a seam to sit on.
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(HEAD_SHARE)
                    .background(spec.tint),
            ) {
                if (art != null) {
                    MetaPicture(
                        art,
                        Modifier.fillMaxSize(),
                        maxWidth = 1080,
                    )
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.45f),
                                0.3f to Color.Transparent,
                                0.52f to ground.copy(alpha = 0.22f),
                                0.68f to ground.copy(alpha = 0.62f),
                                0.82f to ground.copy(alpha = 0.95f),
                                0.9f to ground,
                                1f to ground,
                            ),
                        ),
                )

                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The title's art.
                    if (logo != null) {
                        MetaPicture(
                            logo!!,
                            Modifier
                                .padding(horizontal = 60.dp)
                                .fillMaxWidth()
                                .aspectRatio(3f),
                            maxWidth = 900,
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text(
                            spec.title,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 30.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        spec.genres,
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 26.dp),
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp)
                            .height(54.dp)
                            .clip(BUTTON_SHAPE)
                            .background(Color.White.copy(alpha = 0.9f))
                            .clickable { },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayGlyph()
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (resuming != null) "Continuar assistindo" else "Assistir",
                            color = Color.Black,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
                        )
                    }
                }
            }

            // The year, the length, the certificate and the rating.
            Row(
                Modifier.padding(top = 22.dp).padding(horizontal = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    spec.year,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                )
                spec.runtime?.let { length ->
                    Spacer(Modifier.width(12.dp))
                    Text(
                        length,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    )
                }
                spec.cert?.let { cert ->
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            cert,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        )
                    }
                }
                spec.imdb?.let { rating ->
                    Spacer(Modifier.width(14.dp))
                    Text(
                        "IMDb",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        rating,
                        color = Tone.accent,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            // The synopsis, cut short until it is asked for whole.
            val overview = info?.overview.orEmpty()
            if (overview.isNotEmpty()) {
                Text(
                    overview,
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 26.dp),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.padding(horizontal = 26.dp).clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (expanded) "Mostrar menos" else "Mostrar mais",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (expanded) "▴" else "▾",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))

            // The seasons, and the episodes of the one on show. The season on show is a soft
            // white chip; the others are words alone.
            if (spec.kind == TitleKind.Show && spec.seasons > 0) {
                Text(
                    "Temporadas",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 21.sp),
                    modifier = Modifier.padding(horizontal = 22.dp),
                )
                Spacer(Modifier.height(14.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed((1..spec.seasons).toList()) { _, number ->
                        val on = number == season
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) Color.White.copy(alpha = 0.82f) else Color.Transparent)
                                .clickable { season = number }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                "Temporada $number",
                                color = if (on) Color.Black.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(episodes) { index, episode ->
                        EpisodeCard(episode, season, index + 1)
                    }
                }
                Spacer(Modifier.height(30.dp))
            }

            // The other titles.
            if (related.isNotEmpty()) {
                Text(
                    "Mais como este",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 21.sp),
                    modifier = Modifier.padding(horizontal = 22.dp),
                )
                Spacer(Modifier.height(16.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(related) { _, other ->
                        RelatedCard(other, onClick = { onOpenRelated(other) })
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            Text(
                "Com dados do TMDB",
                color = Color.White.copy(alpha = 0.4f),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                textAlign = TextAlign.End,
            )

            // The ground running out, at the very foot of the page.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(FOOT_FADE)
                    .background(Brush.verticalGradient(0f to ground, 1f to Color.Black)),
            )
            Spacer(Modifier.height(36.dp).windowInsetsPadding(WindowInsets.navigationBars))
        }

        // The head's ground: nothing at the top, its black once the page has moved.
        Box(
            Modifier
                .fillMaxWidth()
                .height(HEAD_HEIGHT)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0f to ground.copy(alpha = 0.98f * headScrim),
                        0.65f to ground.copy(alpha = 0.9f * headScrim),
                        1f to Color.Transparent,
                    ),
                )
                .windowInsetsPadding(WindowInsets.statusBars),
        )
        // The head itself: the way back, the title's art and the list.
        Row(
            Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onBack)
            Spacer(Modifier.weight(1f))
            if (logo != null) {
                MetaPicture(
                    logo!!,
                    Modifier
                        .height(26.dp)
                        .width(120.dp)
                        .graphicsLayer { alpha = headScrim },
                    maxWidth = 400,
                    contentScale = ContentScale.Fit,
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(44.dp).clickable { },
                contentAlignment = Alignment.Center,
            ) {
                PlusGlyph()
            }
        }
    }
}

/**
 * The play mark, drawn rather than set in type: a filled triangle whose point sits on the optical
 * centre, which a font glyph does not give.
 */
@Composable
private fun PlayGlyph() {
    Canvas(Modifier.size(13.dp)) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, size.height / 2f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path, Color.Black)
    }
}

/** The list mark: two rounded strokes crossing at the middle of their box. */
@Composable
private fun PlusGlyph() {
    Canvas(Modifier.size(19.dp)) {
        val stroke = 2.4.dp.toPx()
        drawLine(
            Color.White,
            Offset(size.width / 2f, 0f),
            Offset(size.width / 2f, size.height),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            Color.White,
            Offset(0f, size.height / 2f),
            Offset(size.width, size.height / 2f),
            stroke,
            StrokeCap.Round,
        )
    }
}

/** The way back: a plain chevron, as the reference draws it, with room around it to be pressed. */
@Composable
private fun BackButton(onBack: () -> Unit) {
    Box(
        Modifier.size(44.dp).clickable(onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val stroke = 2.2.dp.toPx()
            drawLine(
                Color.White,
                Offset(size.width * 0.66f, 0f),
                Offset(size.width * 0.32f, size.height / 2f),
                stroke,
                StrokeCap.Round,
            )
            drawLine(
                Color.White,
                Offset(size.width * 0.32f, size.height / 2f),
                Offset(size.width * 0.66f, size.height),
                stroke,
                StrokeCap.Round,
            )
        }
    }
}

/**
 * One episode: its still, the number in the corner, its name and words, and its length and air
 * date at the foot. Pressing it is what plays it.
 */
@Composable
private fun EpisodeCard(episode: MetaEpisode, season: Int, number: Int) {
    Box(
        Modifier
            .width(300.dp)
            .aspectRatio(16f / 9f)
            .graphicsLayer {
                shape = CARD_SHAPE
                clip = true
            }
            .background(Color(0xFF1A1A1A))
            .clickable { },
    ) {
        episode.stillUrl?.let { still ->
            MetaPicture(
                fullSize(still),
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.06f
                        scaleY = 1.06f
                    },
                maxWidth = 780,
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.25f),
                        0.45f to Color.Black.copy(alpha = 0.55f),
                        1f to Color.Black.copy(alpha = 0.9f),
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    "T$season E$number",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                episode.name.ifBlank { "Episódio $number" },
                color = Color.White,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (episode.overview.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    episode.overview,
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                episode.runtimeMin?.let { minutes ->
                    Text(
                        "${minutes}m",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    )
                    Spacer(Modifier.width(10.dp))
                }
                episode.airDate?.let { date ->
                    Text(
                        date,
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    )
                }
            }
        }
    }
}

/** One poster of the related row: the artwork, the name under it and the year beneath. */
@Composable
private fun RelatedCard(spec: Spec, onClick: () -> Unit) {
    val online = OnlineMetadata.current
    var poster by remember(spec.title) { mutableStateOf<String?>(null) }
    LaunchedEffect(spec.title, online) {
        val provider = online ?: return@LaunchedEffect
        val found = runCatching { provider.lookup(MetaQuery(spec.title, spec.year.toIntOrNull())) }
            .getOrNull() as? MetaResult.Found ?: return@LaunchedEffect
        poster = found.info.posterUrl?.let(::fullSize)
    }
    Column(Modifier.width(126.dp).clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .graphicsLayer {
                    shape = CARD_SHAPE
                    clip = true
                }
                .background(spec.tint),
        ) {
            if (poster != null) {
                MetaPicture(
                    poster!!,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.06f
                            scaleY = 1.06f
                        },
                    maxWidth = 500,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            spec.title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            spec.year,
            color = Color.White.copy(alpha = 0.5f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        )
    }
}
