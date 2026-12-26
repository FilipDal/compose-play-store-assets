# Changelog

## [0.1.0]

First public release.

### Added

- The `io.github.filipdal.composePlayStoreAssets` Gradle plugin generates PNGs from
  `@PlayStoreAsset` composables in Android application and library modules. It supports
  product flavors, the Gradle configuration cache and Android Studio previews.
- `DeviceMockup` simulates phone and tablet displays, resource qualifiers, system insets,
  status and navigation bars, and optional device frames.
- `ShowcaseTemplate`, `CroppedShowcaseTemplate` and `FeatureGraphicTemplate` provide
  layouts for screenshots and feature graphics.
- Locale-specific rendering supports translated resources, regional formatting and
  right-to-left layouts.
- Asset discovery reports invalid declarations and duplicate names. Google Play image
  checks can fail the build or report warnings.
- The `playStoreAssets` build type isolates rendering from app tests and Roborazzi
  aggregate tasks. Set `includeInMain` to `false` to keep the runtime out of normal builds.

See the [README](README.md) for examples and compatibility requirements.

[0.1.0]: https://github.com/FilipDal/compose-play-store-assets/releases/tag/v0.1.0
