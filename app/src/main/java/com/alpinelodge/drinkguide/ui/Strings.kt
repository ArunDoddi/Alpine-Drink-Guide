package com.alpinelodge.drinkguide.ui

import androidx.compose.runtime.staticCompositionLocalOf

/** Every on-screen label in English and Spanish (Mexico). Drink names are never translated. */
class Strings(val spanish: Boolean) {
    private fun t(en: String, es: String) = if (spanish) es else en

    val barGuide = t("Bar Guide", "Guía del Bar")
    val admin = t("Admin", "Admin")
    val adminOn = t("Admin on", "Admin activo")
    val signOut = t("Sign out", "Cerrar sesión")
    fun searchHint(n: Int) = t("Search $n drinks or ingredients…", "Buscar entre $n bebidas o ingredientes…")
    val clearSearch = t("Clear search", "Borrar búsqueda")
    fun cocktails(n: Int) = t("Cocktails · $n", "Cócteles · $n")
    fun liquor(n: Int) = t("Liquor · $n", "Licores · $n")
    val all = t("All", "Todas")
    fun results(n: Int, q: String) = if (spanish) "$n resultado${if (n == 1) "" else "s"} para “$q”"
    else "$n result${if (n == 1) "" else "s"} for “$q”"
    val resultsHeader = t("Results", "Resultados")
    val noMatch = t("No drinks match.", "No hay bebidas con ese nombre.")
    val addDrink = t("Add drink", "Agregar bebida")
    val check = t("Check", "Revisar")
    val pour = t("1.5 oz pour", "medida 1.5 oz")
    val pickDrink = t("Pick a drink", "Escoge una bebida")
    val pickDrinkHelp = t(
        "Choose a drink from the list to see the glass, ingredients and steps.",
        "Escoge una bebida de la lista para ver el vaso, los ingredientes y los pasos.",
    )

    // Recipe
    val back = t("Back", "Regresar")
    val edit = t("Edit", "Editar")
    val liquorWord = t("Liquor", "Licor")
    val glass = t("Glass", "Vaso")
    val ice = t("Ice", "Hielo")
    val garnish = t("Garnish", "Decoración")
    val ingredientsTitle = t("INGREDIENTS · tap to tick off", "INGREDIENTES · toca para marcar")
    val stepsTitle = t("STEPS", "PASOS")
    val reset = t("Done — reset checklist", "Listo — borrar marcas")
    val houseRecipe = t(
        "House recipe — check with the manager or bartender the first time you make it.",
        "Receta de la casa — confírmala con el gerente o el bartender la primera vez que la prepares.",
    )
    val standardPour = t("STANDARD POUR", "MEDIDA NORMAL")
    val single = t("Single", "Sencillo")
    val double = t("Double", "Doble")
    val jigger = t("Always measure with the jigger.", "Siempre mide con el jigger (medidor).")
    val howOrdered = t("HOW GUESTS ORDER IT", "CÓMO LO PIDEN LOS CLIENTES")

    // Admin
    val adminSignIn = t("Admin sign in", "Entrar como admin")
    val cloudMissing = t(
        "Admin editing needs the cloud connection, which isn't set up in this build of the app. " +
            "Staff can still use every recipe. See the README (\"Connect to Firebase\") to turn it on.",
        "Para editar se necesita la conexión a la nube, que no está activada en esta versión de la app. " +
            "El personal puede usar todas las recetas. Ver el README (\"Connect to Firebase\").",
    )
    val adminHelp = t(
        "Use your DropLog admin email and password. Only admins can add or change drinks.",
        "Usa tu correo y contraseña de admin de DropLog. Solo los admins pueden agregar o cambiar bebidas.",
    )
    val email = t("Email", "Correo")
    val password = t("Password", "Contraseña")
    val signIn = t("Sign in", "Entrar")
    val cancel = t("Cancel", "Cancelar")
    val ok = t("OK", "OK")
    val signInFailed = t("Sign in failed.", "No se pudo entrar.")
    val editDrink = t("Edit drink", "Editar bebida")
    val savesEverywhere = t("Signed in as admin · saves to every device", "Admin · se guarda en todos los dispositivos")
    val name = t("Name", "Nombre")
    val cocktail = t("Cocktail", "Cóctel")
    val liquorPour = t("Liquor (pour)", "Licor (servir)")
    val english = t("English", "Inglés")
    val spanishTab = t("Español", "Español")
    val spanishHelp = t(
        "Spanish text for servers. Leave a field empty to show the English one.",
        "Texto en español para los meseros. Si un campo queda vacío se muestra el de inglés.",
    )
    val category = t("Category", "Categoría")
    val aka = t("Also known as", "También conocido como")
    val type = t("Type (shot, highball…)", "Tipo (shot, vaso alto…)")
    val iceField = t("Ice", "Hielo")
    val ingredientsField = t("Ingredients — one per line: amount | item", "Ingredientes — uno por línea: cantidad | ingrediente")
    val serveField = t("How guests order it — one per line", "Cómo lo piden — uno por línea")
    val tip = t("Tip", "Consejo")
    val stepsField = t("Steps — one per line", "Pasos — uno por línea")
    val note = t("Note (optional)", "Nota (opcional)")
    val needsCheck = t("Recipe needs manager check", "La receta necesita revisión del gerente")
    val delete = t("Delete", "Borrar")
    val save = t("Save", "Guardar")
    val saving = t("Saving…", "Guardando…")
    val couldNotSave = t("Could not save.", "No se pudo guardar.")
    val couldNotDelete = t("Could not delete.", "No se pudo borrar.")
    fun deleteTitle(n: String) = t("Delete $n?", "¿Borrar $n?")
    val deleteBody = t("It will disappear from the guide on every device.", "Desaparecerá de la guía en todos los dispositivos.")
    val keep = t("Keep", "Conservar")
}

val LocalStrings = staticCompositionLocalOf { Strings(false) }
