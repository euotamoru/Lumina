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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/** How far the bar sits from the sides, and how tall it is: the room a screen must leave for it. */
internal val BAR_SIDE = 26.dp
internal val BAR_HEIGHT = 62.dp
internal val BAR_ROOM = 104.dp

private val BarShape = RoundedCornerShape(18.dp)

/**
 * The floating bar: frosted glass, a card rather than a pill, four places.
 *
 * The open place is white on a soft light plate; the rest are white at half strength, so the bar
 * reads at a glance and stays out of the way. The profile is the person's own avatar.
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
            .clip(BarShape)
            // The glass: a dark wash, a light rim and a faint sheen from the top.
            .background(Color.Black.copy(alpha = 0.55f))
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.10f),
                    0.5f to Color.White.copy(alpha = 0.02f),
                    1f to Color.Transparent,
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), BarShape),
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
            Box(Modifier.size(22.dp)) {
                Avatar(profile, 22.dp)
                if (!on) {
                    Box(Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.35f)))
                }
            }
        }
    }
}

/** One place of the bar: its mark and its name, lit when it is the open one. */
@Composable
private fun BarItem(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    glyph: @Composable (Boolean) -> Unit,
) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) Color.White.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(21.dp), contentAlignment = Alignment.Center) { glyph(active) }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.5f),
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
        )
    }
}

private fun ink(active: Boolean) = if (active) Color.White else Color.White.copy(alpha = 0.5f)

/** A house: roof and body, in one stroke. */
@Composable
private fun HomeGlyph(active: Boolean) {
    Canvas(Modifier.size(19.dp)) {
        val stroke = 1.7.dp.toPx()
        val roof = Path().apply {
            moveTo(size.width * 0.1f, size.height * 0.48f)
            lineTo(size.width * 0.5f, size.height * 0.12f)
            lineTo(size.width * 0.9f, size.height * 0.48f)
        }
        drawPath(roof, ink(active), style = Stroke(stroke, cap = StrokeCap.Round))
        drawRoundRect(
            ink(active),
            topLeft = Offset(size.width * 0.22f, size.height * 0.46f),
            size = Size(size.width * 0.56f, size.height * 0.42f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

/** A magnifier: the glass and its handle. */
@Composable
private fun SearchGlyph(active: Boolean) {
    Canvas(Modifier.size(19.dp)) {
        val stroke = 1.7.dp.toPx()
        drawCircle(
            ink(active),
            radius = size.width * 0.31f,
            center = Offset(size.width * 0.43f, size.height * 0.43f),
            style = Stroke(stroke),
        )
        drawLine(
            ink(active),
            Offset(size.width * 0.66f, size.height * 0.66f),
            Offset(size.width * 0.9f, size.height * 0.9f),
            stroke,
            StrokeCap.Round,
        )
    }
}

/** A bookmark: the ribbon. */
@Composable
private fun ListGlyph(active: Boolean) {
    Canvas(Modifier.size(19.dp)) {
        val stroke = 1.7.dp.toPx()
        val ribbon = Path().apply {
            moveTo(size.width * 0.26f, size.height * 0.12f)
            lineTo(size.width * 0.74f, size.height * 0.12f)
            lineTo(size.width * 0.74f, size.height * 0.88f)
            lineTo(size.width * 0.5f, size.height * 0.68f)
            lineTo(size.width * 0.26f, size.height * 0.88f)
            close()
        }
        drawPath(ribbon, ink(active), style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
