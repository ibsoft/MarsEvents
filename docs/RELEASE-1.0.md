# MarsEvents 1.0.3 — private Android update

Scope: Mars-only functionality corresponding to Planetary Events, plus the owner's science, seasons, landing-location and About requests. Existing English/Greek/Spanish selector and preferences are preserved. Greek bottom-navigation “More” uses “Άλλα”; the full page heading remains “Περισσότερα”. Labels never wrap.

## Changes

- Current planetary Mars Sol Date, MTC and both hemisphere seasons on the home screen. Rover mission sols are explicitly separate.
- Four seasonal guides with polar, cloud, dust and observing context; downloadable text.
- Fourteen searchable offline scientific chapters with primary sources, chapter/full-guide Markdown and JSON downloads.
- Landing/mission catalogue, zoomable surface map, latest published NASA Curiosity/Perseverance/Ingenuity positions, mission-sol epochs and refresh/cache behavior. CSV, catalogue/position JSON and map PNG downloads. Historic unknown locations remain unknown; old rover landing points are not misrepresented as current positions.
- IBSoft / Ioannis A. Bouhras / ioannis.bouhras@gmail.com About page, exact support message and optional €4 PayPal handoff. No payment initiated during verification.
- Fixed the chart renderer painting outside its bounds during home-screen scrolling: bounded background rectangle and explicit native-canvas clipping.
- Existing authorized reference magnetic/seasonal data, globe/playback/media exports, observing planner, weather/comparison, COMEA, community, equipment, private journal and reminders retained.

## Evidence

- Core: 65 tests, zero failures/errors, three optional unrelated HTTP skips. Rover HTTP simulation test also explicitly rerun: three tests, zero skips/failures, seven injected scenarios (valid, invalid, 429, 503, redirect, timeout, oversize).
- Nine live Postman assertions passed across the three NASA position feeds. Local saved assertions and run logs retained; no cloud publication or login performed. The installed collection runner did not execute directory-form YAML requests, so the supported `postman request URL --script-post-request @file` path was used.
- ExplorerDeviceTest: two tests passed (18.513 s), covering science search/chapter, seasons, landings, About and the chart-background regression.
- Independent Horizons elongation checks: Phobos peak differs by 0.354 seconds and Deimos by 0.290 seconds at the two checked December 2026 epochs. Raw requests/replies and 30-second samples retained in docs/benchmarks/moon-peaks. This is sample validation, not a global accuracy guarantee.
- Greek navigation visually verified on API 35. Earlier portrait, landscape, large-text, red-mode, media decode, journal/photo/PDF, equipment, full-season and notification/reboot checks are recorded in prior validation notes.
- Source-link audit: 38 URLs; two obsolete NASA paths corrected. One journal DOI returns HTTP 403 to automated requests; its citation is retained as a publication identifier.

## Distribution and scientific limits

This private release is non-debuggable. It deliberately keeps the certificate of the already-installed debug-signed app to allow an in-place update preserving the owner's data. It is not a public/store signing setup; do not distribute it as a securely signed public release. No signing key is committed.

New science-guide prose is English; the owner explicitly requested no further language changes. The guide is a sourced overview, not an exhaustive record of all Mars research. NASA rover records are latest published snapshots, not live tracking. Mission dates, retrieval times and approximations are labelled. The app does not predict observable aurora from geometry alone. Native numerical results are not promised identical to the reference across every date or upstream forecast. Optional community participation, subscriptions and detailed NASA traverse routes open their official sites.

## Release-variant checks

The actual non-debuggable release APK was installed on the isolated API 35 emulator. ExplorerDeviceTest, DisplayDeviceTest and ExportDeviceTest passed: five tests in 34.885 seconds, covering new pages, bounded charts, red/normal rendering and Android PNG/PDF decoding. The live weather scroll/day-navigation/download-control check passed separately in 28.476 seconds. Android package flags confirm versionCode 2 / versionName 1.0.0 and no DEBUGGABLE flag.

The 1.0.0 release build/lint passed (4m 8s), with zero errors and 51 warnings. In-place Xiaomi installation succeeded; Android confirmed version 1.0.0, code 2, no DEBUGGABLE flag. Physical scrolling through the geometry notice and the loaded weather charts remained visible, confirming the reported blackout path was fixed. No app data was cleared.

## 1.0.1 calendar clarification

The owner correctly noted that a Martian year lasts about 668.6 sols. The earlier headline used continuous Mars Sol Date, which does not reset at year boundaries and was confusing as the primary “Sol” display. The home now shows the Mars Year and a one-based sol within that year. For 24 December 2026 this is Sol 83, Mars Year 39. MSD remains a separately labelled secondary field.

Year starts come directly from NASA PDS Geosciences Node ODE, MY24–41; no modulo of an approximate year length is used. Sol 1 begins at northern spring equinox; the last numbered sol is partial. The app returns unavailable outside the published table interval. Four calendar tests pass, including the 2026 boundary, next-sol boundary, current year/sol and out-of-coverage behavior. This is separate from rover mission sols.


## 1.0.2 startup connectivity notice

At startup, after the initial data load, a native Android toast reports validated internet availability, a Wi-Fi captive-portal sign-in requirement, or unverified/offline connectivity. It reads Android ConnectivityManager and does not send an extra probe request or location. ACCESS_NETWORK_STATE is a normal Android permission without a runtime prompt. The toast is shown once per process startup, not repeatedly on screen rotation or foreground switching. New message resources support the existing EN/EL/ES locales; language preferences and selector are unchanged.

Online and airplane-mode cold launches were visually checked on the isolated API 35 emulator; both displayed the correct message and the offline home continued to work. Emulator connectivity and locale were restored after testing. Captive-portal detection uses Android's network capability; no real captive portal was used for this check.

## Final installed artifact — 24 December 2026

MarsEvents 1.0.2 (versionCode 4) installed successfully with `adb -s INIBCY5XY9AYM7DI install -r`; package flags contain no DEBUGGABLE flag. Launch returned Status: ok. Existing data and phone language settings were preserved; no uninstall, data clear, physical-device fixture injection, or phone network-setting change occurred.

Final release assembly and lint passed in 1m 17s, zero lint errors. The last full core suite reported 66 tests, zero failures/errors, four optional HTTP skips; rover simulation was separately run with all three tests and seven HTTP cases passing. The calendar-adjusted release passed both ExplorerDeviceTest checks in 14.72 s. Online/offline startup toasts were checked on the actual release in the isolated emulator; the shortened Greek toast is fully readable, and the Greek navigation label is one line. The final APK and SHA-256 file are in the delivery outputs.

The completed scope is the private Mars-only app update and requested fixes/features. Public store distribution, exhaustive scientific knowledge, complete equality for every ephemeris date, additional languages and certification across all Android devices are not claimed.

## 1.0.3 home-page order

The home content now shows Mars now first, followed by the Tonight heading and observing card. The science/seasons/landings entry follows the Tonight card. Shared site/time controls remain above the content. The release layout was visually checked on API 35.
