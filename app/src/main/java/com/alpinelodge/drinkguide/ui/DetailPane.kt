package com.alpinelodge.drinkguide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alpinelodge.drinkguide.Drink

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrinkDetailPane(drink: Drink, wide: Boolean, showBack: Boolean, admin: Boolean, onBack: () -> Unit, onEdit: () -> Unit) {
    // Ticked ingredients / steps, reset when another drink is opened.
    var ticked by rememberSaveable(drink.id) { mutableStateOf(setOf<Int>()) }
    var stepsDone by rememberSaveable(drink.id) { mutableStateOf(setOf<Int>()) }
    val big = if (wide) 1.12f else 1f
    val S = LocalStrings.current

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ---------- Hero
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                .background(Alpine.Pine)
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showBack) {
                    Row(
                        Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onBack).padding(vertical = 6.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, S.back, tint = Alpine.AmberSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(drink.category, color = Alpine.AmberSoft, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Text(drink.category.uppercase(), color = Alpine.AmberSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.weight(1f))
                if (admin) {
                    Row(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(Alpine.Amber).clickable(onClick = onEdit)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Edit, null, tint = Alpine.Card, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(S.edit, color = Alpine.Card, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Text(drink.name, color = Alpine.Card, fontSize = (28 * big).sp, fontWeight = FontWeight.Bold, lineHeight = (34 * big).sp)
            val subtitle = listOf(drink.aka, if (drink.isLiquor) S.liquorWord else drink.kind).filter { it.isNotBlank() }.joinToString(" · ")
            if (subtitle.isNotBlank()) Text(subtitle, color = Alpine.AmberSoft, fontSize = 15.sp)
            if (!drink.isLiquor) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Fact(S.glass, drink.glass)
                    Fact(S.ice, drink.ice)
                    Fact(S.garnish, drink.garnish)
                }
            }
        }

        // ---------- Body
        BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp)) {
            val twoCol = maxWidth >= 640.dp
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (drink.verify) Banner(
                    Icons.Outlined.WarningAmber, Alpine.VerifySoft, Alpine.Verify,
                    S.houseRecipe,
                )
                if (drink.isLiquor) {
                    LiquorBody(drink, big, twoCol, S)
                } else {
                    val ingredients: @Composable (Modifier) -> Unit = { m ->
                        Card(m, S.ingredientsTitle) {
                            drink.ingredients.forEachIndexed { i, ing ->
                                val done = i in ticked
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .clickable { ticked = if (done) ticked - i else ticked + i }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CheckBox(done)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        ing.amount, modifier = Modifier.widthIn(min = 72.dp), fontSize = (16 * big).sp,
                                        fontWeight = FontWeight.Bold, color = if (done) Alpine.Muted else Alpine.Amber,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        ing.item, modifier = Modifier.weight(1f), fontSize = (16 * big).sp,
                                        fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
                                        color = if (done) Alpine.Muted else Alpine.Ink,
                                        textDecoration = if (done) TextDecoration.LineThrough else null,
                                    )
                                }
                            }
                        }
                    }
                    val steps: @Composable (Modifier) -> Unit = { m ->
                        Card(m, S.stepsTitle) {
                            drink.steps.forEachIndexed { i, s ->
                                val done = i in stepsDone
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .clickable { stepsDone = if (done) stepsDone - i else stepsDone + i }
                                        .padding(vertical = 7.dp),
                                ) {
                                    Box(
                                        Modifier.size(28.dp).clip(CircleShape).background(if (done) Alpine.Pine else Alpine.AmberSoft),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (done) Icon(Icons.Filled.Check, null, tint = Alpine.Card, modifier = Modifier.size(16.dp))
                                        else Text("${i + 1}", color = Alpine.Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        s, modifier = Modifier.weight(1f).padding(top = 3.dp), fontSize = (16 * big).sp,
                                        color = if (done) Alpine.Muted else Alpine.Ink, lineHeight = (22 * big).sp,
                                    )
                                }
                            }
                        }
                    }
                    if (twoCol) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ingredients(Modifier.weight(1f))
                            steps(Modifier.weight(1f))
                        }
                    } else {
                        ingredients(Modifier.fillMaxWidth())
                        steps(Modifier.fillMaxWidth())
                    }
                    if (ticked.isNotEmpty() || stepsDone.isNotEmpty()) {
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Alpine.Amber)
                                .clickable { ticked = emptySet(); stepsDone = emptySet() }.padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(S.reset, color = Alpine.Card, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
                if (drink.note.isNotBlank()) Banner(Icons.Outlined.Info, Alpine.Card, Alpine.Muted, drink.note)
                Spacer(Modifier.navigationBarsPadding().height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiquorBody(drink: Drink, big: Float, twoCol: Boolean, S: Strings) {
    val pour: @Composable (Modifier) -> Unit = { m ->
        Card(m, S.standardPour) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PourBox("1.5 oz", S.single, big)
                PourBox("3 oz", S.double, big)
            }
            Text(S.jigger, color = Alpine.Muted, fontSize = 14.sp)
        }
    }
    val serve: @Composable (Modifier) -> Unit = { m ->
        Card(m, S.howOrdered) {
            drink.serve.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Alpine.Pine2))
                    Spacer(Modifier.width(12.dp))
                    Text(s, fontSize = (16 * big).sp, color = Alpine.Ink)
                }
            }
        }
    }
    if (twoCol) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { pour(Modifier.weight(1f)); serve(Modifier.weight(1f)) }
    } else {
        pour(Modifier.fillMaxWidth()); serve(Modifier.fillMaxWidth())
    }
    if (drink.tip.isNotBlank()) Banner(Icons.Outlined.Lightbulb, Alpine.Mint, Alpine.Pine, drink.tip)
    Card(Modifier.fillMaxWidth(), S.stepsTitle) {
        drink.steps.forEachIndexed { i, s ->
            Row(Modifier.padding(vertical = 5.dp)) {
                Text("${i + 1}.", color = Alpine.Amber, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.width(26.dp))
                Text(s, fontSize = 15.sp, color = Alpine.Ink, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PourBox(amount: String, label: String, big: Float) {
    Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Alpine.AmberSoft).padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(amount, color = Alpine.Amber, fontSize = (24 * big).sp, fontWeight = FontWeight.Bold)
        Text(label, color = Alpine.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Fact(label: String, value: String) {
    if (value.isBlank()) return
    Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Alpine.Pine2).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label.uppercase(), color = Alpine.AmberSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
        Text(value, color = Alpine.Card, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Card(modifier: Modifier, title: String, content: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Alpine.Card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, color = Alpine.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun CheckBox(done: Boolean) {
    Box(
        Modifier.size(26.dp).clip(RoundedCornerShape(7.dp))
            .background(if (done) Alpine.Pine else Alpine.Card)
            .border(2.dp, if (done) Alpine.Pine else Alpine.Line, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(Icons.Filled.Check, null, tint = Alpine.Card, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Banner(icon: ImageVector, bg: Color, fg: Color, text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
