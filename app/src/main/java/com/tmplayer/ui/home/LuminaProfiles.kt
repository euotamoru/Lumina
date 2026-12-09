package com.tmplayer.ui.home

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tmplayer.ui.theme.Tone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One profile: who is watching, on this device only. */
internal data class LuminaProfile(
    val id: String,
    val name: String,
    /** The avatar's own colour, an index into [AvatarColors]. */
    val color: Int,
)

/** The colours an avatar can wear. */
internal val AvatarColors = listOf(
    0xFFE8523F,
    0xFF3F7BE8,
    0xFF2FA98C,
    0xFFB95FD6,
    0xFFE8A33F,
    0xFF3FC3E8,
    0xFFD64F8C,
    0xFF7A8B3F,
)

/** The most profiles one device may hold. */
internal const val MAX_PROFILES = 4

/**
 * The profiles, kept on the device.
 *
 * Nothing here talks to Telegram: a profile is a name and a colour, written to a small file in
 * the app's own storage and read back on the next launch. The one that is open is kept too, so a
 * restart comes back to the same person. When accounts are wired up, this is what they will hang
 * off; until then it is a switch of its own.
 */
internal object LuminaProfiles {

    private const val PREFS = "lumina_profiles"
    private const val KEY_LIST = "list"
    private const val KEY_ACTIVE = "active"
    private const val FIELD = "\u0001"
    private const val ROW = "\u0002"

    private val _list = MutableStateFlow<List<LuminaProfile>>(emptyList())
    val list: StateFlow<List<LuminaProfile>> = _list.asStateFlow()

    private val _active = MutableStateFlow<String?>(null)
    val active: StateFlow<String?> = _active.asStateFlow()

    private var loaded = false

    /** Reads what the device holds, once, and gives a first profile to an install with none. */
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_LIST, null).orEmpty()
        val read = stored.split(ROW)
            .filter { it.isNotBlank() }
            .mapNotNull { row ->
                val parts = row.split(FIELD)
                if (parts.size < 3) return@mapNotNull null
                LuminaProfile(parts[0], parts[1], parts[2].toIntOrNull() ?: 0)
            }
        _list.value = if (read.isEmpty()) {
            // A first install opens on somebody rather than on the picker.
            listOf(LuminaProfile(id = newId(), name = "Lumina", color = 0))
        } else {
            read
        }
        _active.value = prefs.getString(KEY_ACTIVE, null)?.takeIf { id -> _list.value.any { it.id == id } }
            ?: _list.value.firstOrNull()?.id
        save(context)
    }

    fun setActive(context: Context, id: String?) {
        _active.value = id
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ACTIVE, id).apply()
    }

    /** Adds a profile, if there is room for one. Returns its id. */
    fun add(context: Context, name: String, color: Int): String? {
        if (_list.value.size >= MAX_PROFILES) return null
        val profile = LuminaProfile(id = newId(), name = name.ifBlank { "Perfil" }, color = color)
        _list.update { it + profile }
        save(context)
        return profile.id
    }

    fun update(context: Context, id: String, name: String, color: Int) {
        _list.update { list ->
            list.map { if (it.id == id) it.copy(name = name.ifBlank { it.name }, color = color) else it }
        }
        save(context)
    }

    /** Removes a profile, and opens another one when the removed one was open. */
    fun remove(context: Context, id: String) {
        if (_list.value.size <= 1) return
        _list.update { list -> list.filterNot { it.id == id } }
        if (_active.value == id) setActive(context, _list.value.firstOrNull()?.id)
        save(context)
    }

    private fun save(context: Context) {
        val text = _list.value.joinToString(ROW) { "${it.id}$FIELD${it.name}$FIELD${it.color}" }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, text).apply()
    }

    private fun newId(): String = "p" + System.nanoTime().toString(36)
}

/** A round avatar: the profile's colour and the first letter of its name. */
@Composable
internal fun Avatar(profile: LuminaProfile, size: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(AvatarColors[profile.color % AvatarColors.size])),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            profile.name.trim().take(1).uppercase().ifEmpty { "?" },
            color = Color.White,
            style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.42f).sp),
        )
    }
}

/**
 * Who is watching: the profiles on this device, and the way to add one or change one.
 *
 * Two to a line, four at most. A small pencil on each avatar opens it for editing; the name is
 * what opens it for watching.
 */
@Composable
internal fun ProfilesScreen(
    profiles: List<LuminaProfile>,
    onPick: (LuminaProfile) -> Unit,
    onCreate: () -> Unit,
    onEdit: (LuminaProfile) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp),
    ) {
        Spacer(Modifier.height(56.dp))
        Text(
            "Quem está assistindo?",
            color = Color.White,
            style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Cada perfil guarda a sua própria lista.",
            color = Color.White.copy(alpha = 0.5f),
            style = TextStyle(fontSize = 13.sp),
        )
        Spacer(Modifier.height(38.dp))

        // Two to a line, and the pair is what is laid out: the picker never holds more than four.
        profiles.chunked(2).forEach { pair ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                pair.forEach { profile ->
                    ProfileTile(
                        profile = profile,
                        onPick = { onPick(profile) },
                        onEdit = { onEdit(profile) },
                        modifier = Modifier.weight(1f),
                    )
                }
                // An odd last one keeps the width of its pair.
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(24.dp))
        }

        if (profiles.size < MAX_PROFILES) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onCreate)
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = Color.White, style = TextStyle(fontSize = 18.sp))
                }
                Spacer(Modifier.size(12.dp))
                Text(
                    "Novo perfil",
                    color = Color.White.copy(alpha = 0.85f),
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                )
            }
        }

        Spacer(Modifier.height(40.dp))
        Spacer(Modifier.height(40.dp).windowInsetsPadding(WindowInsets.navigationBars))
    }
}

/** One profile of the picker: the avatar, the pencil and the name under it. */
@Composable
private fun ProfileTile(
    profile: LuminaProfile,
    onPick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.clickable(onClick = onPick)) {
            Avatar(profile, 92.dp)
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) {
                Text("✎", color = Color.White, style = TextStyle(fontSize = 13.sp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            profile.name,
            color = Color.White,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * One profile's page: its name, its colour and, for one that is not the last, the way to remove
 * it. [existing] null is a profile being made.
 */
@Composable
internal fun ProfileEditScreen(
    existing: LuminaProfile?,
    canDelete: Boolean,
    onSave: (name: String, color: Int) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var color by remember(existing?.id) { mutableStateOf(existing?.color ?: 0) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "Voltar",
            color = Color.White.copy(alpha = 0.7f),
            style = TextStyle(fontSize = 14.sp),
            modifier = Modifier.clickable(onClick = onBack),
        )
        Spacer(Modifier.height(30.dp))

        Text(
            if (existing == null) "Novo perfil" else "Editar perfil",
            color = Color.White,
            style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(30.dp))

        // The avatar being built, and the colours to give it.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(Color(AvatarColors[color % AvatarColors.size])),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    name.trim().take(1).uppercase().ifEmpty { "?" },
                    color = Color.White,
                    style = TextStyle(fontSize = 42.sp, fontWeight = FontWeight.SemiBold),
                )
            }
        }
        Spacer(Modifier.height(26.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            AvatarColors.forEachIndexed { index, _ ->
                Box(
                    Modifier
                        .padding(horizontal = 5.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(AvatarColors[index]))
                        .clickable { color = index },
                    contentAlignment = Alignment.Center,
                ) {
                    if (index == color) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)))
                    }
                }
            }
        }

        Spacer(Modifier.height(38.dp))
        Text(
            "Nome",
            color = Color.White.copy(alpha = 0.55f),
            style = TextStyle(fontSize = 12.sp),
        )
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = name,
            onValueChange = { if (it.length <= 18) name = it },
            singleLine = true,
            cursorBrush = SolidColor(Color.White),
            textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Column {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        if (name.isEmpty()) {
                            Text("Nome do perfil", color = Color.White.copy(alpha = 0.3f), style = TextStyle(fontSize = 17.sp))
                        }
                        inner()
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.22f)))
                }
            },
        )

        Spacer(Modifier.height(40.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Tone.accent)
                .clickable { onSave(name.trim(), color) }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Salvar", color = Color.Black, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
        }

        if (existing != null && canDelete) {
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDelete)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Apagar perfil", color = Color.White.copy(alpha = 0.7f), style = TextStyle(fontSize = 14.sp))
            }
        }

        Spacer(Modifier.height(40.dp))
        Spacer(Modifier.height(40.dp).windowInsetsPadding(WindowInsets.navigationBars))
    }
}
