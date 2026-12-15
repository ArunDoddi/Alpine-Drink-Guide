#!/usr/bin/env python3
"""Generates app/src/main/assets/menu.json from the Alpine Lodge liquor menu.

Drink names come from the Liquor and Cocktails sheets of Alpine_Lodge_Menu.xlsx
(Toast export, Nov 4 2026). Recipes are standard bar specs written for this guide;
drinks marked verify=True are house drinks whose spec is a best guess and must be
confirmed by the bar manager (managers can edit any recipe inside the app).

Menu prices are kept in the tables below only to match the Toast items; they are
not written to the app (it is a how-to guide for servers, not a price list).

Run:  python3 tools/build_menu.py
"""
import json
import pathlib
import re
import sys

OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/menu.json"

# Well (house) brands, taken from the cheapest bottle in each Liquor section.
WELL = {
    "vodka": "Well vodka (McCormick)",
    "gin": "Well gin",
    "rum": "Well rum (Castillo)",
    "tequila": "Well tequila (Juarez)",
    "whiskey": "Well whiskey (Bullet)",
}

# --------------------------------------------------------------------------- liquor
LIQUOR = {
    "Vodka": [("McCormick", 5.99, "Well vodka"), ("Titos", 7.99, "Tito's Handmade"),
              ("Stoli Cucumber", 7.99, ""), ("Grey Goose", 8.99, "")],
    "Gin": [("Well Gin", 5.99, ""), ("Tangueray", 7.99, "Tanqueray"),
            ("Bombay Sapphire", 8.99, "")],
    "Rum": [("Castillo", 5.99, "Well rum"), ("Captain Morgan", 6.99, "Spiced rum"),
            ("Bacardi", 7.99, ""), ("Don Q", 6.99, ""), ("Malibu", 7.99, "Coconut rum")],
    "Tequila": [("Juarez", 5.99, "Well tequila"), ("Patron", 8.99, "Patrón Silver"),
                ("Don Julio", 9.99, "Blanco"), ("Don Julio Anejo", 11.99, "Añejo"),
                ("Casamigos", 9.99, ""), ("TDLG", 13.99, "Tequila de los Gallardo"),
                ("TDLG Anejo", 14.99, "Añejo")],
    "Whiskey & Bourbon": [("Bullet", 5.99, "Bulleit"), ("Crown Royal", 6.99, ""),
                          ("Crown Royal Apple", 7.99, ""), ("Jack Daniels", 6.99, "Jack Daniel's"),
                          ("Jim Beam", 5.99, ""), ("Makers Mark", 8.99, "Maker's Mark"),
                          ("Seagrams 7", 4.99, "Seagram's 7"), ("Southern Comfort", 5.99, ""),
                          ("Wild Turkey", 5.99, ""), ("Buffalo Trace", 7.99, ""),
                          ("Woodford", 13.99, "Woodford Reserve"), ("Buchanan's", 9.99, "Blended Scotch")],
    "Scotch & Irish": [("Glenlivet 12 yr.", 9.99, "Single malt"), ("Glenlivet 18 yr.", 13.99, "Single malt"),
                       ("Jameson", 7.99, "Irish whiskey"), ("Jameson Orange", 7.99, "Irish whiskey"),
                       ("Johnny Walker Black", 8.99, "Johnnie Walker Black Label"),
                       ("Johnny Walker Red Label", 9.99, "Johnnie Walker Red Label")],
    "Liqueurs & Cordials": [("Amaretto", 5.99, ""), ("Apple Pucker", 4.99, "Sour apple schnapps"),
                            ("Baileys", 6.99, "Irish cream"), ("Compari", 6.99, "Campari"),
                            ("Fireball", 5.99, "Cinnamon whisky"), ("Hennesey VSPO", 9.99, "Hennessy VSOP cognac"),
                            ("Jagger", 8.99, "Jägermeister"), ("Kahlua", 6.99, "Coffee liqueur"),
                            ("Peach Schnaps", 4.99, "Peach schnapps"), ("Rumplemintz", 7.99, "Rumple Minze"),
                            ("Watermelon Pucker", 4.99, ""), ("Strawberry Pucker", 4.99, ""),
                            ("Blue Curacao", 4.99, "Blue curaçao"), ("Melon Liquor", 4.99, "Melon liqueur"),
                            ("Tripple Sec", 4.99, "Triple sec"), ("Rumchata", 7.99, "Cream liqueur")],
}

# Ways a guest usually orders each kind of spirit.
SERVE = {
    "Vodka": ["Neat or chilled shot", "On the rocks", "With a mixer: soda, tonic, cranberry, OJ, Sprite"],
    "Gin": ["On the rocks", "Gin & tonic: top with tonic, lime wedge", "Martini: ask how they like it"],
    "Rum": ["On the rocks", "With Coke + lime wedge", "With pineapple or OJ"],
    "Tequila": ["Shot with lime wedge and salt", "Neat (sipping)", "On the rocks with lime"],
    "Whiskey & Bourbon": ["Neat", "On the rocks", "With water, Coke or ginger ale"],
    "Scotch & Irish": ["Neat", "On the rocks", "With a splash of water"],
    "Liqueurs & Cordials": ["Chilled shot", "On the rocks", "Mixed as asked"],
}
SPECIAL_TIPS = {
    "Malibu": "Most ordered with pineapple juice over ice.",
    "Crown Royal Apple": "Most ordered with cranberry or Sprite.",
    "Southern Comfort": "Popular with Coke or lime.",
    "Don Julio Anejo": "Aged: serve neat or one big cube, do not shoot.",
    "TDLG Anejo": "Aged: serve neat or one big cube, do not shoot.",
    "Glenlivet 18 yr.": "Premium: serve neat or one big cube unless asked.",
    "Woodford": "Premium: serve neat or one big cube unless asked.",
    "Baileys": "On the rocks or in coffee.",
    "Compari": "With soda water and an orange slice.",
    "Hennesey VSPO": "Neat in a rocks glass or snifter.",
    "Jagger": "Serve ice cold as a shot.",
    "Rumplemintz": "Serve ice cold as a shot.",
    "Kahlua": "With cream (Mudslide-style) or coffee.",
    "Rumchata": "On the rocks or as a shot.",
    "Fireball": "Serve cold as a shot.",
}


def slug(s):
    return re.sub(r"[^a-z0-9]+", "-", s.lower()).strip("-")


items = []
for cat, rows in LIQUOR.items():
    for name, price, aka in rows:
        steps = [
            "Ask the guest how they want it: " + "; ".join(SERVE[cat]).lower() + ".",
            "Pick the glass: shot glass, or rocks glass for neat / on the rocks, or highball for a mixer.",
            "Add ice if needed, then pour 1.5 oz with a jigger.",
            "Top with the mixer if ordered, then add the garnish.",
        ]
        items.append({
            "id": "liq-" + slug(name), "name": name, "aka": aka, "section": "liquor",
            "category": cat, "kind": "Pour",
            "glass": "Shot / rocks / highball", "ice": "As ordered", "garnish": "As ordered",
            "ingredients": [{"amount": "1.5 oz", "item": name + (f" ({aka})" if aka else "")}],
            "steps": steps, "serve": SERVE[cat], "tip": SPECIAL_TIPS.get(name, ""),
            "verify": False,
            "note": "Standard pour is 1.5 oz. A double is 3 oz.",
        })

# --------------------------------------------------------------------------- cocktails
V, G, R, T, W = WELL["vodka"], WELL["gin"], WELL["rum"], WELL["tequila"], WELL["whiskey"]

SHOT = ("Shot", "Shot glass", "None (shake with ice, strain)")
ROCKS = "Rocks glass"
HIGH = "Highball / Collins"
MART = "Martini glass"
MARG20 = "20 oz margarita glass"
MUG = "Copper mug"

M_SHAKE_SHOT = ["Fill a shaker with ice.", "Add all ingredients.", "Shake 10 seconds.", "Strain into a shot glass."]
M_SHAKE_MART = ["Chill the martini glass with ice water.", "Fill a shaker with ice and add all ingredients.",
                "Shake hard 10–15 seconds.", "Dump the ice water and strain into the glass.", "Garnish."]
M_SHAKE_ROCKS = ["Fill a rocks glass with ice.", "Fill a shaker with ice and add all ingredients.",
                 "Shake 10 seconds.", "Strain over fresh ice.", "Garnish."]


def build(glass_word="glass"):
    return [f"Fill the {glass_word} with ice.", "Pour the spirits in first, then the juices or mixers.",
            "Stir gently 2–3 times.", "Garnish."]


def top(top_with):
    return ["Fill the glass with ice.", "Pour the spirits and juices.",
            f"Top with {top_with}.", "Stir once and garnish."]


def bomb(base):
    return [f"Pour {base} into a rocks glass (about half full).", "Build the shot ingredients in a shot glass.",
            "Serve both together — guest drops the shot into the glass and drinks right away."]


C = []  # (name, price, category, kind, glass, ice, garnish, ingredients, steps, verify, note)


def add(name, price, cat, kind, glass, ice, garnish, ingr, steps, verify=False, note=""):
    C.append(dict(name=name, category=cat, kind=kind, glass=glass, ice=ice,
                  garnish=garnish, ingredients=[{"amount": a, "item": i} for a, i in ingr],
                  steps=steps, verify=verify, note=note))


# ---- Margaritas
MARG_STEPS = ["Rim the 20 oz glass with lime and salt.", "Fill the glass with ice.",
              "Fill a shaker with ice and add all ingredients.", "Shake 10 seconds and pour everything into the glass.",
              "Garnish with a lime wheel."]
add("Margarita House 20oz", 9.49, "Margaritas", "Margarita", MARG20, "Cubed", "Salt rim, lime wheel",
    [("2 oz", T), ("1 oz", "Triple sec"), ("1 oz", "Lime juice"), ("5 oz", "Margarita / sour mix")], MARG_STEPS)
add("Frozen Margarita 20oz", None, "Margaritas", "Frozen", MARG20, "Blended (2 scoops ice)", "Salt rim, lime wheel",
    [("2 oz", T), ("1 oz", "Triple sec"), ("1 oz", "Lime juice"), ("5 oz", "Margarita / sour mix"), ("2 scoops", "Ice")],
    ["Rim the 20 oz glass with lime and salt.", "Add everything to the blender with the ice.",
     "Blend until smooth (about 15 seconds).", "Pour into the glass and garnish with a lime wheel."],
    )
for fruit, price in (("Peach", 10.99), ("Strawberry", 10.99), ("Mango", 10.99)):
    extra = {"Peach": ("0.5 oz", "Peach schnapps"), "Strawberry": ("0.5 oz", "Strawberry Pucker"),
             "Mango": ("0.5 oz", "Triple sec (extra)")}[fruit]
    add(f"{fruit} Margarita 20oz", price, "Margaritas", "Margarita", MARG20, "Cubed or blended",
        f"Sugar or salt rim, {fruit.lower()} slice / lime wheel",
        [("2 oz", T), ("1 oz", "Triple sec"), ("2 oz", f"{fruit} purée / syrup"), extra, ("1 oz", "Lime juice"),
         ("3 oz", "Margarita / sour mix")],
        MARG_STEPS[:-1] + [f"Garnish with a lime wheel (and {fruit.lower()} if available)."],
        note="Ask the guest: on the rocks or frozen? For frozen, blend with 2 scoops of ice.")
add("Patron Margarita", 10.99, "Margaritas", "Margarita", ROCKS + " (or 20 oz on request)", "Cubed",
    "Salt rim, lime wheel",
    [("1.5 oz", "Patrón Silver"), ("0.75 oz", "Triple sec"), ("1 oz", "Lime juice"), ("3 oz", "Margarita / sour mix")],
    ["Rim the glass with lime and salt."] + M_SHAKE_ROCKS[:-1] + ["Garnish with a lime wheel."])
add("Don J Margarita", 11.99, "Margaritas", "Margarita", ROCKS + " (or 20 oz on request)", "Cubed",
    "Salt rim, lime wheel",
    [("1.5 oz", "Don Julio Blanco"), ("0.75 oz", "Triple sec"), ("1 oz", "Lime juice"), ("3 oz", "Margarita / sour mix")],
    ["Rim the glass with lime and salt."] + M_SHAKE_ROCKS[:-1] + ["Garnish with a lime wheel."])
add("Casmigos", 13.99, "Margaritas", "Margarita", ROCKS, "Cubed", "Salt rim, lime wheel",
    [("2 oz", "Casamigos Blanco"), ("0.75 oz", "Triple sec"), ("1 oz", "Lime juice"), ("2 oz", "Margarita / sour mix")],
    ["Rim the glass with lime and salt."] + M_SHAKE_ROCKS[:-1] + ["Garnish with a lime wheel."], verify=True,
    note="Listed under cocktails as \"Casmigos\": written as a Casamigos margarita. Confirm with the manager.")

# ---- Long Islands & tall drinks
LI_BASE = [("0.5 oz", V), ("0.5 oz", G), ("0.5 oz", R), ("0.5 oz", T)]
add("Long Island Tea", 8.99, "Long Islands", "Highball", HIGH, "Cubed", "Lemon wedge",
    LI_BASE + [("0.5 oz", "Triple sec"), ("1.5 oz", "Sour mix"), ("Splash", "Coke (to top)")], top("a splash of Coke for color"))
add("Long Island Premium", 11.99, "Long Islands", "Highball", HIGH, "Cubed", "Lemon wedge",
    [("0.5 oz", "Tito's"), ("0.5 oz", "Tanqueray"), ("0.5 oz", "Bacardi"), ("0.5 oz", "Patrón"),
     ("0.5 oz", "Triple sec"), ("1.5 oz", "Sour mix"), ("Splash", "Coke (to top)")], top("a splash of Coke"))
add("Blue Long Island Tea", 8.99, "Long Islands", "Highball", HIGH, "Cubed", "Lemon wedge",
    LI_BASE + [("0.5 oz", "Blue curaçao"), ("1.5 oz", "Sour mix"), ("Top", "Sprite")], top("Sprite"),
    note="Also called an AMF / Adios MF.")
add("Long Beach Island", 8.99, "Long Islands", "Highball", HIGH, "Cubed", "Lemon wedge",
    LI_BASE + [("0.5 oz", "Triple sec"), ("1.5 oz", "Sour mix"), ("Top", "Cranberry juice")], top("cranberry juice"))
for nm, pr in (("Adio's MF R", 7.99), ("Adios", 8.99)):
    add(nm, pr, "Long Islands", "Highball", HIGH, "Cubed", "Lemon wedge",
        LI_BASE + [("0.5 oz", "Blue curaçao"), ("1.5 oz", "Sour mix"), ("Top", "Sprite")], top("Sprite"),
        verify=(nm == "Adio's MF R"),
        note="Adios MF. The menu lists both \"Adio's MF R\" and \"Adios\": confirm the difference (size or pour)."
        if nm == "Adio's MF R" else "")

# ---- Vodka cocktails
add("Bloody Mary house", 8.99, "Vodka Cocktails", "Highball", "Pint / highball", "Cubed",
    "Celery salt rim, celery, lime, olive",
    [("1.5 oz", V), ("4 oz", "Bloody Mary mix"), ("2 dashes", "Worcestershire"), ("2 dashes", "Hot sauce"),
     ("Pinch", "Salt & pepper")],
    ["Rim the glass with lime and celery salt.", "Fill with ice.", "Add vodka, mix and seasonings.",
     "Roll between two glasses (or stir well).", "Garnish with celery, lime and olive."])
add("Bloody Mary Premium", 9.99, "Vodka Cocktails", "Highball", "Pint / highball", "Cubed",
    "Celery salt rim, celery, lime, olive, pickle",
    [("1.5 oz", "Tito's"), ("4 oz", "Bloody Mary mix"), ("2 dashes", "Worcestershire"), ("2 dashes", "Hot sauce"),
     ("Pinch", "Salt & pepper")],
    ["Rim the glass with lime and celery salt.", "Fill with ice.", "Add vodka, mix and seasonings.",
     "Roll between two glasses (or stir well).", "Garnish with celery, lime, olive and pickle."])
add("Kamikaze", 8.99, "Vodka Cocktails", "Martini", MART + " (or rocks)", "Shaken, served up", "Lime wedge",
    [("1.5 oz", V), ("1 oz", "Triple sec"), ("1 oz", "Lime juice")], M_SHAKE_MART)
add("Lemon Drop", 6.99, "Vodka Cocktails", "Martini", MART, "Shaken, served up", "Sugar rim, lemon twist",
    [("1.5 oz", V), ("0.5 oz", "Triple sec"), ("1 oz", "Lemon juice / sour mix"), ("0.25 oz", "Simple syrup")],
    ["Rim the glass with lemon and sugar."] + M_SHAKE_MART[1:])
add("Cosmo", 7.99, "Vodka Cocktails", "Martini", MART, "Shaken, served up", "Lime wheel or orange twist",
    [("1.5 oz", V), ("0.5 oz", "Triple sec"), ("1 oz", "Cranberry juice"), ("0.5 oz", "Lime juice")], M_SHAKE_MART)
add("White Russian", 6.99, "Vodka Cocktails", "On the rocks", ROCKS, "Cubed", "None",
    [("1.5 oz", V), ("1 oz", "Kahlúa"), ("1 oz", "Cream / half & half")],
    ["Fill a rocks glass with ice.", "Pour vodka and Kahlúa.", "Float the cream on top.", "Serve with a stir stick."])
add("Colorado Bull Dog", 8.99, "Vodka Cocktails", "Highball", HIGH, "Cubed", "None",
    [("1.5 oz", V), ("1 oz", "Kahlúa"), ("2 oz", "Cream"), ("Top", "Coke")], top("Coke"))
add("Moscow Mule", 7.99, "Mules", "Mule", MUG, "Cubed", "Lime wedge",
    [("1.5 oz", V), ("0.5 oz", "Lime juice"), ("Top", "Ginger beer")], top("ginger beer"))
add("Texas Mule", 8.99, "Mules", "Mule", MUG, "Cubed", "Lime wedge",
    [("1.5 oz", "Tito's"), ("0.5 oz", "Lime juice"), ("Top", "Ginger beer")], top("ginger beer"))
add("Irish Mule", 8.99, "Mules", "Mule", MUG, "Cubed", "Lime wedge",
    [("1.5 oz", "Jameson"), ("0.5 oz", "Lime juice"), ("Top", "Ginger beer")], top("ginger beer"))
add("Bay breeze", 6.99, "Vodka Cocktails", "Highball", HIGH, "Cubed", "Lime wedge",
    [("1.5 oz", V), ("2 oz", "Pineapple juice"), ("2 oz", "Cranberry juice")], build())
add("Sex on the beach", 7.99, "Vodka Cocktails", "Highball", HIGH, "Cubed", "Orange slice, cherry",
    [("1.5 oz", V), ("0.5 oz", "Peach schnapps"), ("2 oz", "Orange juice"), ("2 oz", "Cranberry juice")], build())
add("Watermelon Cooler", 7.99, "Vodka Cocktails", "Highball", HIGH, "Cubed", "Lime wheel",
    [("1.5 oz", V), ("1 oz", "Watermelon Pucker"), ("1 oz", "Sour mix"), ("Top", "Sprite")], top("Sprite"))
add("Ocean Water", 6.99, "Vodka Cocktails", "Highball", HIGH, "Cubed", "Lemon wheel",
    [("1.5 oz", V), ("0.5 oz", "Blue curaçao"), ("Top", "Sprite")], top("Sprite"))
add("Blue Dolphin", 8.99, "Vodka Cocktails", "Highball", HIGH, "Cubed", "Pineapple wedge, cherry",
    [("1 oz", V), ("0.5 oz", "Malibu"), ("0.5 oz", "Blue curaçao"), ("2 oz", "Pineapple juice"), ("1 oz", "Sour mix")],
    M_SHAKE_ROCKS[:1] + ["Fill a shaker with ice and add all ingredients.", "Shake and pour into a highball glass.", "Garnish."],
    verify=True)
add("Cucumber Chilton", 7.99, "Chiltons", "Highball", HIGH, "Cubed", "Salt rim, cucumber & lemon wheel",
    [("1.5 oz", "Stoli Cucumber"), ("1 oz", "Fresh lemon juice"), ("Top", "Club soda")],
    ["Rim the glass with lemon and salt.", "Fill with ice.", "Add vodka and lemon juice.", "Top with club soda.",
     "Garnish with cucumber and lemon."])
add("West Texas Chilton", 8.99, "Chiltons", "Highball", HIGH, "Cubed", "Salt rim, lemon wheel",
    [("1.5 oz", "Tito's"), ("1 oz", "Fresh lemon juice"), ("Top", "Club soda")],
    ["Rim the glass with lemon and salt.", "Fill with ice.", "Add vodka and lemon juice.", "Top with club soda.",
     "Garnish with lemon."], verify=True, note="Classic Lubbock-style Chilton made with Tito's. Confirm the house version.")
add("Pickles Chilton", 8.99, "Chiltons", "Highball", HIGH, "Cubed", "Salt rim, pickle spear, lemon",
    [("1.5 oz", "Tito's"), ("1 oz", "Pickle juice"), ("0.5 oz", "Lemon juice"), ("Top", "Club soda")],
    ["Rim the glass with lemon and salt.", "Fill with ice.", "Add vodka, pickle juice and lemon.", "Top with club soda.",
     "Garnish with a pickle spear."], verify=True)
add("Choc Martini", 8.99, "Martinis", "Martini", MART, "Shaken, served up", "Chocolate syrup swirl",
    [("1.5 oz", V), ("1 oz", "Baileys"), ("0.5 oz", "Kahlúa"), ("Swirl", "Chocolate syrup (in glass)")],
    ["Swirl chocolate syrup inside the chilled martini glass."] + M_SHAKE_MART[1:4])
add("Espresso Martini", 6.99, "Martinis", "Martini", MART, "Shaken, served up", "3 coffee beans",
    [("1.5 oz", V), ("1 oz", "Kahlúa"), ("1 oz", "Fresh espresso / strong coffee"), ("0.25 oz", "Simple syrup")],
    M_SHAKE_MART[:2] + ["Shake very hard 15 seconds for foam."] + M_SHAKE_MART[3:4] + ["Float 3 coffee beans on the foam."])
add("Bailey Mint Mart", 8.99, "Martinis", "Martini", MART, "Shaken, served up", "Chocolate drizzle / mint",
    [("1.5 oz", "Baileys"), ("0.5 oz", "Rumple Minze"), ("0.5 oz", V)], M_SHAKE_MART, verify=True)
for nm, pr, sp in (("Martini House", 8.99, "Well gin or well vodka"), ("Martini Super", 8.99, "Tanqueray or Tito's"),
                   ("Martini Premium", 9.99, "Bombay Sapphire or Grey Goose")):
    add(nm, pr, "Martinis", "Martini", MART, "Stirred or shaken, served up", "Olives or lemon twist",
        [("2.5 oz", sp), ("0.25 oz", "Dry vermouth"), ("Optional", "Olive brine (dirty)")],
        ["Ask: gin or vodka? Dry, dirty, up or on the rocks? Olive or twist?", "Chill the martini glass.",
         "Fill a mixing glass with ice, add spirit and vermouth.", "Stir 20 seconds (shake if asked).",
         "Strain into the glass and garnish."],
        note="If dry vermouth is not stocked, make it \"bone dry\" (spirit only) and tell the guest.")

# ---- Rum & tropical
add("Bahama Mama", 7.99, "Rum & Tropical", "Tropical", "Hurricane / highball", "Cubed", "Orange slice, cherry",
    [("0.75 oz", "Captain Morgan"), ("0.75 oz", "Malibu"), ("0.25 oz", "Kahlúa"), ("2 oz", "Pineapple juice"),
     ("1 oz", "Orange juice"), ("Splash", "Grenadine")],
    ["Fill the glass with ice.", "Fill a shaker with ice and add everything except grenadine.",
     "Shake and pour into the glass.", "Drizzle grenadine so it sinks.", "Garnish."])
add("Mai Tai", 8.99, "Rum & Tropical", "Tropical", "Hurricane / rocks", "Cubed", "Pineapple wedge, cherry",
    [("1 oz", R), ("0.5 oz", "Triple sec"), ("0.5 oz", "Amaretto"), ("1 oz", "Pineapple juice"),
     ("1 oz", "Orange juice"), ("0.5 oz", "Lime juice"), ("Float 0.5 oz", "Captain Morgan"), ("Splash", "Grenadine")],
    ["Fill the glass with ice.", "Shake everything except the Captain float with ice.", "Pour into the glass.",
     "Float the Captain Morgan on top.", "Garnish."])
add("Mermaid Water", 7.99, "Rum & Tropical", "Tropical", HIGH, "Cubed", "Pineapple wedge, lime",
    [("1 oz", "Malibu"), ("0.5 oz", "Captain Morgan"), ("0.5 oz", "Blue curaçao"), ("3 oz", "Pineapple juice"),
     ("0.5 oz", "Lime juice")], build())
add("Rum Punch", 7.99, "Rum & Tropical", "Tropical", HIGH, "Cubed", "Orange slice, cherry",
    [("1 oz", R), ("0.5 oz", "Captain Morgan"), ("2 oz", "Orange juice"), ("2 oz", "Pineapple juice"),
     ("Splash", "Grenadine")], build())
add("Rainbow Paradise", 8.99, "Rum & Tropical", "Layered", HIGH, "Cubed", "Pineapple wedge, cherry",
    [("0.5 oz", "Grenadine (bottom)"), ("1 oz", R), ("0.5 oz", "Malibu"), ("3 oz", "Pineapple / orange juice"),
     ("Float 0.5 oz", "Blue curaçao")],
    ["Pour grenadine into the empty glass.", "Fill slowly with ice.", "Mix rum, Malibu and juice in a shaker tin and pour gently over the ice.",
     "Float blue curaçao on top over the back of a spoon for the rainbow.", "Garnish — do not stir."], verify=True)
add("Liquid Marijuana", 7.99, "Rum & Tropical", "Highball", HIGH, "Cubed", "Pineapple wedge, cherry",
    [("0.5 oz", "Captain Morgan"), ("0.5 oz", "Malibu"), ("0.5 oz", "Melon liqueur"), ("0.5 oz", "Blue curaçao"),
     ("1.5 oz", "Pineapple juice"), ("1 oz", "Sour mix")],
    ["Fill the glass with ice.", "Fill a shaker with ice and add all ingredients.", "Shake and strain over the ice.", "Garnish."])
add("Pina Colada", 9.49, "Rum & Tropical", "Frozen", "Hurricane / poco grande", "Blended (1.5 scoops ice)",
    "Pineapple wedge, cherry",
    [("1.5 oz", R), ("0.5 oz", "Malibu"), ("4 oz", "Piña colada mix"), ("1.5 scoops", "Ice")],
    ["Add everything to the blender.", "Blend until smooth.", "Pour into the glass.", "Garnish."])

# ---- Tequila
add("Tequila Sunrise", 6.99, "Tequila Cocktails", "Highball", HIGH, "Cubed", "Orange slice, cherry",
    [("1.5 oz", T), ("4 oz", "Orange juice"), ("0.5 oz", "Grenadine")],
    ["Fill the glass with ice.", "Add tequila and orange juice and stir.", "Slowly pour grenadine so it sinks (sunrise).",
     "Garnish — do not stir."])
add("Mexican Sunrise", 6.99, "Tequila Cocktails", "Highball", HIGH, "Cubed", "Lime wedge, cherry",
    [("1.5 oz", T), ("4 oz", "Orange juice"), ("0.5 oz", "Lime juice"), ("0.5 oz", "Grenadine")],
    ["Fill the glass with ice.", "Add tequila, orange and lime juice and stir.", "Slowly pour grenadine so it sinks.",
     "Garnish."], verify=True, note="Close to a Tequila Sunrise with lime. Confirm the house difference.")
add("Mexican Sunset", 6.99, "Tequila Cocktails", "Highball", HIGH, "Cubed", "Lime wedge, cherry",
    [("1.5 oz", T), ("3 oz", "Pineapple juice"), ("1 oz", "Cranberry juice"), ("Splash", "Grenadine")],
    build(), verify=True)
add("Corona Sunrise", 8.99, "Tequila Cocktails", "Beer cocktail", "Corona bottle", "None", "Lime wedge",
    [("1", "Corona (bottle)"), ("1 oz", T), ("1 oz", "Orange juice"), ("Splash", "Grenadine")],
    ["Open the Corona and pour off about 2 oz.", "Add tequila and orange juice into the bottle.",
     "Add a splash of grenadine.", "Push a lime wedge into the neck and serve."], verify=True)
add("Purple Geeko", 8.99, "Tequila Cocktails", "On the rocks", ROCKS, "Cubed", "Salt rim, lime wedge",
    [("1.5 oz", T), ("0.5 oz", "Blue curaçao"), ("1 oz", "Cranberry juice"), ("1 oz", "Sour mix"),
     ("0.5 oz", "Lime juice")], ["Rim the glass with lime and salt."] + M_SHAKE_ROCKS[:-1] + ["Garnish."])

# ---- Whiskey cocktails
OF_STEPS = ["Add sugar (or simple syrup) and bitters to a rocks glass.", "Add an orange peel and muddle gently.",
            "Add the whiskey and a large ice cube.", "Stir 15 seconds.", "Garnish with orange peel and a cherry."]
for nm, pr, sp in (("Old Fashioned", 6.99, W), ("Old Fashioned Jim Bean", 8.99, "Jim Beam"),
                   ("Old Fashioned Seagrum", 7.99, "Seagram's 7"), ("Old Fashioned Crown", 9.99, "Crown Royal")):
    add(nm, pr, "Whiskey Cocktails", "Stirred", ROCKS, "1 large cube", "Orange peel, cherry",
        [("2 oz", sp), ("0.25 oz", "Simple syrup (or 1 sugar cube)"), ("2 dashes", "Angostura bitters"),
         ("1", "Orange peel")], OF_STEPS)
add("Whisky Sour", 5.99, "Whiskey Cocktails", "Sour", ROCKS, "Cubed", "Orange slice, cherry",
    [("1.5 oz", W), ("2 oz", "Sour mix")], M_SHAKE_ROCKS)
add("Amaretto Sour", 5.99, "Whiskey Cocktails", "Sour", ROCKS, "Cubed", "Orange slice, cherry",
    [("1.5 oz", "Amaretto"), ("2 oz", "Sour mix")], M_SHAKE_ROCKS)
add("Amorado Sour", 5.99, "Whiskey Cocktails", "Sour", ROCKS, "Cubed", "Orange slice, cherry",
    [("1.5 oz", "Amaretto"), ("2 oz", "Sour mix")], M_SHAKE_ROCKS, verify=True,
    note="Probably the same as the Amaretto Sour (spelling on the menu). Confirm.")
add("Lynchburg Lemon", 7.99, "Whiskey Cocktails", "Highball", HIGH, "Cubed", "Lemon wheel",
    [("1.5 oz", "Jack Daniel's"), ("0.5 oz", "Triple sec"), ("1 oz", "Sour mix"), ("Top", "Sprite")], top("Sprite"))
add("Side Car", 10.99, "Whiskey Cocktails", "Martini", "Coupe / martini glass", "Shaken, served up",
    "Sugar rim, orange twist",
    [("1.5 oz", "Hennessy VSOP"), ("0.75 oz", "Triple sec"), ("0.75 oz", "Lemon juice")],
    ["Rim the glass with sugar."] + M_SHAKE_MART[1:])
add("Royal Crown", 7.99, "Whiskey Cocktails", "Highball", ROCKS, "Cubed", "Lime wedge",
    [("1.5 oz", "Crown Royal"), ("0.5 oz", "Peach schnapps"), ("2 oz", "Cranberry juice")], build(),
    verify=True)
add("Southern Baptist", 7.99, "Whiskey Cocktails", "On the rocks", ROCKS, "Cubed", "Lemon wedge",
    [("1 oz", "Southern Comfort"), ("0.5 oz", "Amaretto"), ("1 oz", "Sour mix"), ("Splash", "Cranberry juice")],
    M_SHAKE_ROCKS, verify=True)
add("Irish Carbomb", 8.99, "Bombs", "Bomb", "Pint glass + shot glass", "None", "None",
    [("8 oz", "Guinness (half pint)"), ("0.5 oz", "Baileys"), ("0.5 oz", "Jameson")],
    ["Pour Guinness into a pint glass until half full and let it settle.", "Pour Baileys into a shot glass, then float Jameson on top.",
     "Serve both — guest drops the shot into the Guinness and drinks right away."])

# ---- Bombs
add("Jaeger Bomb", 7.99, "Bombs", "Bomb", "Rocks glass + shot glass", "None", "None",
    [("4 oz", "Red Bull / energy drink"), ("1 oz", "Jägermeister")], bomb("the energy drink"))
add("Vegas Bomb", 8.99, "Bombs", "Bomb", "Rocks glass + shot glass", "None", "None",
    [("4 oz", "Red Bull / energy drink"), ("0.5 oz", "Crown Royal"), ("0.5 oz", "Peach schnapps"),
     ("Splash", "Cranberry juice")], bomb("the energy drink"))
add("New York Bomb", 7.99, "Bombs", "Bomb", "Rocks glass + shot glass", "None", "None",
    [("4 oz", "Red Bull / energy drink"), ("0.5 oz", "Crown Royal Apple"), ("0.5 oz", "Apple Pucker")],
    bomb("the energy drink"), verify=True)
add("Fire Storm", 8.99, "Bombs", "Bomb", "Rocks glass + shot glass", "None", "None",
    [("4 oz", "Red Bull / energy drink"), ("1 oz", "Fireball")], bomb("the energy drink"), verify=True)

# ---- Shots
def shot(name, price, ingr, garnish="None", steps=None, verify=False, note="", cat="Shots"):
    add(name, price, cat, "Shot", "Shot glass", "Shaken with ice, strained", garnish, ingr,
        steps or M_SHAKE_SHOT, verify, note)


TEA = ["Fill a shaker with ice.", "Add the whiskey, schnapps and sour mix.", "Shake and strain into a shot glass.",
       "Top with a splash of Sprite."]
shot("Green Tea Shot", 7.99, [("0.5 oz", "Jameson"), ("0.5 oz", "Peach schnapps"), ("0.5 oz", "Sour mix"),
                              ("Splash", "Sprite")], steps=TEA)
shot("Orange Tea Shot", 8.99, [("0.5 oz", "Jameson Orange"), ("0.5 oz", "Peach schnapps"), ("0.5 oz", "Sour mix"),
                               ("Splash", "Sprite")], steps=TEA)
shot("White T shot", 9.99, [("0.5 oz", V), ("0.5 oz", "Peach schnapps"), ("0.5 oz", "Sour mix"), ("Splash", "Sprite")],
     steps=["Fill a shaker with ice.", "Add the vodka, schnapps and sour mix.", "Shake and strain into a shot glass.",
            "Top with a splash of Sprite."])
shot("Rumple Tea", 8.99, [("0.5 oz", "Rumple Minze"), ("0.5 oz", "Peach schnapps"), ("0.5 oz", "Sour mix"),
                          ("Splash", "Sprite")], steps=TEA, verify=True)
shot("Washington Apple", 8.99, [("0.5 oz", "Crown Royal"), ("0.5 oz", "Apple Pucker"), ("0.5 oz", "Cranberry juice")])
shot("Water Moccasiin", 8.99, [("0.75 oz", "Crown Royal"), ("0.5 oz", "Peach schnapps"), ("0.25 oz", "Triple sec"),
                               ("0.5 oz", "Sour mix")])
shot("Mexican Candy", 7.99, [("1 oz", T), ("0.75 oz", "Watermelon Pucker"), ("0.25 oz", "Lime juice"),
                             ("2 dashes", "Hot sauce (Tapatío)")], garnish="Tajín / chili-salt rim",
     steps=["Rim the shot glass with lime and Tajín.", "Fill a shaker with ice and add everything.",
            "Shake and strain into the shot glass."])
shot("Jolly Rancher", 6.99, [("0.5 oz", V), ("0.5 oz", "Apple Pucker"), ("0.5 oz", "Watermelon Pucker"),
                             ("Splash", "Cranberry juice")])
shot("Pink Starburst", 7.99, [("0.75 oz", V), ("0.75 oz", "Strawberry Pucker"), ("0.25 oz", "Sour mix"),
                              ("Splash", "Pineapple juice")])
shot("Scooby Snack", 5.99, [("0.5 oz", "Malibu"), ("0.5 oz", "Melon liqueur"), ("0.5 oz", "Pineapple juice"),
                            ("Splash", "Cream")])
add("Pink Scooby Snack", 8.99, "Shots", "Shot / rocks", ROCKS, "Shaken, over ice", "Cherry",
    [("1 oz", "Malibu"), ("0.75 oz", "Strawberry Pucker"), ("1.5 oz", "Pineapple juice"), ("Splash", "Cream"),
     ("Splash", "Grenadine")], M_SHAKE_ROCKS, verify=True)
shot("Liquid Cocaine", 7.99, [("0.5 oz", "Jägermeister"), ("0.5 oz", "Rumple Minze"), ("0.5 oz", "Fireball")],
     steps=["Chill all three bottles / ingredients.", "Fill a shaker with ice and add everything.",
            "Shake and strain into a shot glass."])
shot("Cinn Toast Crunch", 6.99, [("0.75 oz", "Fireball"), ("0.75 oz", "RumChata")], garnish="Cinnamon sugar rim (optional)")
shot("Jaegar", 6.99, [("1.5 oz", "Jägermeister (ice cold)")],
     steps=["Pour ice-cold Jägermeister into a shot glass.", "Serve right away."],
     note="Same bottle as \"Jagger\" on the liquor list.")
shot("Buttery Nipple", 6.99, [("0.75 oz", "Butterscotch schnapps"), ("0.75 oz", "Baileys")],
     steps=["Pour butterscotch schnapps into the shot glass.", "Slowly layer Baileys on top over the back of a spoon."],
     verify=True, note="Butterscotch schnapps is not on the liquor list: check stock.")
shot("Alaskan Duck Fart", 7.99, [("0.5 oz", "Kahlúa"), ("0.5 oz", "Baileys"), ("0.5 oz", "Crown Royal")],
     steps=["Pour Kahlúa into the shot glass.", "Layer Baileys on top over the back of a spoon.",
            "Layer Crown Royal on top the same way."], verify=True)
shot("4 Horsemen", 10.99, [("0.5 oz", "Jim Beam"), ("0.5 oz", "Jack Daniel's"), ("0.5 oz", "Johnnie Walker Black"),
                           ("0.5 oz", "Jameson")], steps=["Pour all four whiskeys into a tall shot glass (or rocks glass).",
                                                          "Serve neat — no ice, no shaking."])
shot("57 Cherry", 7.99, [("0.5 oz", V), ("0.5 oz", "Southern Comfort"), ("0.5 oz", "Amaretto"),
                         ("Splash", "Grenadine"), ("Splash", "Pineapple juice")], garnish="Cherry", verify=True)
shot("Little Pieces of Heaven", 6.99, [("0.5 oz", V), ("0.5 oz", "Peach schnapps"), ("0.5 oz", "Amaretto"),
                                       ("Splash", "Pineapple juice")], verify=True)
shot("Blue B's", 8.99, [("0.5 oz", V), ("0.5 oz", "Blue curaçao"), ("0.5 oz", "Sour mix"), ("Splash", "Sprite")],
     verify=True, note="House drink: recipe unknown. Manager must confirm and edit.")
add("Almond Joy", 8.99, "Martinis", "Martini", MART + " (or rocks)", "Shaken, served up", "Shaved chocolate / coconut",
    [("0.75 oz", "Malibu"), ("0.75 oz", "Amaretto"), ("0.5 oz", "Kahlúa"), ("1 oz", "Cream")], M_SHAKE_MART,
    verify=True)
add("Star Dreamer", 6.99, "Shots", "Shot", "Shot glass", "Shaken with ice, strained", "None",
    [("0.5 oz", V), ("0.5 oz", "Blue curaçao"), ("0.5 oz", "Peach schnapps"), ("Splash", "Pineapple juice")],
    M_SHAKE_SHOT, verify=True, note="House drink. Menu also lists \"Stardreamer\": confirm if one is the shot and one the tall drink.")
add("Stardreamer", 7.99, "Vodka Cocktails", "Highball", HIGH, "Cubed", "Pineapple wedge",
    [("1 oz", V), ("0.5 oz", "Blue curaçao"), ("0.5 oz", "Peach schnapps"), ("2 oz", "Pineapple juice"),
     ("1 oz", "Sour mix")], build(), verify=True, note="House drink: tall version of the Star Dreamer. Confirm.")
add("Amber Dawn", 8.99, "Whiskey Cocktails", "Highball", HIGH, "Cubed", "Orange slice",
    [("1.5 oz", "Crown Royal"), ("0.5 oz", "Amaretto"), ("3 oz", "Orange juice"), ("Splash", "Grenadine")], build(),
    verify=True, note="House drink: recipe unknown. Manager must confirm and edit.")
add("Aperol Spritz", 9.99, "Wine & Spritz", "Spritz", "Wine glass", "Cubed", "Orange slice",
    [("3 oz", "Prosecco"), ("2 oz", "Aperol"), ("1 oz", "Club soda")],
    ["Fill a wine glass with ice.", "Pour prosecco first, then Aperol.", "Top with soda.", "Stir once, add an orange slice."],
    note="Aperol and prosecco are not on the liquor list: check stock.")
add("Gin & Tonic", 5.99, "Gin Cocktails", "Highball", HIGH, "Cubed", "Lime wedge",
    [("1.5 oz", G), ("Top", "Tonic water")], top("tonic"))
add("Tangarey & Tonic", 8.99, "Gin Cocktails", "Highball", HIGH, "Cubed", "Lime wedge",
    [("1.5 oz", "Tanqueray"), ("Top", "Tonic water")], top("tonic"))
add("Bombay & Tonic", 10.99, "Gin Cocktails", "Highball", HIGH, "Cubed", "Lime wedge",
    [("1.5 oz", "Bombay Sapphire"), ("Top", "Tonic water")], top("tonic"))

# --------------------------------------------------------------------------- output
seen = set()
for c in C:
    key = c["name"].lower()
    assert key not in seen, c["name"]
    seen.add(key)
    c["id"] = "ckt-" + slug(c["name"])
    c["section"] = "cocktail"
    c["aka"] = ""
    c["serve"] = []
    c["tip"] = ""
    items.append(c)

# ---- Spanish (Mexico) text, shown when the app is switched to Español.
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from translations_es import ES  # noqa: E402

missing = set()


def es(text):
    if not text or re.fullmatch(r"[\d.]+ oz", text):
        return text
    if text not in ES:
        missing.add(text)
    return ES.get(text, text)


for it in items:
    it["es"] = {
        "aka": es(it["aka"]), "category": es(it["category"]), "kind": es(it["kind"]), "glass": es(it["glass"]),
        "ice": es(it["ice"]), "garnish": es(it["garnish"]), "tip": es(it["tip"]), "note": es(it["note"]),
        "steps": [es(x) for x in it["steps"]], "serve": [es(x) for x in it["serve"]],
        "ingredients": [{"amount": es(g["amount"]), "item": es(g["item"])} for g in it["ingredients"]],
    }

data = {
    "version": 1,
    "source": "Alpine_Lodge_Menu.xlsx — Liquor & Cocktails sheets (Toast, Nov 4 2026)",
    "restaurant": "Alpine Lodge Restaurant",
    "items": items,
}
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps(data, indent=1, ensure_ascii=False))
liq = sum(1 for i in items if i["section"] == "liquor")
print(f"wrote {OUT}: {liq} liquor, {len(items) - liq} cocktails, "
      f"{sum(1 for i in items if i['verify'])} to verify")
if missing:
    print("kept in English (brand names):", ", ".join(sorted(missing)))
