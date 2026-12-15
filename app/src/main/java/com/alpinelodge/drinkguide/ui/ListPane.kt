package com.alpinelodge.drinkguide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alpinelodge.drinkguide.Drink
import com.alpinelodge.drinkguide.DrinkStore

data class ListState(
    val drinks: List<Drink>,
    val section: String,
    val category: String?,
    val query: String,
    val selectedId: String?,
    val admin: String?,
    val cloudEnabled: Boolean,
    val sync: DrinkStore.SyncStatus,
)

class ListActions(
    val onSection: (String) -> Unit,
    val onCategory: (String?) -> Unit,
    val onQuery: (String) -> Unit,
    val onSelect: (String) -> Unit,
    val onAdmin: () -> Unit,
    val onSignOut: () -> Unit,
    val onAdd: () -> Unit,
    val onLanguage: (Boolean) -> Unit,
)

@Composable
fun DrinkListPane(state: ListState, actions: ListActions, wide: Boolean) {
    val S = LocalStrings.current
    val q = state.query.trim().lowercase()
    val inSection = state.drinks.filter { it.section == state.section }
    val categories = inSection.map { it.category }.distinct()
    // Searching looks across both tabs so a server can type any drink name.
    val visible = if (q.isNotEmpty()) searchDrinks(state.drinks, q)
    else inSection.filter { state.category == null || it.category == state.category }
    // Search results are one ranked list (best name match first); browsing is grouped by category.
    val groups = if (q.isNotEmpty()) mapOf(S.resultsHeader to visible) else visible.groupBy { it.category }
    val cocktails = state.drinks.count { it.section == Drink.SECTION_COCKTAIL }
    val liquor = state.drinks.count { it.section == Drink.SECTION_LIQUOR }
    val listState = rememberLazyListState()
    LaunchedEffect(state.section, state.category, q) { listState.scrollToItem(0) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header(state, actions, total = state.drinks.size, cocktails = cocktails, liquor = liquor)
            if (q.isEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { Chip(S.all, state.category == null) { actions.onCategory(null) } }
                    items(categories) { c -> Chip(c, state.category == c) { actions.onCategory(c) } }
                }
            } else {
                Text(
                    S.results(visible.size, state.query.trim()),
                    color = Alpine.Muted, fontSize = 14.sp, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp),
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                groups.forEach { (cat, list) ->
                    item(key = "h-$cat") {
                        Text(
                            cat.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Alpine.Muted,
                            letterSpacing = 0.8.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        )
                    }
                    items(list, key = { it.id }) { d ->
                        DrinkRow(d, S, selected = wide && d.id == state.selectedId) { actions.onSelect(d.id) }
                    }
                }
                if (visible.isEmpty()) item {
                    Text(S.noMatch, color = Alpine.Muted, fontSize = 16.sp, modifier = Modifier.padding(24.dp))
                }
                item { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
        if (state.admin != null) {
            ExtendedFloatingActionButton(
                onClick = actions.onAdd,
                containerColor = Alpine.Amber, contentColor = Alpine.Card,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(S.addDrink, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp),
            )
        }
    }
}

@Composable
private fun Header(state: ListState, actions: ListActions, total: Int, cocktails: Int, liquor: Int) {
    val S = LocalStrings.current
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Alpine.Pine)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ALPINE LODGE", color = Alpine.AmberSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                Text(S.barGuide, color = Alpine.Card, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            LanguageSwitch(S.spanish, actions.onLanguage)
            Spacer(Modifier.width(8.dp))
            AdminButton(state, actions)
        }
        SearchBox(state.query, S.searchHint(total), S.clearSearch, actions.onQuery)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Alpine.Pine2).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Segment(S.cocktails(cocktails), state.section == Drink.SECTION_COCKTAIL && state.query.isBlank(), Modifier.weight(1f)) {
                actions.onQuery(""); actions.onSection(Drink.SECTION_COCKTAIL)
            }
            Segment(S.liquor(liquor), state.section == Drink.SECTION_LIQUOR && state.query.isBlank(), Modifier.weight(1f)) {
                actions.onQuery(""); actions.onSection(Drink.SECTION_LIQUOR)
            }
        }
    }
}

@Composable
private fun AdminButton(state: ListState, actions: ListActions) {
    val S = LocalStrings.current
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(18.dp))
                .background(if (state.admin != null) Alpine.Amber else Alpine.Pine2)
                .clickable { if (state.admin != null) menu = true else actions.onAdmin() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (state.admin != null) Icons.Outlined.LockOpen else Icons.Outlined.Lock, null,
                tint = Alpine.Card, modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (state.admin != null) S.adminOn else S.admin, color = Alpine.Card, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text(state.admin ?: "", color = Alpine.Muted, fontSize = 13.sp) }, onClick = {}, enabled = false)
            DropdownMenuItem(text = { Text(S.signOut) }, onClick = { menu = false; actions.onSignOut() })
        }
    }
}

@Composable
private fun SearchBox(query: String, hint: String, clearLabel: String, onQuery: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Alpine.Card).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, null, tint = Alpine.Muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Alpine.Muted, fontSize = 16.sp)
            BasicTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                textStyle = TextStyle(fontSize = 16.sp, color = Alpine.Ink),
                cursorBrush = SolidColor(Alpine.Pine),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(Icons.Filled.Close, clearLabel, tint = Alpine.Muted, modifier = Modifier.size(20.dp).clickable { onQuery("") })
        }
    }
}

@Composable
private fun Segment(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(10.dp)).background(if (on) Alpine.Card else Alpine.Pine2)
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (on) Alpine.Pine else Alpine.Card, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(20.dp))
            .background(if (on) Alpine.Pine else Alpine.Card)
            .border(1.dp, if (on) Alpine.Pine else Alpine.Line, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(label, color = if (on) Alpine.Card else Alpine.Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DrinkRow(d: Drink, S: Strings, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (selected) Alpine.Mint else Alpine.Card)
            .border(2.dp, if (selected) Alpine.Pine2 else Alpine.Card, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(if (selected) Alpine.Card else Alpine.Mint),
            contentAlignment = Alignment.Center,
        ) {
            Text(d.name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•", color = Alpine.Pine, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(d.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Alpine.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            val sub = if (d.isLiquor) listOf(d.aka.ifBlank { d.category }, S.pour)
            else listOf(d.kind, d.glass)
            Text(sub.filter { it.isNotBlank() }.joinToString(" · "), fontSize = 14.sp, color = Alpine.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (d.verify) {
            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Alpine.VerifySoft).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text(S.check, color = Alpine.Verify, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Alpine.Muted)
    }
}

/** Drinks matching every word of [q], best matches first: name starts with it, then name contains it, then the rest. */
fun searchDrinks(all: List<Drink>, q: String): List<Drink> {
    val query = q.trim().lowercase()
    val words = query.split(' ').filter { it.isNotBlank() }
    return all.filter { d -> words.all { it in d.searchText } }
        .sortedWith(compareBy<Drink>({ d ->
            val n = d.name.lowercase()
            when {
                n.startsWith(query) -> 0
                n.contains(query) -> 1
                words.all { it in n } -> 2
                else -> 3
            }
        }, { it.name.length }))
}

/** EN | ES pill in the header. */
@Composable
private fun LanguageSwitch(spanish: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Alpine.Pine2).padding(3.dp)) {
        for ((label, es) in listOf("EN" to false, "ES" to true)) {
            val on = spanish == es
            Box(
                Modifier.clip(RoundedCornerShape(15.dp)).background(if (on) Alpine.Card else Alpine.Pine2)
                    .clickable { onChange(es) }.padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
                Text(label, color = if (on) Alpine.Pine else Alpine.Card, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
