# MarsEvents foundation verification — 2026-12-23

Scope superseded by owner: Mars-only. Build command: `./gradlew assembleDebug :core:test lint assembleDebugAndroidTest --write-locks` — SUCCESS (81 tasks). Core: 8 tests, 0 failures. Emulator API 35 (1080×2400): `adb -s emulator-5554 shell am instrument -w org.marsevents.test/androidx.test.runner.AndroidJUnitRunner` — OK, 1 UI test. Manual site, known Mars altitude, red toggle and Activity recreation exercised. No physical device altered.

Independent Horizons positions: 4 sites × Sun/Mars = 8 cases, maximum sky separation 0.051704 arcmin, predeclared limit 1 arcminute. Fixtures in `core/src/test/resources/horizons.csv`; exact requests, original output, ephemeris and frame settings under `docs/benchmarks/horizons/`. This sample does not validate the full 2000–2050 engineering range.

Subsequent geometry tests: 4 geocentric epochs, central-meridian discrepancy <=0.025258 degrees and pole position-angle discrepancy <=0.000432 degrees; diameter differences <0.001 arcsec in these cases. `MarsTest` also checks projection basis and missing-data window behavior. All 11 current JVM tests passed before simulator UI integration. Numeric metrics must be regenerated if models change.

Initial build failures were fixed: Compose requires compile SDK 37.1 or later (selected installed 37.2); explicit Target imports avoid the Kotlin annotation collision; DST overlap rejection now handles null offsets; API-27-only style attribute removed for min API 26. No lint baseline hides errors. Remaining lint warnings include dependency update advisories and UT1 spelling false positives.

Visual review found default non-red Material container colors despite a successful red-mode functional toggle test. All red-mode container/foreground roles were corrected; updated screenshot verification is pending. Human language review, TalkBack, API 26/current API devices, tablets, landscape and profiling remain release gates. This is a development app, not feature-parity or release completion.
