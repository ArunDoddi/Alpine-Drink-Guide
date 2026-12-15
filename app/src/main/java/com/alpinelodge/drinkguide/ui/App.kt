package com.alpinelodge.drinkguide.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alpinelodge.drinkguide.Drink
import com.alpinelodge.drinkguide.DrinkStore

/** Width at which the guide switches to the tablet list + recipe layout. */
private val TwoPaneWidth = 700.dp

@Composable
fun DrinkGuideApp(store: DrinkStore) {
    val drinks by store.drinks.collectAsState()
    val admin by store.admin.collectAsState()
    val sync by store.syncStatus.collectAsState()
    val spanish by store.spanish.collectAsState()
    // What servers see: the drinks in the chosen language (the editor always gets the raw drink).
    val shown = remember(drinks, spanish) { drinks.map { it.inLanguage(spanish) } }

    var section by rememberSaveable { mutableStateOf(Drink.SECTION_COCKTAIL) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    // null = not editing, "" = adding a new drink, otherwise the id being edited.
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var showLogin by remember { mutableStateOf(false) }

    val selected = selectedId?.let { id -> shown.firstOrNull { it.id == id } }
    val editing = editingId?.let { id -> if (id.isEmpty()) null else drinks.firstOrNull { it.id == id } }

    val listState = ListState(
        drinks = shown, section = section, category = category, query = query, selectedId = selectedId,
        admin = admin, cloudEnabled = store.cloudEnabled, sync = sync,
    )
    val listActions = ListActions(
        onSection = { section = it; category = null },
        onCategory = { category = it },
        onQuery = { query = it },
        onSelect = { selectedId = it; editingId = null },
        onAdmin = { showLogin = true },
        onSignOut = { store.signOut(); editingId = null },
        onAdd = { editingId = "" },
        onLanguage = { store.setSpanish(it); category = null },
    )

    BackHandler(enabled = editingId != null) { editingId = null }
    BackHandler(enabled = editingId == null && selectedId != null) { selectedId = null }

    CompositionLocalProvider(LocalStrings provides Strings(spanish)) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Alpine.Snow)) {
        val wide = maxWidth >= TwoPaneWidth
        val listWidth = (maxWidth * 0.4f).coerceIn(340.dp, 460.dp)
        val editor: @Composable () -> Unit = {
            EditDrinkScreen(
                original = editing,
                defaultSection = section,
                categories = drinks.map { it.category }.distinct(),
                spanishCategories = drinks.mapNotNull { it.es?.category }.distinct(),
                wide = wide,
                onCancel = { editingId = null },
                onSave = { d ->
                    val saved = store.save(d)
                    editingId = null
                    selectedId = saved.id
                    section = saved.section
                },
                onDelete = { id ->
                    store.delete(id)
                    editingId = null
                    if (selectedId == id) selectedId = null
                },
            )
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(listWidth).fillMaxHeight()) {
                    DrinkListPane(listState, listActions, wide = true)
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        editingId != null -> editor()
                        selected != null -> DrinkDetailPane(
                            drink = selected, wide = true, showBack = false, admin = admin != null,
                            onBack = { selectedId = null }, onEdit = { editingId = selected.id },
                        )
                        else -> EmptyDetail()
                    }
                }
            }
        } else {
            when {
                editingId != null -> editor()
                selected != null -> DrinkDetailPane(
                    drink = selected, wide = false, showBack = true, admin = admin != null,
                    onBack = { selectedId = null }, onEdit = { editingId = selected.id },
                )
                else -> DrinkListPane(listState, listActions, wide = false)
            }
        }
    }


    if (showLogin) {
        AdminLoginDialog(
            cloudEnabled = store.cloudEnabled,
            onDismiss = { showLogin = false },
            onSignIn = { email, password ->
                store.signIn(email, password)
                showLogin = false
            },
        )
    }
    }
}

@Composable
private fun EmptyDetail() {
    val S = LocalStrings.current
    Column(
        Modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Icon(Icons.Outlined.LocalBar, contentDescription = null, tint = Alpine.Line, modifier = Modifier.height(96.dp).width(96.dp))
        Spacer(Modifier.height(16.dp))
        Text(S.pickDrink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = Alpine.Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            S.pickDrinkHelp,
            fontSize = 16.sp, color = Alpine.Muted, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 360.dp),
        )
    }
}
