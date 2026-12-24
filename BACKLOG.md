
## Current MarsEvents implementation — 2026-12-23

This section supersedes the old phase checklist below for the owner-approved Mars-only scope. The app is **not complete**. See docs/SITE-PARITY.md for every applicable reference-site function and remaining gaps.

- Working native MarsEvents app, saved sites, EN/EL/ES, original icon design and red mode.
- Offline Mars/Sun/Moon support calculations, limited independent NASA/JPL geometry checks, textured/grid Mars view, playback, zoom/pan/mirror/fullscreen.
- Multi-night planner, numerical seasonal event calendar, five surface event targets, 13 named map landmarks, illumination/transits/windows, and a zoomable multi-night timeline.
- PNG/PDF/CSV/ICS downloads, private site backup/import, selected-view PNG and cancellable GIF/MP4 animation exports.
- Optional Open-Meteo weather with model comparison, 16-day range, directional cloud sampling, private cache/staleness, cloud layers and pressure-level winds; live contract and local failure checks passed.
- Original NASA MGS magnetic map and independent region geometry; JPL Phobos/Deimos ephemerides for 2026–2027; wavelength dispersion and terminator coordinates.
- Latest native regression: seven emulator tests passed, including actual document-picker GIF save; 36 core tests with one intentionally skipped optional HTTP test.
- Still required: all unfinished parity rows, wider scientific validation, additional languages and device/accessibility/release work. Exact selected magnetic-region mask, embedded campaign content and community backend require verified sources/authorization. No signed release or publication performed.

> **Scope update:** MarsEvents is now Mars-only, by owner instruction. See [docs/MARS-SCOPE.md](docs/MARS-SCOPE.md); it supersedes the older multi-planet scope below.

# Prioritized implementation backlog

All items start Not started. Update with status, owner, issue link, actual test evidence and scientific/source blockers.

| ID | Priority | Work item | Dependencies |
|---|---|---|---|
| AC-001 | P0 | Toolchain, wrapper, dependency and license audit | None |
| AC-002 | P0 | ADRs, source registry, traceability matrix | 001 |
| AC-003 | P0 | Original theme, navigation, locales, accessibility basics | 001 |
| AC-004 | P0 | Time-scale and coordinate types, injectable clock | 001 |
| AC-005 | P0 | Ephemeris adapter and independent fixture harness | 002,004 |
| AC-006 | P0 | Manual site, location and timezone profiles | 003,004 |
| AC-007 | P0 | Tonight real altitude/twilight vertical slice | 005,006 |
| AC-008 | P0 | Room/DataStore storage, migration, privacy review | 001,006 |
| AC-009 | P0 | Jupiter system scene + disk, 2D fallback | 005,003 |
| AC-010 | P0 | Simple Jovian transit/occultation/eclipse solver | 005,009 |
| AC-011 | P0 | Event explorer, source/coverage, visibility intervals | 007,010 |
| AC-012 | P1 | Mutual phenomenon source/solver and contact verification | 010,002 |
| AC-013 | P1 | Concurrent transits and timeline | 010,011 |
| AC-014 | P1 | GRS/Oval BA/custom feature tracking and validation | 009,002 |
| AC-015 | P1 | Weather integration/cache, configurable best window | 007,002 |
| AC-016 | P1 | Mars simulator, names and phase | 005,009 |
| AC-017 | P1 | Mars campaign links/bulletins, opt-in alerts | 016,002 |
| AC-018 | P1 | Equipment profiles and optics calculator | 008 |
| AC-019 | P1 | Telescope/camera view simulator, scale/orientation | 009,018 |
| AC-020 | P1 | Journal/photos, PDF, CSV and backup/import | 008,018 |
| AC-021 | P1 | Event reminders and calendar export, sharing | 011,008 |
| AC-022 | P2 | Saturn/rings and satellite/Titan events | 005,002 |
| AC-023 | P2 | Mercury/Venus phases/elongation and planetary events | 005,011 |
| AC-024 | P2 | Lunar and solar eclipse data, local circumstances and safety | 005,002 |
| AC-025 | P2 | Lunar occultations and meteor showers | 005,002 |
| AC-026 | P2 | Search/favorites, optional widget, adaptive layouts | 011,021 |
| AC-027 | P0 gate | Final locale, contrast, TalkBack and red-mode audit | 003 onward |
| AC-028 | P0 gate | Performance, privacy, security, independent benchmarks | All shipped features |
| AC-029 | P0 gate | Build artifacts, store readiness, documentation, owner signoff | 027,028 |

## Tracking rules

Priority P0 core and release gates are mandatory; P1 is primary advanced product scope; P2 is expanded scope, released feature-by-feature after validation. If blocked by source rights, scientific data or verified accuracy, keep status Blocked and show a capability message. Do not substitute arbitrary simulations for observations. Every item needs acceptance evidence before Done. Record any specification change as an ADR and update traceability. 

### Latest verification and remaining exact-reference gate
- Added source/licence viewer and download; updated explicit licence evidence for all 146 resolved runtime components.
- Added all seasonal category toggles and event selection for filtered CSV/ICS exports.
- Added in-app EN/EL/ES language selection, tested switch/recreation on API 35; pre-33 fallback still needs a device run.
- Height-guide geometry tests and Android selected-view export checks passed.
- The application is NOT complete and NOT certified numerically identical to Planetary Events. Reference reuse is authorized; remaining scientific and release verification is tracked below. See docs/SITE-PARITY.md.

Verification of the latest incremental changes: `:core:test` reported 37 tests, zero failures/errors and one optional HTTP skip; `:app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug` passed, with zero lint errors. The revised API 35 AppTest passed in 11.969 s, including clear/select seasonal exports and the existing site/time/red-mode/recreation/surface workflow. An initial run exposed a missing wait for asynchronous preference persistence in the test; the wait was corrected and the workflow rerun successfully. Two superseded overlapping build checks were cancelled; the latest full check completed successfully. No signed release or publication was performed.

### 2026-12-24 authorized reference integration
- User confirmed permission; recorded in docs/REUSE-PERMISSION.md. Permission is no longer a blocker.
- Exact reference 522-cell selection/masks and weighted geometry replace the independent global mask. Matching night-limb band definitions and opacity now propagate to media exports.
- JPL/IAU published seasonal table, strict coverage, source-labelled fallback, four fresh independent Horizons fixtures and ten interpolation checkpoints. Fourteen published key dates, reference planning centres and preserved USGS catalogue coordinates.
- Native live COMEA calendar/polar map/cache/hypotheses/downloads and corrected finite ntfy poll (168h). Four bulletin and three ntfy live assertions passed; eight local injected HTTP cases passed.
- Native public observing map and website statistics with read-only refresh/search/downloads; official-site participation handoff. No location publication or analytics performed.
- Feature filters, single/bulk feature ICS and dual-coordinate CSV; consistent download icons.
- Remaining work is tracked in SITE-PARITY.md; do not declare complete. New native flows require final emulator verification; temporary isolated AVD created under /tmp because the main disk has about 1.6 GB free. No existing AVD or personal file was deleted.

## 2026-12-24 observatory and display implementation

- Added shared moon/orbit/shadow estimates and labelled meridians, all-hour conditions charts/PNG, 1/3/7-night playback and 168-hour animation intervals. Display numerical/red-mode assertions passed; live forecast and actual GIF/MP4 tests passed.
- Added equipment profiles/comparison/framing/CSV/JSON, private journal/photo normalization/CSV/PDF/portable JSON, opt-in single/bulk reminders with quiet hours/snooze/reboot reconciliation. Core tests/build/lint passed before the latest planner update; native workflow verification is in progress.
- Added full 273-night reference season/custom 366-night planning, per-night selection and reminder exports; 273-night device computation and selection check passed.
- NOT COMPLETE: seven additional reference languages and newer English UI localization, independent lunar elongation timing check, native download coverage, accessibility/device/reboot checks and release review.


### Mars branding and workflow verification — 2026-12-24
- Added original generated Mars artwork, native splash screen, adaptive/themed Mars launcher icons, red-mode artwork, typography, rounded copper-accented cards, navigation and compact landscape layout. See docs/BRANDING.md.
- Core suite: 58 tests, zero failures/errors, three optional HTTP simulation skips. Initial polished build/lint passed; compact-layout build and lint passed (3m 32s).
- EquipmentDeviceTest, JournalFlowDeviceTest and OnlineCityDeviceTest passed together (96.093 s). Denied notification permission test passed (0.12 s). Reboot recovery passed (0.129 s) after waiting for Android to deliver its queued boot broadcast before starting instrumentation. Previous journal photo normalization/PDF, notification delivery/snooze/cancel and full-season tests also passed.
- Every one of the 147 resolved runtime coordinates has explicit licence evidence. Artwork is illustrative branding and is separate from the scientific texture.
- Broader application completion/release is still gated by full localization, independent elongation timing and remaining accessibility/device review. No release signing or publication performed.


### 1.0.0 private-update verification — 2026-12-24
This entry supersedes the older pending lists above. Owner removed additional-language work from scope; the existing selector/settings remain unchanged. Greek bottom-navigation wrapping is fixed with Άλλα and one-line labels. New science prose remains English.
- Added current Sol/MTC and north/south seasons, seasonal expectations, searchable scientific chapters, mission landing/current-position maps and downloads, IBSoft About and optional PayPal support.
- Fixed unbounded chart background painting during home scrolling. Native pixel regression and live weather scrolling passed.
- Two independent JPL peak-time comparisons passed within 0.354 seconds; raw evidence retained. 65 core tests, no failures/errors; three optional unrelated HTTP skips.
- NASA live position contracts: 9 assertions passed; local failure simulation: 7 cases passed.
- Actual non-debuggable release APK: five native page/render/export checks passed in 34.885 s. No public/store signing or publication performed. Existing install certificate retained for data-preserving private update.
- See docs/RELEASE-1.0.md for final build/install evidence and scientific/distribution limits. Historical entries above are retained as an audit trail, not the current release status.

### 1.0.1 calendar clarification
Home now prioritizes one-based sol within the scientific Mars Year (today Sol 83 / MY39), with continuous MSD separately labelled. Published NASA PDS year-start table and four boundary tests; no approximate-year modulo. Owner correction incorporated before final handoff.

### 1.0.2 startup status
Added the requested native startup toast based on Android validated-network/captive-portal status. Online and offline cold launches visually verified on the emulator; no extra outbound request. Existing language settings preserved.

### 1.0.3 home order
Owner requested Mars now before Tonight. Home content now shows Mars now first, then the Tonight heading and observing card; the science-library link follows. Existing explorer workflow test scrolls to the relocated entry.


## Completed — MarsEvents 1.1.0 / 24 December 2026

- [x] Mars now before Tonight.
- [x] Offline polar atlas, five selectable/searchable ROI centres, hemispheric seasons and practical observing guidance.
- [x] Eight polar and six moon science chapters with sources, seven scientific images, viewers and complete downloads.
- [x] Uniform More actions; final soft-orange About button; existing language behavior preserved.
- [x] Correct version/release identity instead of stale development warning.
- [x] Unzoomed image scrolling and map-marker touch regression checks.
- [x] Non-debuggable private release installed in place on Xiaomi; package and APK hash verified.

Validation and scientific/distribution limits: docs/RELEASE-1.1.md and docs/POLAR-AND-MOONS.md.


## Completed — 1.1.1 / 24 December 2026

Per the latest owner correction, Tonight and its observing card now precede Mars now. Order verified in the release UI; version 1.1.1/code 7 installed in place on Xiaomi, without clearing data. This supersedes the earlier home-order preference.

## 1.1.3 visual refinement
- [x] Add missing spacing around page actions, cards, text and graphs.
- [x] Add offline MarsEvents splash with existing Mars image and credited spacecraft artwork.
- [x] Verify release, native navigation/exports and Xiaomi in-place installation.

## 1.1.4 multilingual science and animated splash
- [x] Translate all 279 localized string resources and register French.
- [x] Translate all 28 reference chapters and chapter downloads into Greek, Spanish and French.
- [x] Extend splash to 6.8 seconds and animate Mars, stars and orbit; respect disabled animations.
- [x] Verify French selection and recreation, release checks, and Xiaomi update.

## 1.1.5 complete built-in localization
- [x] Localize remaining UI, accessibility labels, rendered reports/maps and calendar text in Greek, Spanish and French.
- [x] Localize general/polar seasons, image metadata, ROI notes and mission catalogues, including their downloads.
- [x] Review Greek scientific terminology and retain clear established English terms per owner preference.
- [x] Complete final reviewed-APK device tests and verify Xiaomi update without changing the saved language.

## Release 1.1.6 — completed
- Added localized field-level validation across equipment, sites, dates, journal, reminders and bounded searches.
- Verified 74 core tests and five Android tests, release build/lint, and Xiaomi installation.

## Release 1.1.7 — completed
- Added live apparent disk diameter, 13 illustrated scientific guide entries and eight documented feature-centre ROIs with image, map, CSV, Markdown and ZIP downloads.
- Added opposition/event alert selection with lead time, quiet hours and saved-alert management.
- Verified four-language resources, science and reminder device tests, corrected numeric CSV regression, release assembly/lint and final Xiaomi in-place installation. See docs/RELEASE-1.1.7.md.
