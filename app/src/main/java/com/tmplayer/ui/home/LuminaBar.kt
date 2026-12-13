package com.tmplayer.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The places the bar leads to. */
internal enum class LuminaTab { Home, Search, List, Profile }

/** How far the bar sits from the sides, how tall it is, and the room a screen must leave for it. */
internal val BAR_SIDE = 14.dp
internal val BAR_HEIGHT = 74.dp
internal val BAR_ROOM = 118.dp

private val BarShape = RoundedCornerShape(percent = 50)

/** The grey the resting marks are drawn in: light, but clearly behind the white of the open one. */
private val Resting = Color(0xFFC9C9C9)

/**
 * The floating bar: a clear pill of glass, four places, the open one on a lighter plate.
 *
 * The glass is a grey wash with a light rim, a sheen from the top and a shadow under it, so it
 * reads as a pane over whatever it floats on. Its marks are white when open and grey when not,
 * and the profile is the person's own avatar.
 */
@Composable
internal fun LuminaBar(
    current: LuminaTab,
    profile: LuminaProfile,
    onPick: (LuminaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = BAR_SIDE, vertical = 10.dp)
            .height(BAR_HEIGHT)
            .shadow(20.dp, BarShape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(BarShape)
            // The glass: a grey wash, a light sheen at the top and a rim all the way round.
            .background(Color(0xFF9A9A9A).copy(alpha = 0.26f))
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.20f),
                    0.45f to Color.White.copy(alpha = 0.06f),
                    1f to Color.White.copy(alpha = 0.12f),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.26f), BarShape),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarItem("Início", current == LuminaTab.Home, { onPick(LuminaTab.Home) }) { on ->
            HomeGlyph(on)
        }
        BarItem("Busca", current == LuminaTab.Search, { onPick(LuminaTab.Search) }) { on ->
            SearchGlyph(on)
        }
        BarItem("Minha lista", current == LuminaTab.List, { onPick(LuminaTab.List) }) { on ->
            ListGlyph(on)
        }
        BarItem("Perfil", current == LuminaTab.Profile, { onPick(LuminaTab.Profile) }) { on ->
            Box(
                Modifier
                    .size(27.dp)
                    .clip(BarShape)
                    .then(if (on) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.9f), BarShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Avatar(profile, 24.dp)
            }
        }
    }
}

/** One place of the bar: its mark and its name, on a plate when it is the open one. */
@Composable
private fun BarItem(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    glyph: @Composable (Boolean) -> Unit,
) {
    Column(
        Modifier
            .clip(BarShape)
            .background(if (active) Color.White.copy(alpha = 0.17f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(27.dp), contentAlignment = Alignment.Center) { glyph(active) }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = if (active) Color.White else Resting,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
        )
    }
}

private fun ink(active: Boolean): Color = if (active) Color.White else Resting

/** A house, filled: the roof over the body. */
@Composable
private fun HomeGlyph(active: Boolean) {
    Canvas(Modifier.size(26.dp)) {
        val roof = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.12f)
            lineTo(size.width * 0.94f, size.height * 0.5f)
            lineTo(size.width * 0.84f, size.height * 0.5f)
            lineTo(size.width * 0.84f, size.height * 0.86f)
            lineTo(size.width * 0.16f, size.height * 0.86f)
            lineTo(size.width * 0.16f, size.height * 0.5f)
            lineTo(size.width * 0.06f, size.height * 0.5f)
            close()
        }
        drawPath(roof, ink(active))
    }
}

/** A magnifier: the glass and its handle, one weight. */
@Composable
private fun SearchGlyph(active: Boolean) {
    Canvas(Modifier.size(26.dp)) {
        val stroke = 2.1.dp.toPx()
        drawCircle(
            ink(active),
            radius = size.width * 0.3f,
            center = Offset(size.width * 0.43f, size.height * 0.42f),
            style = Stroke(stroke),
        )
        drawLine(
            ink(active),
            Offset(size.width * 0.65f, size.height * 0.64f),
            Offset(size.width * 0.92f, size.height * 0.9f),
            stroke,
            StrokeCap.Round,
        )
    }
}

/** A shelf: the box with its lid, drawn solid with a cut line under the lid. */
@Composable
private fun ListGlyph(active: Boolean) {
    Canvas(Modifier.size(26.dp)) {
        val stroke = 2.1.dp.toPx()
        val radius = CornerRadius(3.dp.toPx())
        // The lid.
        drawRoundRect(
            ink(active),
            topLeft = Offset(size.width * 0.16f, size.height * 0.14f),
            size = Size(size.width * 0.68f, size.height * 0.2f),
            cornerRadius = radius,
            style = Stroke(stroke),
        )
        // The body, with the gap under the lid left open.
        drawRoundRect(
            ink(active),
            topLeft = Offset(size.width * 0.16f, size.height * 0.44f),
            size = Size(size.width * 0.68f, size.height * 0.42f),
            cornerRadius = radius,
            style = Stroke(stroke),
        )
        // The cut, across the middle of the body.
        drawLine(
            ink(active),
            Offset(size.width * 0.38f, size.height * 0.65f),
            Offset(size.width * 0.62f, size.height * 0.65f),
            stroke,
            StrokeCap.Round,
        )
    }
}
