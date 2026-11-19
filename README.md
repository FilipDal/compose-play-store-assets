# compose-play-store-assets

Generate localized Play Store screenshots for your Android app with Jetpack Compose and `@Preview`.

> **Status:** proof of concept. This README describes the target product and marks what works today
> and what is still planned. It is the alignment document for the project: if the code and this file
> disagree, one of them needs to change.

## What we are building

A Gradle plugin plus a small Compose library that turns ordinary composables into Play Store
screenshot PNGs, with no emulator, no device, and no manual design tool.

You design each store screenshot as a composable: a background, a headline, and one or more device
mockups that show your real app screens. You see it in the Android Studio preview while you work. One
Gradle task renders every screenshot, for every locale, into ready-to-upload PNG files.

### Who it is for

Android teams with a Compose UI who:

- update store screenshots every time the UI changes and want that to be one command, not a design task;
- ship in several languages and need a screenshot set per locale;
- want screenshots built in CI and reviewed like code.

### Goals

1. **Screenshots are Compose code.** The asset is a composable that calls your real screens with mock
   data. What you see in `@Preview` is what ends up in the PNG.
2. **One command.** `./gradlew generatePlayStoreAssets` produces every asset.
3. **Localized.** Each asset is rendered once per app locale, using the app's own string resources.
4. **Headless and reproducible.** Rendering runs on the JVM (Robolectric + Roborazzi), so it works on
   any machine and in CI with the same output.
5. **No interference with your build.** Rendering lives in its own build type. `./gradlew test`,
   `check`, and release builds never touch it, and its dependencies are never shipped.

### Non-goals

- Uploading to the Play Console (use Gradle Play Publisher or fastlane `supply` on the output folder).
- Capturing screenshots from a running app or emulator.
- A visual editor. Layout is plain Compose.
- Supporting the View system.

## How it looks to a user

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.github.filipdal.composePlayStoreAssets")
}
```

```kotlin
@PlayStoreAsset(name = "dashboard_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun DashboardPhoneAsset() {
    Column(Modifier.fillMaxSize().background(Color(0xFFB4D9EF))) {
        Text(stringResource(R.string.store_headline_dashboard), fontSize = 92.sp)
        DeviceMockup(
            modifier = Modifier.fillMaxWidth(0.8f),
            displayConfig = DisplayConfig.Phone,
            frameConfig = phoneFrame,
        ) {
            DashboardScreen(state = MockData.dashboard)
        }
    }
}
```

```
./gradlew generatePlayStoreAssets
→ app/build/outputs/play-store-assets/dashboard_phone.png
```

Planned (with localization): `play-store-assets/<locale>/dashboard_phone.png`, for example
`en-US/`, `cs-CZ/`, `es-ES/`.

## Design principles

- **The annotation is a marker, not a config.** `@PlayStoreAsset` takes only `name`. Look and layout
  (device size, frame, colors, headline) belong in Compose code, never in annotation parameters.
- **Reusable building blocks over options.** New capabilities ship as composables in the runtime
  library (`DeviceMockup`, and planned templates such as
  `ShowcaseTemplate(headline, background) { YourScreen() }`), not as plugin flags.
- **`@Preview` defines the canvas.** `widthDp`/`heightDp` set the output image size, so the IDE
  preview and the PNG match.
- **Minimal setup.** Applying the plugin is enough. It adds the runtime library, the KSP processor,
  and the test dependencies on its own.
- **Simple, modern build.** As few modules as possible, current AGP/Kotlin/KSP APIs, no reliance on
  internals.

## How it works

```
@PlayStoreAsset composables (main source set)
        │  KSP processor (runs via kspPlayStoreAssets)
        ▼
PlayStoreAssetsGeneratorTest   one Robolectric + Roborazzi test per asset
        │  testPlayStoreAssetsUnitTest   (isolated "playStoreAssets" build type, extends debug)
        ▼
build/playStoreAssets/*.png
        │  collectPlayStoreAssets
        ▼
build/outputs/play-store-assets/*.png
```

The plugin:

1. adds a `playStoreAssets` build type based on `debug`;
2. adds the runtime library to `implementation`, and the processor, Robolectric, Roborazzi and JUnit
   to the `playStoreAssets` variant only;
3. registers `generatePlayStoreAssets` (group "play store assets");
4. removes the variant's test task from `test`/`check` and filters the generated test out of every
   other test task.

## Modules

| Module | Kind | Contents |
|---|---|---|
| `compose-play-store-assets` | Android library | `@PlayStoreAsset`, `DeviceMockup`, `DisplayConfig`, `FrameConfig` |
| `compose-play-store-assets-processor` | JVM / KSP | Generates the screenshot test class |
| `compose-play-store-assets-gradle-plugin` | Gradle plugin (included build) | Build type, dependency wiring, tasks |
| `sample-app` | Android app | Mock finance app with en/cs/es strings, used as the end-to-end demo |

## Status

### Works today

- [x] `@PlayStoreAsset` + `@Preview` → one PNG per composable
- [x] `DeviceMockup` with phone / 7" tablet / 10" tablet display presets and an optional frame with shadow
- [x] `generatePlayStoreAssets` task with output in `build/outputs/play-store-assets/`
- [x] Isolated build type, kept out of `test`/`check`
- [x] Sample app with three assets (two phone, one tablet)

### Planned

- [ ] **Localization:** render every asset for each locale, output into a folder per locale
- [ ] **Templates:** ready-made layouts (headline + background + device) in the runtime library
- [ ] **Apply `DisplayConfig` fully:** dark mode and `densityDpi` are defined but not used yet
- [ ] **Play Store checks:** fail or warn when an image breaks Play size or aspect-ratio rules
- [ ] **Feature graphic** (1024×500) as a supported asset
- [ ] **Fewer modules:** for example, publish the plugin as a real module and drop leftover build logic
- [ ] **Publishing:** Maven Central for the library and processor, Gradle Plugin Portal for the plugin
- [ ] **Tests** for the processor and the plugin (Gradle TestKit)
- [ ] **CI** that builds the sample and archives its PNGs

## Open questions

1. **Locale selection.** Take locales from the app's `values-*` folders, from AGP
   `localeFilters` / `generateLocaleConfig`, or from an explicit list in a plugin extension?
2. **Output naming.** Use Play Console locale codes (`en-US`) so the folder can go straight to Gradle
   Play Publisher / fastlane, or Android qualifiers (`values-cs`)?
3. **Pixel size.** Today `@Preview(widthDp = 1080)` produces a 1080 px image, so 1 dp = 1 px. Keep
   that, or let a density setting scale the output?
4. **Variants.** Do assets need to vary by night mode or form factor beyond what each composable
   picks itself?
5. **Where assets live.** Main source set (works today, but asset code ships in release unless R8
   removes it) or a dedicated source set?

## Run the sample

```
./gradlew :sample-app:generatePlayStoreAssets
```

PNGs appear in `sample-app/build/outputs/play-store-assets/`.

## Ticket factory (development harness)

A small Claude Code setup for working on this repo through tickets.

- **Manager:** in Claude Code, run `/manager <requirement or bug report>`. It proposes tickets, waits for your approval, and dispatches engineer agents, each in its own git worktree and branch. `/manager status` shows where things stand. Nothing is merged until you say so, and nothing is pushed.
- **Board:** `node tools/board/server.mjs`, then open http://127.0.0.1:4577. Read-only kanban; the manager starts it for you if it is not running.
- **Files:** manager rules in `.claude/skills/manager/SKILL.md`, engineer rules in `.claude/agents/engineer.md`, tickets in `.factory/tickets/` (not committed).

## License

See [LICENSE](LICENSE).
