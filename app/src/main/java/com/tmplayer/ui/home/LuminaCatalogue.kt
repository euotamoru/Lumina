package com.tmplayer.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tmplayer.online.MetaQuery
import com.tmplayer.online.MetaResult
import com.tmplayer.online.OnlineMetadata
import com.tmplayer.ui.online.MetaPicture

/**
 * The catalogue the design is dressed with, in one place.
 *
 * The Home, the search and the list all draw from here, so a title is the same title wherever it
 * is met. Real ones, asked of TMDB by their original names; nothing of Telegram yet.
 */
internal val LuminaFeatured = listOf(
    Spec("Dune: Part Two", "2024", TitleKind.Film, "Ficção científica • Aventura", "2024", Color(0xFF3A2A1C), runtime = "2h 46m", cert = "14", imdb = "8.5"),
    Spec("Oppenheimer", "2023", TitleKind.Film, "Drama • História", "2023", Color(0xFF241F1B), runtime = "3h 00m", cert = "14", imdb = "8.3"),
    Spec("Interstellar", "2014", TitleKind.Film, "Ficção científica • Aventura", "2014", Color(0xFF1B2430), runtime = "2h 49m", cert = "12", imdb = "8.7"),
    Spec("The Batman", "2022", TitleKind.Film, "Ação • Crime", "2022", Color(0xFF301A1A), runtime = "2h 56m", cert = "14", imdb = "7.8"),
    Spec("Blade Runner 2049", "2017", TitleKind.Film, "Ficção científica • Drama", "2017", Color(0xFF2A2113), runtime = "2h 44m", cert = "14", imdb = "8.0"),
)

/** Half-watched shows, for the row under the highlights. */
internal val LuminaWatching = listOf(
    Spec("Severance", "2022", TitleKind.Show, "Drama • Mistério", "T1 E7 • Episódio 7", Color(0xFF1B2430), cert = "14", imdb = "8.7", seasons = 2),
    Spec("Dark", "2017", TitleKind.Show, "Mistério • Ficção científica", "T2 E3 • Episódio 3", Color(0xFF241F1B), cert = "16", imdb = "8.7", seasons = 3),
    Spec("The Bear", "2022", TitleKind.Show, "Drama • Comédia", "T2 E4 • Episódio 4", Color(0xFF3A2213), cert = "16", imdb = "8.6", seasons = 3),
    Spec("Andor", "2022", TitleKind.Show, "Ficção científica • Drama", "T1 E5 • Episódio 5", Color(0xFF2A2113), cert = "14", imdb = "8.4", seasons = 2),
)

/** The Films row, and the films the search offers. */
internal val LuminaFilms = listOf(
    Spec("The Nice Guys", "2016", TitleKind.Film, "Comédia • Crime", "2016", Color(0xFF301A1A), runtime = "1h 56m", cert = "14", imdb = "7.4"),
    Spec("Sicario", "2015", TitleKind.Film, "Suspense • Ação", "2015", Color(0xFF241C22), runtime = "2h 01m", cert = "16", imdb = "7.6"),
    Spec("Prisoners", "2013", TitleKind.Film, "Suspense • Drama", "2013", Color(0xFF1F2A2C), runtime = "2h 33m", cert = "14", imdb = "8.1"),
    Spec("Nightcrawler", "2014", TitleKind.Film, "Suspense • Crime", "2014", Color(0xFF2A2113), runtime = "1h 57m", cert = "14", imdb = "7.8"),
    Spec("Gone Girl", "2014", TitleKind.Film, "Suspense • Drama", "2014", Color(0xFF3A2A1C), runtime = "2h 29m", cert = "14", imdb = "8.1"),
)

/** The Séries row, and the shows the search offers. */
internal val LuminaSeries = listOf(
    Spec("Chernobyl", "2019", TitleKind.Show, "Drama • História", "2019", Color(0xFF241F1B), cert = "16", imdb = "9.4", seasons = 1),
    Spec("Severance", "2022", TitleKind.Show, "Drama • Mistério", "2022", Color(0xFF1B2430), cert = "14", imdb = "8.7", seasons = 2),
    Spec("Dark", "2017", TitleKind.Show, "Mistério • Ficção científica", "2017", Color(0xFF301A1A), cert = "16", imdb = "8.7", seasons = 3),
    Spec("The Bear", "2022", TitleKind.Show, "Drama • Comédia", "2022", Color(0xFF3A2213), cert = "16", imdb = "8.6", seasons = 3),
    Spec("Andor", "2022", TitleKind.Show, "Ficção científica • Drama", "2022", Color(0xFF1F2A2C), cert = "14", imdb = "8.4", seasons = 2),
)

/** Everything, for the search and the related rows. */
internal val LuminaAll: List<Spec> = (LuminaFeatured + LuminaFilms + LuminaSeries).distinctBy { it.title }

/** What the list holds for now: a few titles, as if they had been saved. */
internal val LuminaSaved: List<Spec> = listOf(
    LuminaFeatured[3],
    LuminaFilms[1],
    LuminaSeries[0],
    LuminaFeatured[2],
    LuminaFilms[3],
    LuminaSeries[3],
)

private val TileShape = RoundedCornerShape(12.dp)

/**
 * One poster of a grid: the artwork, the name under it and the year beneath.
 *
 * The artwork is looked up by the title itself, so the tile is complete on its own and a grid is
 * only a list of these.
 */
@Composable
internal fun PosterTile(spec: Spec, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val online = OnlineMetadata.current
    var poster by remember(spec.title) { mutableStateOf<String?>(null) }
    LaunchedEffect(spec.title, online) {
        val provider = online ?: return@LaunchedEffect
        val found = runCatching { provider.lookup(MetaQuery(spec.title, spec.year.toIntOrNull())) }
            .getOrNull() as? MetaResult.Found ?: return@LaunchedEffect
        poster = found.info.posterUrl?.replace(Regex("/t/p/[^/]+/"), "/t/p/original/")
    }
    Column(modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .graphicsLayer {
                    shape = TileShape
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
        Spacer(Modifier.height(7.dp))
        Text(
            spec.title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            spec.year,
            color = Color.White.copy(alpha = 0.45f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        )
    }
}
