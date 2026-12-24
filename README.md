# MarsEvents

Mars-only native Android observing planner, implemented in Kotlin and Jetpack Compose. Former project name: AstroChronos. The original starter specifications are retained; the owner’s Mars-only scope supersedes their multi-planet requirements.

**Version 1.0.3 — private Android release update.** The feature-by-feature implementation and validation limits are recorded in [docs/SITE-PARITY.md](docs/SITE-PARITY.md). Do not interpret displayed geometric visibility as an aurora forecast.

## Implemented

- Local observing sites, offline GeoNames city search, explicit online search with a private cache, explicit device-location request, UTC/site-local time editing and DST handling.
- Mars/Sun altitude, twilight, multi-night planning, seasonal events, category filters and selected-event exports.
- Mars globe and coordinate schematic, telescope orientation, surface landmarks, playback, selected-view images, GIF and silent MP4.
- Independently sourced NASA MGS magnetic map and illustrative altitude guides, with explicit model limitations.
- Offline Phobos/Deimos positions and elongation planning for 2026–2027 using NASA/JPL Horizons tables.
- Opt-in Earth weather, ten model choices, comparison, directional cloud sampling and offline cache.
- CSV, ICS, PNG, PDF, site backup/import, sharing, red mode and EN/EL/ES language selection.
- Equipment profiles and scaled Mars framing, private observation journal with normalized photos and PDF reports, opt-in reminders with quiet hours and snooze.
- Native COMEA campaign calendar and polar map, public observing-site map and visit statistics, with downloads and explicit official-site participation handoffs.
- Original Mars splash artwork, adaptive/themed Mars launcher icons, copper-on-dark interface and red observing mode.
- In-app source and licence notices with a downloadable text copy.
- Startup internet-status toast, with offline operation preserved.
- Current Mars Year/sol and separately labelled continuous Mars Sol Date/MTC, both hemisphere seasons and seasonal expectations.
- Searchable 14-chapter scientific guide, landing locations/latest published NASA rover positions, and map/data/text downloads.
- IBSoft About page with email and optional €4 PayPal support link.

## Build and verification

Use JDK 17 and the Android SDK specified by `app/build.gradle.kts` (currently compile SDK 37.2, minimum Android API 26). Set `sdk.dir` in the local, untracked `local.properties`, or configure the SDK through Android Studio. The Gradle wrapper and dependency locks are included. Initial dependency resolution requires network access.

```sh
./gradlew :core:test :app:assembleRelease :app:lintRelease
./gradlew :app:assembleDebugAndroidTest
```

The private release APK is written to `app/build/outputs/apk/release/app-release.apk`. It is non-debuggable and retains the existing debug signing certificate solely to update the owner’s installed app without data loss. It is not a public/store distribution signing setup. See docs/RELEASE-1.0.md. Install and run instrumentation tests only on an explicitly selected dedicated emulator; some tests assume a clean app with synthetic public fixture sites. Live provider and location tests are opt-in. Never clear a real user’s app data to run the fixture workflow.

Core tests cover independent astronomical fixtures, geometry, time, exports and weather decoding. The normal suite includes optional HTTP tests that are skipped without their local simulations. Android tests cover selected real UI, persistence, rendering, media decoding and document-picker flows. Passing these tests does not establish accuracy over the entire 2000–2050 input interval, all devices, or all weather models.

## Sources and limitations

See [docs/sources.json](docs/sources.json), [docs/runtime-dependencies.json](docs/runtime-dependencies.json), and the method documents under `docs/`. Third-party assets and attribution are bundled with the app. Weather requests are explicit and use the provider’s terms; the free Open-Meteo endpoint is for non-commercial use. Core astronomy, saved sites and bundled maps work offline. No account, analytics or automatic observing-site publication is included.

User-confirmed reference reuse permission is recorded in `docs/REUSE-PERMISSION.md`. The exact selected magnetic cells and weights, seasonal interpolation table, key dates and reference planning centres are integrated with source labels. Scientific limits and validation evidence are recorded in [docs/RELEASE-1.0.md](docs/RELEASE-1.0.md). Existing language settings were preserved at the owner’s request.

## Project documents

`AGENTS.md` provides repository instructions. `MASTER-PROMPT.md`, `DEVELOPMENT-PLAN.md`, `SCIENCE-AND-DATA.md`, `DESIGN-SYSTEM.md`, `ARCHITECTURE.md` and `TEST-AND-RELEASE.md` preserve the original project specifications. `docs/ORIGINAL-STARTER-README.md` preserves the initial starter instructions.
