package com.alpinelodge.drinkguide

import android.graphics.Bitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * End-to-end test of the installed app on a real device or emulator (phone or tablet):
 * launches MainActivity, finds drinks like a server would, ticks the checklist, opens the
 * liquor pour guide and the admin sign-in. Screenshots go to the app's external files dir
 * (tools/vm-e2e.sh pulls them).
 *
 * If ADMIN_EMAIL / ADMIN_PASSWORD instrumentation args are given and the build has the
 * Firebase config, it also signs in as admin, adds a test drink, checks it appears, and
 * deletes it again.
 */
@RunWith(AndroidJUnit4::class)
class DeviceEndToEndTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val args = InstrumentationRegistry.getArguments()
    private val wide get() = rule.activity.resources.configuration.screenWidthDp >= 700

    private fun shot(name: String) {
        val dir = File(rule.activity.getExternalFilesDir(null), "e2e").apply { mkdirs() }
        val tag = if (wide) "tablet" else "phone"
        File(dir, "$tag-$name.png").outputStream().use {
            // Whole screen as the user sees it, dialogs included (a dialog is a second compose root).
            rule.waitForIdle()
            InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun search(text: String) {
        rule.onNode(hasSetTextAction()).performTextClearance()
        if (text.isNotEmpty()) rule.onNode(hasSetTextAction()).performTextInput(text)
        // Hide the keyboard directly; Espresso.closeSoftKeyboard() can time out waiting for window focus.
        rule.runOnUiThread {
            val imm = rule.activity.getSystemService(android.view.inputmethod.InputMethodManager::class.java)
            imm.hideSoftInputFromWindow(rule.activity.window.decorView.windowToken, 0)
        }
        rule.waitForIdle()
    }

    private fun backToList() {
        if (!wide) rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test fun serverFlow() {
        rule.onNodeWithText("Bar Guide").assertExists()
        rule.onNodeWithText("Cocktails · 94").assertExists()
        rule.onAllNodes(hasText("$", substring = true)).assertCountEquals(0)
        shot("1-home")

        search("mule")
        rule.onNodeWithText("Moscow Mule").performClick()
        rule.onNodeWithText("Copper mug").assertExists()
        rule.onNodeWithText("Lime juice").performClick()
        rule.onNodeWithText("Done — reset checklist").assertExists()
        shot("2-recipe")
        rule.onNodeWithText("Done — reset checklist").performClick()
        rule.onNodeWithText("Done — reset checklist").assertDoesNotExist()
        backToList()

        search("")
        rule.onNodeWithText("Liquor · 53").performClick()
        rule.onNodeWithText("Tequila").performClick()
        rule.onNodeWithText("Don Julio Anejo").performClick()
        rule.onNodeWithText("STANDARD POUR").assertExists()
        shot("3-liquor")
        backToList()

        rule.onNodeWithText("Admin").performClick()
        rule.onNodeWithText("Admin sign in").assertExists()
        shot("4-admin")
        // The dialog closes with "Cancel" when the build has the cloud config, "OK" when not.
        val cloud = (rule.activity.application as DrinkGuideApplication).store.cloudEnabled
        if (cloud) rule.onNodeWithText("Email").assertExists()
        rule.onNodeWithText(if (cloud) "Cancel" else "OK").performClick()

        // Servers switch to Spanish: labels and recipes change, drink names stay the same.
        rule.onNodeWithText("ES").performClick()
        try {
            rule.onNodeWithText("Guía del Bar").assertExists()
            rule.onNodeWithText("Licores · 53").assertExists()
            search("mule")
            rule.onNodeWithText("Moscow Mule").performClick()
            rule.onNodeWithText("Taza de cobre").assertExists()
            rule.onNodeWithText("Completa con ginger beer.").assertExists()
            shot("5-espanol-recipe")
            backToList()
            search("")
            rule.onNodeWithText("Licores · 53").performClick()
            rule.onNodeWithText("Tequila").performClick()
            rule.onNodeWithText("Don Julio Anejo").performClick()
            rule.onNodeWithText("MEDIDA NORMAL").assertExists()
            shot("6-espanol-liquor")
            backToList()
        } finally {
            // The language choice is saved; leave the device in English for the next run.
            rule.runOnIdle { (rule.activity.application as DrinkGuideApplication).store.setSpanish(false) }
        }
    }

    @Test fun adminAddsAndDeletesADrink() {
        val email = args.getString("ADMIN_EMAIL") ?: return
        val password = args.getString("ADMIN_PASSWORD") ?: return
        val store = (rule.activity.application as DrinkGuideApplication).store
        if (!store.cloudEnabled) return
        val name = "E2E Test Drink ${System.currentTimeMillis() % 100000}"

        rule.onNodeWithText("Admin").performClick()
        rule.onNodeWithText("Email").performTextInput(email)
        rule.onNodeWithText("Password").performTextInput(password)
        rule.onNodeWithText("Sign in").performClick()
        rule.waitUntil(15_000) { store.admin.value != null }

        rule.onNodeWithText("Add drink").performClick()
        rule.onNodeWithText("Name").performTextInput(name)
        rule.onNodeWithText("Category").performTextInput("Test")
        rule.onNodeWithText("Steps — one per line").performTextInput("Pour it.")
        rule.onNodeWithText("Save").performClick()
        rule.waitUntil(15_000) { store.drinks.value.any { it.name == name } }
        rule.onNodeWithText("Pour it.").assertExists()
        shot("5-admin-added")

        rule.onNodeWithText("Edit").performClick()
        rule.onNodeWithText("Delete").performClick()
        rule.onAllNodes(hasText("Delete")).onLast().performClick()
        rule.waitUntil(15_000) { store.drinks.value.none { it.name == name } }
        store.signOut()
    }
}
