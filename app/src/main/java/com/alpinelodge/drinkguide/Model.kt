package com.alpinelodge.drinkguide

import org.json.JSONArray
import org.json.JSONObject

data class Ingredient(val amount: String, val item: String)

/** One drink or one bottle on the guide. `section` is "cocktail" or "liquor". */
data class Drink(
    val id: String,
    val name: String,
    val section: String,
    val category: String,
    val kind: String = "",
    val aka: String = "",
    val glass: String = "",
    val ice: String = "",
    val garnish: String = "",
    val ingredients: List<Ingredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val serve: List<String> = emptyList(),
    val tip: String = "",
    val note: String = "",
    val verify: Boolean = false,
    val deleted: Boolean = false,
    /** Spanish text (same fields; name is never translated). Blank fields fall back to English. */
    val es: Drink? = null,
) {
    /** This drink as servers see it in the chosen language. */
    fun inLanguage(spanish: Boolean): Drink {
        val t = es ?: return this
        if (!spanish) return this
        fun pick(a: String, b: String) = a.ifBlank { b }
        return copy(
            category = pick(t.category, category), kind = pick(t.kind, kind), aka = pick(t.aka, aka),
            glass = pick(t.glass, glass), ice = pick(t.ice, ice), garnish = pick(t.garnish, garnish),
            ingredients = t.ingredients.ifEmpty { ingredients }, steps = t.steps.ifEmpty { steps },
            serve = t.serve.ifEmpty { serve }, tip = pick(t.tip, tip), note = pick(t.note, note),
        )
    }

    val isLiquor get() = section == SECTION_LIQUOR

    /** Lower-case text the search box matches against. */
    val searchText: String by lazy {
        buildString {
            append(name).append(' ').append(aka).append(' ').append(category).append(' ').append(kind).append(' ')
            ingredients.forEach { append(it.item).append(' ') }
            es?.let { t -> append(t.category).append(' '); t.ingredients.forEach { append(it.item).append(' ') } }
        }.lowercase()
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "name" to name, "section" to section, "category" to category, "kind" to kind, "aka" to aka,
        "glass" to glass, "ice" to ice, "garnish" to garnish,
        "ingredients" to ingredients.map { mapOf("amount" to it.amount, "item" to it.item) },
        "steps" to steps, "serve" to serve, "tip" to tip, "note" to note,
        "verify" to verify, "deleted" to deleted,
        "es" to es?.let { t ->
            mapOf(
                "category" to t.category, "kind" to t.kind, "aka" to t.aka, "glass" to t.glass, "ice" to t.ice,
                "garnish" to t.garnish, "ingredients" to t.ingredients.map { mapOf("amount" to it.amount, "item" to it.item) },
                "steps" to t.steps, "serve" to t.serve, "tip" to t.tip, "note" to t.note,
            )
        },
    )

    companion object {
        const val SECTION_COCKTAIL = "cocktail"
        const val SECTION_LIQUOR = "liquor"

        fun fromJson(o: JSONObject): Drink = Drink(
            id = o.getString("id"),
            name = o.getString("name"),
            section = o.optString("section", SECTION_COCKTAIL),
            category = o.optString("category", "Other"),
            kind = o.optString("kind"),
            aka = o.optString("aka"),
            glass = o.optString("glass"),
            ice = o.optString("ice"),
            garnish = o.optString("garnish"),
            ingredients = o.optJSONArray("ingredients").objects().map {
                Ingredient(it.optString("amount"), it.optString("item"))
            },
            steps = o.optJSONArray("steps").strings(),
            serve = o.optJSONArray("serve").strings(),
            tip = o.optString("tip"),
            note = o.optString("note"),
            verify = o.optBoolean("verify"),
            deleted = o.optBoolean("deleted"),
            es = o.optJSONObject("es")?.let { t ->
                fromJson(t.put("id", o.getString("id")).put("name", o.getString("name")).put("section", o.optString("section")))
            },
        )

        /** Builds a drink from a Firestore document's fields. Unknown or missing fields fall back to defaults. */
        @Suppress("UNCHECKED_CAST")
        fun fromMap(id: String, m: Map<String, Any?>): Drink = Drink(
            id = id,
            name = m["name"] as? String ?: "",
            section = m["section"] as? String ?: SECTION_COCKTAIL,
            category = m["category"] as? String ?: "Other",
            kind = m["kind"] as? String ?: "",
            aka = m["aka"] as? String ?: "",
            glass = m["glass"] as? String ?: "",
            ice = m["ice"] as? String ?: "",
            garnish = m["garnish"] as? String ?: "",
            ingredients = (m["ingredients"] as? List<*>).orEmpty().mapNotNull { row ->
                (row as? Map<String, Any?>)?.let { Ingredient(it["amount"] as? String ?: "", it["item"] as? String ?: "") }
            },
            steps = (m["steps"] as? List<*>).orEmpty().mapNotNull { it as? String },
            serve = (m["serve"] as? List<*>).orEmpty().mapNotNull { it as? String },
            tip = m["tip"] as? String ?: "",
            note = m["note"] as? String ?: "",
            verify = m["verify"] as? Boolean ?: false,
            deleted = m["deleted"] as? Boolean ?: false,
            es = (m["es"] as? Map<String, Any?>)?.let { t -> fromMap(id, t + mapOf("name" to m["name"], "section" to m["section"])) },
        )

        fun parseMenu(json: String): List<Drink> =
            JSONObject(json).getJSONArray("items").objects().map(::fromJson)
    }
}

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }

/** Applies cloud edits on top of the bundled menu: same id replaces, `deleted` hides, new ids are added. */
fun mergeMenu(base: List<Drink>, cloud: Map<String, Drink>): List<Drink> {
    val merged = LinkedHashMap<String, Drink>()
    base.forEach { merged[it.id] = it }
    cloud.forEach { (id, d) -> merged[id] = d }
    return merged.values.filter { !it.deleted && it.name.isNotBlank() }
}

/** Ingredient editor format: one "amount | item" per line. */
fun parseIngredientLines(text: String): List<Ingredient> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
    val bar = line.indexOf('|')
    if (bar >= 0) Ingredient(line.substring(0, bar).trim(), line.substring(bar + 1).trim()) else Ingredient("", line)
}

fun ingredientLines(list: List<Ingredient>): String =
    list.joinToString("\n") { if (it.amount.isBlank()) it.item else "${it.amount} | ${it.item}" }

fun parseLines(text: String): List<String> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
