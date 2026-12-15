package com.alpinelodge.drinkguide

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.alpinelodge.drinkguide.ui.AlpineTheme
import com.alpinelodge.drinkguide.ui.DrinkGuideApp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Drives the real app UI the way a server would, on a tablet and on a phone, and saves screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class GuideUiBase(private val device: String) {
    @get:Rule val rule = createComposeRule()

    protected lateinit var store: DrinkStore

    @Before fun launch() {
        store = DrinkStore(RuntimeEnvironment.getApplication())
        store.start()
        rule.setContent { AlpineTheme { DrinkGuideApp(store) } }
    }

    protected fun shot(name: String) = rule.onRoot().captureRoboImage("../screenshots/$device-$name.png")

    protected fun search(text: String) {
        rule.onNode(hasSetTextAction()).performTextClearance()
        rule.onNode(hasSetTextAction()).performTextInput(text)
        rule.waitForIdle()
    }

    protected fun noPrices() = rule.onAllNodes(hasText("$", substring = true)).assertCountEquals(0)
}

@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-xhdpi")
class TabletGuideTest : GuideUiBase("tablet") {
    @Test fun serverMakesDrinksOnTablet() {
        rule.onNodeWithText("Bar Guide").assertExists()
        rule.onNodeWithText("Pick a drink").assertExists()
        rule.onNodeWithText("Cocktails · 94").assertExists()
        noPrices()
        shot("1-home")

        search("mule")
        rule.onNodeWithText("Moscow Mule").performClick()
        rule.onNodeWithText("Copper mug").assertExists()
        rule.onNodeWithText("Ginger beer").assertExists()
        rule.onNodeWithText("Lime juice").performClick() // tick an ingredient
        rule.onNodeWithText("Done — reset checklist").assertExists()
        noPrices()
        shot("2-recipe")

        search("blue b")
        rule.onNodeWithText("Blue B's").performClick()
        rule.onNodeWithText("House recipe", substring = true).assertExists()
        shot("3-house-recipe")

        search("")
        rule.onNodeWithText("Liquor · 53").performClick()
        rule.onNodeWithText("Tequila").performClick()
        rule.onNodeWithText("Don Julio Anejo").performClick()
        rule.onNodeWithText("STANDARD POUR").assertExists()
        rule.onNodeWithText("Aged: serve neat", substring = true).assertExists()
        noPrices()
        shot("4-liquor")

        rule.onNodeWithText("Admin").performClick()
        rule.onNodeWithText("Admin sign in").assertExists()
        shot("5-admin")
        rule.onNodeWithText(
            if (store.cloudEnabled) "Cancel" else "OK"
        ).performClick()

        // Servers switch to Spanish: labels and recipes change, drink names stay the same.
        rule.onNodeWithText("ES").performClick()
        rule.onNodeWithText("Guía del Bar").assertExists()
        rule.onNodeWithText("Licores · 53").assertExists()
        search("mule")
        rule.onNodeWithText("Moscow Mule").performClick()
        rule.onNodeWithText("Taza de cobre").assertExists()
        rule.onNodeWithText("Completa con ginger beer.").assertExists()
        rule.onNodeWithText("INGREDIENTES · toca para marcar").assertExists()
        shot("6-espanol-recipe")
        search("")
        rule.onNodeWithText("Licores · 53").performClick()
        rule.onNodeWithText("Tequila").performClick()
        rule.onNodeWithText("Don Julio Anejo").performClick()
        rule.onNodeWithText("MEDIDA NORMAL").assertExists()
        shot("7-espanol-liquor")
        rule.onNodeWithText("EN").performClick()
        rule.onNodeWithText("Bar Guide").assertExists()
    }
}

@Config(sdk = [35], qualifiers = "w800dp-h1280dp-port-xhdpi")
class TabletPortraitGuideTest : GuideUiBase("tablet-portrait") {
    @Test fun twoPanesInPortrait() {
        search("margarita house")
        rule.onNodeWithText("Margarita House 20oz").performClick()
        rule.onNodeWithText("Salt rim, lime wheel").assertExists()
        rule.onNodeWithText("Bar Guide").assertExists() // list still visible beside the recipe
        shot("1-recipe")
    }
}

@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-xxhdpi")
class PhoneGuideTest : GuideUiBase("phone") {
    @Test fun serverMakesDrinksOnPhone() {
        rule.onNodeWithText("Margaritas").assertExists()
        shot("1-home")
        search("long island tea")
        rule.onNodeWithText("Long Island Tea").performClick()
        rule.onNodeWithText("Bar Guide").assertDoesNotExist() // recipe takes the full screen
        rule.onAllNodesWithText("Lemon wedge").assertCountEquals(1)
        noPrices()
        shot("2-recipe")
        rule.onNodeWithText("Long Islands").performClick() // back button shows the category
        rule.onNodeWithText("Bar Guide").assertExists()

        rule.onNodeWithText("ES").performClick()
        search("margarita house")
        rule.onNodeWithText("Margarita House 20oz").performClick()
        rule.onNodeWithText("Escarcha la copa de 20 oz con limón y sal.").assertExists()
        shot("3-espanol-recipe")
    }
}
