package com.tmplayer.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tmplayer.ui.theme.Tone

/** The search's own marks: what is being looked for. */
private enum class ExploreKind(val label: String) {
    Films("Filmes"),
    Series("Séries"),
    Anime("Animes"),
}

/**
 * The search, in one page: what is typed, and what there is to explore.
 *
 * Both live here because they are one act: the field narrows what the chips below already offer,
 * and the chips narrow it further. A title appears only once the chips say which kind it is.
 */
@Composable
internal fun LuminaSearch(
    onOpen: (Spec) -> Unit,
    modifier: Modifier = Modifier,
) {
    var typed by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(ExploreKind.Films) }

    val pool = when (kind) {
        ExploreKind.Films -> LuminaFilms + LuminaFeatured
        ExploreKind.Series -> LuminaSeries
        ExploreKind.Anime -> LuminaSeries.take(2)
    }
    val shown = remember(pool, typed) {
        val needle = typed.trim()
        if (needle.isEmpty()) pool else pool.filter { it.title.contains(needle, ignoreCase = true) }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize().background(Color.Black),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = BAR_ROOM),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(14.dp).windowInsetsPadding(WindowInsets.statusBars))
                Spacer(Modifier.height(18.dp))
                Text(
                    "Busca",
                    color = Color.White,
                    style = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.height(18.dp))
                // The field.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = typed,
                        onValueChange = { typed = it },
                        singleLine = true,
                        cursorBrush = SolidColor(Tone.accent),
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (typed.isEmpty()) {
                                    Text(
                                        "Buscar filmes e séries",
                                        color = Color.White.copy(alpha = 0.35f),
                                        style = TextStyle(fontSize = 15.sp),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
                Spacer(Modifier.height(30.dp))
                Text(
                    "Explorar",
                    color = Color.White,
                    style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExploreKind.entries.forEach { option ->
                        val on = option == kind
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                                .clickable { kind = option }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                        ) {
                            Text(
                                option.label,
                                color = if (on) Color.White else Color.White.copy(alpha = 0.45f),
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
        items(shown, key = { it.title }) { spec ->
            PosterTile(spec, onClick = { onOpen(spec) })
        }
    }
}

/** What has been saved, in the same grid as the search. */
@Composable
internal fun LuminaList(
    onOpen: (Spec) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize().background(Color.Black),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = BAR_ROOM),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(14.dp).windowInsetsPadding(WindowInsets.statusBars))
                Spacer(Modifier.height(18.dp))
                Text(
                    "Minha lista",
                    color = Color.White,
                    style = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${LuminaSaved.size} títulos guardados",
                    color = Color.White.copy(alpha = 0.45f),
                    style = TextStyle(fontSize = 13.sp),
                )
                Spacer(Modifier.height(22.dp))
            }
        }
        items(LuminaSaved, key = { it.title }) { spec ->
            PosterTile(spec, onClick = { onOpen(spec) })
        }
    }
}

/** The person's own page: who is watching, and the ways to change that or leave. */
@Composable
internal fun LuminaProfileTab(
    profile: LuminaProfile,
    profileCount: Int,
    onEdit: () -> Unit,
    onSwitch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 26.dp),
    ) {
        Spacer(Modifier.height(40.dp))
        Text(
            "Perfil",
            color = Color.White,
            style = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(34.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Avatar(profile, 108.dp)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            profile.name,
            color = Color.White,
            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(36.dp))

        ProfileRow("Editar perfil", onEdit)
        if (profileCount > 1) {
            Spacer(Modifier.height(12.dp))
            ProfileRow("Trocar de perfil", onSwitch)
        }

        Spacer(Modifier.height(BAR_ROOM))
    }
}

/** One line of the profile page. */
@Composable
private fun ProfileRow(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 17.dp),
    ) {
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
        )
    }
}
