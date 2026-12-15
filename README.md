# Alpine Lodge — Bar Guide

An Android app that shows servers how to make every drink on the Alpine Lodge liquor
and cocktail menu when the bartender isn't there. It's built for tablets first and also
works on phones, in **English and Español**.

- **94 cocktails** and **53 liquors**, taken from the Liquor and Cocktails sheets of
  `Alpine_Lodge_Menu.xlsx` (Toast, Nov 4 2026). Drink names match the Toast tickets.
- Each recipe shows the glass, ice, garnish, an ingredient checklist servers can tap off,
  and numbered steps. Each liquor shows the standard pour (1.5 oz, double 3 oz) and the
  ways guests usually order it.
- **No prices**: this is a how-to guide, not a menu.
- **No staff sign-in.** Servers open the app and use it. Only an **admin** signs in, with
  their DropLog admin email and password, to add, edit or delete drinks. Changes reach
  every device.
- Works offline. The full menu is built into the app.
- **EN / ES** switch in the header. Each device remembers its choice, and a device set to
  Spanish opens in Spanish.
- Tablet layout: the drink list sits on the left and the recipe on the right, in landscape
  and portrait. On phones the recipe opens full screen.

Design: Figma file [Alpine Drink Guide — App Design](https://www.figma.com/design/dC6Tg87VEl5myrELu0iuYO).

## Recipes to confirm (26)

These are house drinks, and their recipes were written as a best guess. Each one shows a
**"House recipe — check with the manager"** banner, and a **Check** tag in the list.
Search the list for "Check", or run:

```bash
python3 -c "import json;[print(i['name']) for i in json.load(open('app/src/main/assets/menu.json'))['items'] if i['verify']]"
```

Fix them in the app as admin (switch off "Recipe needs manager check" when they're right),
or edit `tools/build_menu.py` / `tools/translations_es.py` and run
`python3 tools/build_menu.py`.

## Install

Build the APK (needs JDK 17+ and the Android SDK):

```bash
./gradlew assembleRelease
```

The APK is `app/build/outputs/apk/release/app-release.apk`. Copy it to each tablet and
open it there (allow "Install unknown apps" for the file manager), or use
`adb install -r app-release.apk`.

Without a release keystore, the release APK is signed with the debug key. That's fine for
installing on your own devices. To sign it with your own key, set `DRINKGUIDE_KEYSTORE`,
`DRINKGUIDE_KEYSTORE_PASSWORD`, `DRINKGUIDE_KEY_ALIAS` and `DRINKGUIDE_KEY_PASSWORD`.
Keep the same key for every update.

## Connect to Firebase (admin editing + live updates)

The app uses the **same Firebase project as DropLog**. There's nothing new to deploy
except one Firestore rule.

1. Firebase console → DropLog project → Project settings → **Add app → Android**, with
   package name **`com.alpinelodge.drinkguide`**. Download `google-services.json` and put
   it at `app/google-services.json`. It's git-ignored, so don't commit it.
2. Add the `drinkGuide` rule from [`firebase/firestore.rules`](firebase/firestore.rules)
   to DropLog's `firestore.rules`. That file is DropLog's current rules plus the new
   block. Then deploy from the DropLog folder:
   ```bash
   firebase deploy --only firestore:rules
   ```
   This lets every device **read** the recipes. Only users whose DropLog profile has
   `role: "manager"` can **write** them.
3. Rebuild the APK and install it on the devices.

Admin sign-in checks the role with DropLog's existing `profile` Cloud Function. Admin mode
ends every time the app restarts, so a tablet left on the bar never stays editable.

Data: collection `drinkGuide`, one document per drink id. Each document has the English
fields, an `es` map with the Spanish text, `deleted` (hides a built-in drink),
`updatedAt` and `updatedBy`. Cloud documents override the built-in menu by id.

## Tests

| What | Where | Command |
|---|---|---|
| Menu data: all 147 drinks, no prices, Spanish complete, search ranking, cloud merge | `app/src/test/.../MenuDataTest.kt` | `./gradlew testDebugUnitTest` |
| UI flows on a tablet (landscape and portrait) and a phone, English and Spanish, with screenshots | `app/src/test/.../GuideUiTest.kt` | `./gradlew recordRoborazziDebug` → `screenshots/` |
| Full end-to-end test on real emulators (tablet + phone), optional admin add/delete against Firebase | `app/src/androidTest/.../DeviceEndToEndTest.kt` | `tools/vm-e2e.sh` |

### Testing on the Google Cloud VM

`tools/vm-e2e.sh` installs the Android SDK and emulator, builds the app, then boots a
Pixel Tablet and a Pixel 7 emulator. On each one it installs the APK, runs the
end-to-end tests, rotates the tablet, and saves results and screenshots to
`e2e-results/`.

The emulator needs KVM, so the VM needs **nested virtualization** and an Intel/AMD
machine type (N2/N2D/C2, at least 4 vCPU / 16 GB; not E2 or Arm):

```bash
gcloud compute instances stop VM_NAME --zone ZONE
gcloud compute instances update VM_NAME --zone ZONE --enable-nested-virtualization
gcloud compute instances start VM_NAME --zone ZONE
```

Then on the VM:

```bash
git clone https://github.com/ArunDoddi/Alpine-Drink-Guide && cd Alpine-Drink-Guide
git checkout claude/nice-newton-a9dcj8
tools/vm-e2e.sh
ADMIN_EMAIL=you@example.com ADMIN_PASSWORD='…' tools/vm-e2e.sh   # also tests admin edits (needs app/google-services.json)
```

## Project layout

- `app/src/main/assets/menu.json` is the built-in menu. It's generated by
  `tools/build_menu.py`, with Spanish from `tools/translations_es.py`.
- `app/src/main/java/com/alpinelodge/drinkguide/` has `DrinkStore` (menu, Firebase sync,
  admin sign-in, language), `Model`, and `ui/` (list, recipe, admin screens, EN/ES
  strings, theme).
- `firebase/firestore.rules` holds the rules to deploy in the DropLog project.
