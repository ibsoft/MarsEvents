# MarsEvents 1.1.0 — installed private release

Updated the Xiaomi 2412DPC0AG in place on 24 December 2026. Android reports version 1.1.0, code 6, with no DEBUGGABLE flag. Installation and activity launch succeeded. The installed APK's SHA-256 matches the delivered APK. No uninstall, app-data clear, phone language change, or physical-device test fixtures were used.

## Included in this update

- Mars now appears before Tonight on the home page.
- Polar atlas: north/south MOLA terrain maps, zoom/pan/reset, five selectable and searchable regions, current hemisphere season and solar longitude, observing guidance for every season, and eight searchable science chapters.
- Phobos and Deimos: six searchable chapters covering physical characteristics, orbits, surface geology, origins, exploration and observing.
- Seven credited scientific images with acquisition/publication information, source links, full-screen viewers and JPEG downloads. Complete section ZIPs, Markdown/JSON guides, annotated map PNGs and ROI CSV/JSON are available through Android's Save dialog.
- More uses matching full-width action buttons with consistent icons and dimensions. About is the final item and is highlighted in soft orange, with a red-only night-mode equivalent. Existing language choices and behavior are preserved; the selector received the same button styling.
- The obsolete development-build warning is now conditional on the actual debug flag. This installed release displays its version and private-release status.
- Unzoomed maps and images allow normal vertical page scrolling. Dragging pans a zoomed image; Reset restores the full view and scrolling.

The previously delivered calendar correction, startup connectivity toast, bounded weather-chart scrolling, landing explorer, science library, seasons, About/PayPal page, observing planner, moon predictions, globe/media exports, weather, community tools, equipment, private journal and reminders are retained.

## Verification

- Core: 68 tests, zero failures/errors; four optional HTTP tests skipped. New polar-projection tests check poles, cardinal meridians, hemisphere rejection and a named region's quadrant.
- Five existing release UI/rendering checks passed (ExplorerDeviceTest, DisplayDeviceTest, ExportDeviceTest). The final two AtlasDeviceTest checks passed in 27.662 seconds, including actual finger swipes, plotted-marker taps, chapter search, image viewing, both archive contents and Android's Save flow. Seven unique device checks passed across these runs.
- The saved polar ZIP was pulled back from Android and verified: 14 readable files, both annotated maps, five ROI records, 24 source-map tile records and image bytes matching the recorded source hashes.
- Final release assembly and lint passed in 1 minute 28 seconds: zero lint errors, 52 warnings. The subsequent test-only build passed in 2 seconds.
- North and south atlas screens and the uniform More actions/About highlight were visually inspected on the emulator.
- Installed-package identity and non-debuggable flags were checked on the Xiaomi; its APK hash matched the tested release exactly.

An initial UI-test locator matched both the background home list and the foreground dialog; it was corrected. A native touch check found the unzoomed image intercepting page drags; the gesture handling was fixed and covered by the final regression check. No unresolved failures from these checks remain.

## Scientific sources and scope

Maps use [NASA MGS/MOLA data distributed by ASU](https://mars.asu.edu/data/mola_color/). Named-region centres use the modern MOLA planetocentric, east-positive coordinates in the [USGS Gazetteer](https://planetarynames.wr.usgs.gov/). Moon profiles reference [NASA](https://science.nasa.gov/mars/moons/), [JPL satellite elements](https://ssd.jpl.nasa.gov/sats/elem/), ESA and JAXA. Each chapter/image has its specific source links and credits in the app and downloads.

Maps show historical terrain elevation, not today's ice coverage. Source gaps beyond 88° latitude are masked. Markers are centres, not feature footprints or predicted active regions. Tiny polar structures and moon surface details are labelled spacecraft-scale targets. Seasonal notes are tendencies; viewing geometry, clouds, dust and seeing affect observability. Origins and disputed radar interpretations are described as uncertain.

New reference prose remains English, following the owner's instruction not to change language behavior. This is a curated scientific guide, not every published Mars result. The private release retains the existing app certificate to preserve the owner's data; public/store signing and publication are outside this update.

APK SHA-256: `b0ed502e7ec3125ca0c8c1848e0e3a20e4a56ae0bf3d31db91a4f00bdc694e15`
