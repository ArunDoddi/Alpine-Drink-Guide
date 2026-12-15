package com.alpinelodge.drinkguide

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class MenuDataTest {
    private val json = RuntimeEnvironment.getApplication().assets.open("menu.json").bufferedReader().use { it.readText() }
    private val menu = Drink.parseMenu(json)

    @Test fun `whole liquor and cocktail menu is bundled`() {
        assertEquals(53, menu.count { it.isLiquor })
        assertEquals(94, menu.count { !it.isLiquor })
        assertEquals(menu.size, menu.map { it.id }.toSet().size)
    }

    @Test fun `every drink can be made from the guide`() {
        menu.forEach { d ->
            assertTrue("${d.name} has no ingredients", d.ingredients.isNotEmpty())
            assertTrue("${d.name} has no steps", d.steps.isNotEmpty())
            if (!d.isLiquor) assertTrue("${d.name} has no glass", d.glass.isNotBlank())
        }
    }

    @Test fun `guide carries no prices`() {
        val items = JSONObject(json).getJSONArray("items")
        for (i in 0 until items.length()) assertFalse(items.getJSONObject(i).has("price"))
        assertFalse(Regex("\\$\\s?\\d|\\d+\\.99").containsMatchIn(json))
    }

    @Test fun `cloud edits replace, hide and add drinks`() {
        val base = menu.take(3)
        val edited = base[0].copy(name = "Edited")
        val hidden = base[1].copy(deleted = true)
        val added = Drink(id = "custom-1", name = "New one", section = Drink.SECTION_COCKTAIL, category = "Shots")
        val merged = mergeMenu(base, mapOf(edited.id to edited, hidden.id to hidden, added.id to added))
        assertEquals(listOf("Edited", base[2].name, "New one"), merged.map { it.name })
    }

    @Test fun `ingredient editor lines round trip`() {
        val list = listOf(Ingredient("1.5 oz", "Vodka"), Ingredient("Top", "Sprite"), Ingredient("", "Ice"))
        assertEquals(list, parseIngredientLines(ingredientLines(list)))
        assertEquals(listOf("a", "b"), parseLines(" a \n\n b "))
    }

    @Test fun `drink survives a Firestore round trip`() {
        val d = menu.first { it.name == "Moscow Mule" }
        assertEquals(d, Drink.fromMap(d.id, d.toMap()))
    }

    @Test fun `search puts the best name match first`() {
        assertEquals("Blue B's", com.alpinelodge.drinkguide.ui.searchDrinks(menu, "blue b").first().name)
        assertEquals("Moscow Mule", com.alpinelodge.drinkguide.ui.searchDrinks(menu, "moscow").first().name)
        val tito = com.alpinelodge.drinkguide.ui.searchDrinks(menu, "tito")
        assertEquals("Titos", tito.first().name)
        assertTrue(tito.size > 3) // also finds cocktails made with Tito's
    }

    @Test fun `every drink has Spanish text for servers`() {
        menu.forEach { d ->
            val es = d.es ?: error("${d.name} has no Spanish")
            assertEquals(d.name, d.inLanguage(true).name) // names stay as on the menu
            assertEquals(d.ingredients.size, es.ingredients.size)
            assertEquals(d.steps.size, es.steps.size)
            if (!d.isLiquor) es.steps.forEach { assertFalse("untranslated step in ${d.name}: $it", it in d.steps && it.length > 12) }
        }
        val mule = menu.first { it.name == "Moscow Mule" }.inLanguage(true)
        assertEquals("Taza de cobre", mule.glass)
        assertEquals("Completa con ginger beer.", mule.steps[2])
    }
}
