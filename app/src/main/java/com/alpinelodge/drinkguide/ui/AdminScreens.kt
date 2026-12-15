package com.alpinelodge.drinkguide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alpinelodge.drinkguide.Drink
import com.alpinelodge.drinkguide.ingredientLines
import com.alpinelodge.drinkguide.parseIngredientLines
import com.alpinelodge.drinkguide.parseLines
import kotlinx.coroutines.launch

@Composable
fun AdminLoginDialog(cloudEnabled: Boolean, onDismiss: () -> Unit, onSignIn: suspend (String, String) -> Unit) {
    val S = LocalStrings.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Alpine.Card,
        title = { Text(S.adminSignIn, fontWeight = FontWeight.Bold) },
        text = {
            if (!cloudEnabled) {
                Text(S.cloudMissing, color = Alpine.Muted)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(S.adminHelp, color = Alpine.Muted, fontSize = 14.sp)
                    OutlinedTextField(
                        email, { email = it }, label = { Text(S.email) }, singleLine = true, enabled = !busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        password, { password = it }, label = { Text(S.password) }, singleLine = true, enabled = !busy,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(),
                    )
                    error?.let { Text(it, color = Alpine.Verify, fontSize = 14.sp) }
                }
            }
        },
        confirmButton = {
            if (cloudEnabled) {
                TextButton(
                    enabled = !busy && email.isNotBlank() && password.isNotEmpty(),
                    onClick = {
                        busy = true; error = null
                        scope.launch {
                            try { onSignIn(email, password) } catch (e: Exception) { error = e.message ?: S.signInFailed }
                            busy = false
                        }
                    },
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(S.signIn, fontWeight = FontWeight.SemiBold, color = Alpine.Pine)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(if (cloudEnabled) S.cancel else S.ok, color = Alpine.Muted) } },
    )
}

@Composable
fun EditDrinkScreen(
    original: Drink?,
    defaultSection: String,
    categories: List<String>,
    spanishCategories: List<String>,
    wide: Boolean,
    onCancel: () -> Unit,
    onSave: suspend (Drink) -> Unit,
    onDelete: suspend (String) -> Unit,
) {
    val S = LocalStrings.current
    val key = original?.id ?: "new"
    val t = original?.es
    var name by rememberSaveable(key) { mutableStateOf(original?.name ?: "") }
    var section by rememberSaveable(key) { mutableStateOf(original?.section ?: defaultSection) }
    var verify by rememberSaveable(key) { mutableStateOf(original?.verify ?: false) }
    var spanishTab by rememberSaveable(key) { mutableStateOf(false) }
    // English text, then the Spanish text servers see in Español.
    val en = TextFields.remember(key, original)
    val es = TextFields.remember(key + "-es", t)
    var busy by rememberSaveable(key) { mutableStateOf(false) }
    var error by rememberSaveable(key) { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable(key) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val liquor = section == Drink.SECTION_LIQUOR

    fun build(): Drink {
        val base = en.toDrink(original?.id ?: "", name.trim(), section).copy(verify = verify)
        val spanish = es.toDrink(base.id, base.name, section)
        return base.copy(category = base.category.ifBlank { "Other" }, es = if (es.isBlank()) null else spanish)
    }

    Column(Modifier.fillMaxSize().background(Alpine.Snow)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)).background(Alpine.Pine)
                .statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).clickable(enabled = !busy, onClick = onCancel).padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Alpine.AmberSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(S.cancel, color = Alpine.AmberSoft, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Text(if (original == null) S.addDrink else S.editDrink, color = Alpine.Card, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Alpine.Amber))
                Spacer(Modifier.width(8.dp))
                Text(S.savesEverywhere, color = Alpine.AmberSoft, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Alpine.Card).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Field(S.name, name, { name = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(S.cocktail, !liquor) { section = Drink.SECTION_COCKTAIL }
                    Chip(S.liquorPour, liquor) { section = Drink.SECTION_LIQUOR }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("English", !spanishTab) { spanishTab = false }
                    Chip("Español", spanishTab) { spanishTab = true }
                }
                if (spanishTab) Text(S.spanishHelp, color = Alpine.Muted, fontSize = 14.sp)
                val f = if (spanishTab) es else en
                val hintCats = if (spanishTab) spanishCategories else categories
                Pair(wide,
                    { Field(S.category, f.category, { f.category = it }, it, hint = hintCats.take(6).joinToString(", ")) },
                    {
                        Field(if (liquor) S.aka else S.type, if (liquor) f.aka else f.kind,
                            { if (liquor) f.aka = it else f.kind = it }, it)
                    },
                )
                if (!liquor) {
                    Pair(wide, { Field(S.glass, f.glass, { f.glass = it }, it) }, { Field(S.iceField, f.ice, { f.ice = it }, it) })
                    Field(S.garnish, f.garnish, { f.garnish = it })
                    Field(S.ingredientsField, f.ingredients, { f.ingredients = it }, lines = 5, hint = "1.5 oz | Well vodka")
                } else {
                    Field(S.serveField, f.serve, { f.serve = it }, lines = 3)
                    Field(S.tip, f.tip, { f.tip = it })
                }
                Field(S.stepsField, f.steps, { f.steps = it }, lines = 5)
                Field(S.note, f.note, { f.note = it }, lines = 2)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (verify) Alpine.VerifySoft else Alpine.Snow)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(S.needsCheck, Modifier.weight(1f), color = if (verify) Alpine.Verify else Alpine.Muted,
                        fontWeight = FontWeight.Medium)
                    Switch(
                        verify, { verify = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Alpine.Verify, checkedThumbColor = Alpine.Card),
                    )
                }
                error?.let { Text(it, color = Alpine.Verify, fontSize = 14.sp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (original != null) {
                    Action(S.delete, Alpine.VerifySoft, Alpine.Verify, Modifier.weight(1f), enabled = !busy) { confirmDelete = true }
                }
                Action(if (busy) S.saving else S.save, Alpine.Pine, Alpine.Card, Modifier.weight(1f), enabled = !busy && name.isNotBlank()) {
                    busy = true; error = null
                    scope.launch {
                        try { onSave(build()) } catch (e: Exception) { error = e.message ?: S.couldNotSave; busy = false }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }

    if (confirmDelete && original != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Alpine.Card,
            title = { Text(S.deleteTitle(original.name)) },
            text = { Text(S.deleteBody) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false; busy = true; error = null
                    scope.launch {
                        try { onDelete(original.id) } catch (e: Exception) { error = e.message ?: S.couldNotDelete; busy = false }
                    }
                }) { Text(S.delete, color = Alpine.Verify, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(S.keep, color = Alpine.Muted) } },
        )
    }
}

/** The editable text of one language of a drink. */
private class TextFields(
    category: String, kind: String, aka: String, glass: String, ice: String, garnish: String,
    ingredients: String, steps: String, serve: String, tip: String, note: String,
) {
    var category by mutableStateOf(category)
    var kind by mutableStateOf(kind)
    var aka by mutableStateOf(aka)
    var glass by mutableStateOf(glass)
    var ice by mutableStateOf(ice)
    var garnish by mutableStateOf(garnish)
    var ingredients by mutableStateOf(ingredients)
    var steps by mutableStateOf(steps)
    var serve by mutableStateOf(serve)
    var tip by mutableStateOf(tip)
    var note by mutableStateOf(note)

    private fun all() = listOf(category, kind, aka, glass, ice, garnish, ingredients, steps, serve, tip, note)
    fun isBlank() = all().all { it.isBlank() }

    fun toDrink(id: String, name: String, section: String) = Drink(
        id = id, name = name, section = section, category = category.trim(), kind = kind.trim(), aka = aka.trim(),
        glass = glass.trim(), ice = ice.trim(), garnish = garnish.trim(),
        ingredients = parseIngredientLines(ingredients), steps = parseLines(steps), serve = parseLines(serve),
        tip = tip.trim(), note = note.trim(),
    )

    companion object {
        private val saver = listSaver<TextFields, String>(
            save = { it.all() },
            restore = { v -> TextFields(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10]) },
        )

        @Composable
        fun remember(key: String, d: Drink?): TextFields = rememberSaveable(key, saver = saver) {
            TextFields(
                d?.category ?: "", d?.kind ?: "", d?.aka ?: "", d?.glass ?: "", d?.ice ?: "", d?.garnish ?: "",
                d?.let { ingredientLines(it.ingredients) } ?: "", d?.steps?.joinToString("\n") ?: "",
                d?.serve?.joinToString("\n") ?: "", d?.tip ?: "", d?.note ?: "",
            )
        }
    }
}

/** Two fields side by side on tablets, stacked on phones. */
@Composable
private fun Pair(wide: Boolean, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    if (wide) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        first(Modifier.weight(1f))
        second(Modifier.weight(1f))
    } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        first(Modifier.fillMaxWidth())
        second(Modifier.fillMaxWidth())
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), lines: Int = 1, hint: String = "") {
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = modifier,
        label = { Text(label) },
        placeholder = if (hint.isNotBlank()) ({ Text(hint, color = Alpine.Line) }) else null,
        singleLine = lines == 1, minLines = lines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Alpine.Pine2, unfocusedBorderColor = Alpine.Line,
            focusedLabelColor = Alpine.Pine2, unfocusedContainerColor = Alpine.Snow, focusedContainerColor = Alpine.Card,
        ),
    )
}

@Composable
private fun Action(label: String, bg: Color, fg: Color, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier.widthIn(min = 120.dp).clip(RoundedCornerShape(14.dp)).background(if (enabled) bg else bg.copy(alpha = 0.5f))
            .clickable(enabled = enabled, onClick = onClick).padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}
