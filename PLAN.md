# Alpine Lodge Drink Guide — Project Plan

Android kiosk app for **Alpine Lodge Restaurant & Bar** so servers can prepare drinks
when no bartender is on shift. Servers search a drink and get exact measurements
(oz) and step-by-step instructions. Admins add, edit, remove and "86" drinks.

Source menu: `Restaurant_menu.pdf` (page 2 = Drinks & Bar Menu, ~250 items).

## Working rules (from the owner)

- **Code lives on the owner's computer** in `Programming/Android/alpine-drink-guide`.
- **Builds, emulator and tests run on the Google Cloud VM**, never in a cloud sandbox:
  - Project: `droplog-27857`
  - Zone: `us-central1-a`
  - Instance: `android-builder-c4`
  - Connect: `gcloud compute ssh android-builder-c4 --zone us-central1-a --project droplog-27857`
  - Android SDK + emulator are already installed on the VM.
- GitHub repo: `ArunDoddi/alpine-drink-guide`. Work on branches, push often.

## Decisions made

| Topic | Decision |
|---|---|
| Tablet | Samsung Galaxy Tab A11+ (Android 15). Emulator profile should match its tablet screen. |
| Number of tablets | One at the bar now; design must allow more later. Room (local, offline) now, with a repository layer and stable `uuid` per drink so Firebase sync can be added without a rebuild. |
| Standard pour | **1.5 oz**. Spirit-forward drinks (old fashioned, martini, sidecar) use 2 oz and say so. |
| Recipes | No house specs exist. Classics use standard recipes. House originals get a drafted recipe marked **"Draft – needs manager approval"**; the bar manager reviews and edits them in the admin screen. |
| Typos | Clean up menu typos in the app (e.g. Desert Surnrise→Desert Sunrise, Tangueray→Tanqueray, Compari→Campari, Jagger→Jägermeister, Pinot Nior→Pinot Noir, Hennesey VSPO→Hennessy VSOP, Water Moccasiin→Water Moccasin, Bullet→Bulleit). Keep the old spellings as search aliases. |
| "86" | Admin can 86 a drink (temporarily unavailable). It stays in the database, shows greyed with an "86'd" badge to servers, and can be restored. |
| Photos | Optional per drink. Only freely licensed images (with credit) or photos the owner adds via the admin screen. |
| Menu items to confirm with owner | "Coors Bud Light" draft (which tap?), "Champagne w/ Br", "TDLG" brand, "Amorado Sour", "Casamigos" 13.99 (margarita?), "BTL Flight" (= Flight by Yuengling?). |

## App features

**Server / kiosk side**
- Large search bar with fuzzy matching (typos, partial words, aliases, ingredients).
- Category chips: Signature, Margaritas, Mojitos, Cocktails, Shots, Draft Beer, Bottles & Cans, Wine & Sparkling, Spirits, Non-Alcoholic.
- Drink page: glass, ice, rim, garnish, method; ingredients with oz (optional ml); numbered steps.
- Step-by-step mode: big text, Next/Back, built-in timer for shake/stir/blend steps.
- Approval badge on drafts; "86'd" badge on unavailable drinks.
- Idle timeout returns to search and logs out any admin.
- Kiosk lock via Android Lock Task / Device Owner; app is the HOME launcher. Exit only through admin.

**Admin side**
- First launch: create the first admin. Then username + password login (PBKDF2 hashed, lockout after repeated failures).
- Multiple admins; add/remove admins (cannot remove the last one), change password.
- Add / edit / delete drinks; 86 toggle; approve drafts; auto-generate steps from ingredients + method.
- Audit log of who changed what and when.
- Settings: idle timeout, show ml, kiosk enable/exit.

## Tech stack

Kotlin, Jetpack Compose (Material 3), Navigation Compose, Room + KSP,
kotlinx.serialization, Coil. minSdk 26, target/compile 35. Versions in
`gradle/libs.versions.toml`.

Data model: `Drink` (uuid, name, category, menuSection, price, method, glass, ice,
rim, garnish, ingredients[name, amount, unit, role], steps[text, timerSeconds],
tags, aliases, notes, isHouseOriginal, approvalStatus, is86, imagePath, updatedBy/At).
Seed data in `app/src/main/assets/drinks.json`; steps are generated from method +
ingredients by a `StepGenerator` when not given explicitly.

## Testing (all run on the VM)

- Unit: seed-data validation (every drink has ingredients/steps, spirits ≥ 1.5 oz,
  unique names), search engine, password hashing, step generator.
- End-to-end, **one test per drink**: search by name → open → verify every
  ingredient and step → walk through step-by-step mode.
- Admin E2E: first-admin setup, login/wrong password, add/edit/delete drink, 86 toggle,
  manage admins, audit log entries, idle logout.
- Shared test code in `app/src/sharedTest`, run as instrumented tests on the VM emulator.

## Status

- [x] Repo created, Gradle project skeleton (`claude/project-setup` branch)
- [ ] Drink seed data (~250 drinks)
- [ ] Data layer, search, step generator
- [ ] Server screens
- [ ] Admin screens
- [ ] Kiosk mode
- [ ] Tests, run on VM
- [ ] Device-owner provisioning instructions for the Tab A11+
