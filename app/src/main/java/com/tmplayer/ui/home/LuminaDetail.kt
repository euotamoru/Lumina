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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
 * the picture's fade and the page's black meet nowhere, and no seam is drawn between them.
 */
private const val HEAD_SHARE = 0.70f

/** The head's height, and the ground it darkens over once the page has moved. */
private val HEAD_HEIGHT = 96.dp

private val CARD_SHAPE = RoundedCornerShape(14.dp)

/** The button's own shape: a soft card, not a pill. */
private val BUTTON_SHAPE = RoundedCornerShape(16.dp)

/** The size segment of a TMDB image address, whatever size the API asked for. */
private val TmdbSize = Regex("/t/p/[^/]+/")

private fun fullSize(url: String): String = url.replace(TmdbSize, "/t/p/original/")

/**
 * The episode ratings of the mock, picked by season and number.
 *
 * TMDB's episodes carry no rating of their own, and a number that is always the same would read as
 * a bug, so each episode takes one from here by where it sits.
 */
private val EpisodeRatings = listOf("9.5", "9.1", "8.8", "9.3", "8.6", "9.0", "8.4", "9.4")

private fun ratingFor(season: Int, number: Int): String =
    EpisodeRatings[(season * 7 + number * 3) % EpisodeRatings.size]

/** A length in hours and minutes, the way a running time is written. */
private fun lengthOf(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 && rest > 0 -> "${hours}h ${rest}m"
        hours > 0 -> "${hours}h"
        else -> "${rest}m"
    }
}

private val Months = listOf(
    "janeiro", "fevereiro", "março", "abril", "maio", "junho",
    "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
)

/** An air date written out: `2019-05-20` becomes `20 de maio de 2019`. */
private fun writtenDate(iso: String): String {
    val parts = iso.split("-")
    if (parts.size < 3) return iso
    val day = parts[2].toIntOrNull() ?: return iso
    val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return iso
    return "$day de ${Months[month - 1]} de ${parts[0]}"
}

/**
 * One title's page.
 *
 * The artwork takes the head and runs out into black, the title's own art sits at the foot of it,
 * with the genres and the way in under it, all inside the same block and all of it gone to black
 * before the block ends. The page goes on black with what is known about the work: the year and
 * the rating, the synopsis and, for a show, its seasons and episodes.
 *
 * The way in is one card for every title: Play for a film, and for a show that has been started,
 * the place it stopped.
 *
 * The head is fixed, as on the Home, and holds the way back, the title's art and the way to the
 * list. Its black only comes on once the page has been scrolled away from the top.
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

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            // The artwork, and under it the genres and the way in, all in one block: the fade is
            // black before the block ends, and the page is black, so nothing marks the join.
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
                                0.26f to Color.Transparent,
                                0.44f to Color.Black.copy(alpha = 0.3f),
                                0.6f to Color.Black.copy(alpha = 0.72f),
                                0.74f to Color.Black.copy(alpha = 0.95f),
                                0.84f to Color.Black,
                                1f to Color.Black,
                            ),
                        ),
                )

                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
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
                    Spacer(Modifier.height(12.dp))
                    Text(
                        spec.genres,
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 26.dp),
                    )
                    Spacer(Modifier.height(16.dp))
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
                Spacer(Modifier.height(8.dp))
                Text(
                    if (expanded) "Mostrar menos" else "Mostrar mais",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    modifier = Modifier.padding(horizontal = 26.dp).clickable { expanded = !expanded },
                )
            }
            Spacer(Modifier.height(28.dp))

            // The seasons, and the episodes of the one on show. The season on show is a barely
            // there dark chip with its word in white; the others are grey words alone.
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                                .clickable { season = number }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                        ) {
                            Text(
                                "Temporada $number",
                                color = if (on) Color.White else Color.White.copy(alpha = 0.45f),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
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

            Spacer(Modifier.height(40.dp))
            Spacer(Modifier.height(40.dp).windowInsetsPadding(WindowInsets.navigationBars))
        }

        // The head's ground: nothing at the top, its black once the page has moved.
        Box(
            Modifier
                .fillMaxWidth()
                .height(HEAD_HEIGHT)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.95f * headScrim),
                        0.6f to Color.Black.copy(alpha = 0.85f * headScrim),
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
 * The play mark: a filled triangle with its corners rounded.
 *
 * The path is filled for the body and stroked on the same path with a round join for the corners,
 * which is what takes the point off them; a plain triangle reads as a shard next to the reference.
 */
@Composable
private fun PlayGlyph() {
    Canvas(Modifier.size(15.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.14f)
            lineTo(size.width * 0.9f, size.height * 0.5f)
            lineTo(size.width * 0.16f, size.height * 0.86f)
            close()
        }
        drawPath(path, Color.Black)
        drawPath(
            path,
            Color.Black,
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round),
        )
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
 * One episode: its still, the number in the corner, its name and words, and at the foot its
 * length and rating on the left and the day it aired, written out, on the right. Pressing it is
 * what plays it.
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
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The length, then the rating, on the left.
                episode.runtimeMin?.let { minutes ->
                    Text(
                        lengthOf(minutes),
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    "IMDb",
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    ratingFor(season, number),
                    color = Tone.accent,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                )
                Spacer(Modifier.weight(1f))
                // The day it aired, written out, on the right.
                episode.airDate?.let { date ->
                    Text(
                        writtenDate(date),
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        maxLines = 1,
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
