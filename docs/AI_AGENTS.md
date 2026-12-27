# Integrate Compose Play Store Assets

Use this guide in an existing Android project to regenerate Google Play listing images from Compose UI. For screenshot regression tests, keep the project’s existing test tooling.

## Copyable prompt

> Integrate Compose Play Store Assets 0.1.0 using [the consumer guide](https://github.com/FilipDal/compose-play-store-assets/blob/main/docs/AI_AGENTS.md). Find the strongest existing Compose previews and reuse their screens, themes and deterministic fixtures. Start with one phone image, then add a second screen and a tablet layout. Localize the headlines for the app’s supported listing languages. Keep listing code out of regular builds. Run generation and the module’s existing tests separately. Inspect every PNG, fix clipping or incorrect translations in the asset wrappers, and report files changed, output paths and any remaining issues. Do not upload anything.

## Workflow

1. **Find a screen.** Search for `@Preview`, `PreviewParameterProvider`, `UiState`, sample data and theme wrappers. Trace the preview to the composable that takes state. Choose a populated state with fictional data, fixed dates and local images. Pass no-op callbacks. Avoid launching a navigation graph, DI container or live service.
2. **Check the module.** Locate its Android and Compose plugins, version catalog, source sets, flavors and string resources. Check [compatibility](REFERENCE.md#compatibility). Preserve existing plugin management and repository conventions.
3. **Install.** Follow [current setup](REFERENCE.md#current-setup) while Portal approval is pending. Once available, use [the published plugin](REFERENCE.md#after-plugin-portal-approval). Apply it in the module containing the assets. The plugin supplies the runtime and renderer. Skip manual dependency declarations, KSP and custom tests.
4. **Isolate.** Set `includeInMain.set(false)` inside `playStoreAssets { }` and use `src/playStoreAssets/kotlin` for wrappers and fixtures. Select the matching variant in Studio. Code in `src/test` or `src/debug` may be unavailable. Recreate small fixtures locally if needed. Leave production screens unchanged.
5. **Compose.** Adapt the [quick start](../README.md#2-annotate-a-preview). Use a non-private top-level function with no arguments, a unique filename stem and one explicit preview size. Match the app theme inside the template. Use `ShowcaseTemplate` for a full device or `CroppedShowcaseTemplate` for a close-up. Choose `DisplayConfig.Phone`, `Tablet7` or `Tablet10`. Use `.copy(isDarkMode = true)` for dark UI. Preview dimensions control the PNG. See [sample code](../sample-app/src/main/kotlin/io/github/filipdal/composeplaystoreassets/sample/playstoreassets/PlayStoreAssets.kt).
6. **Translate.** Use `stringResource` for headlines. Match BCP 47 tags to actual listing languages in [locales](REFERENCE.md#locales). Add listing-only strings to `src/playStoreAssets/res/values*` when isolated. Flag missing translations instead of silently accepting fallback text.
7. **Render and inspect.** Run `./gradlew :app:generatePlayStoreAssets` (Windows PowerShell `.\gradlew.bat :app:generatePlayStoreAssets`), substituting the module path. Inspect `<module>/build/outputs/play-store-assets/[flavor/][locale/]`. Compare expected and actual files. Open every image at thumbnail and full size. Check wrapping, crops, system bars, contrast, currency, RTL and personal data. Keep [validation](REFERENCE.md#google-play-checks) enabled. Run the existing unit tests separately.

If discovery fails, check the module, visibility, duplicate names and multiple preview annotations. For blank screens or resource mismatches, see [troubleshooting](REFERENCE.md#troubleshooting). Report any checks you could not run.
