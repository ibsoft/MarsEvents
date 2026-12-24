# MarsEvents 1.1.4 — multilingual science and animated startup

French is available as Français in the existing selector and Android app-language settings. All original 279 localized resources have French translations. New scientific-reader labels have English, Greek, Spanish and French resources. Existing language behavior and preferences are preserved.

All 28 reference chapters (14 Mars, eight polar and six moon chapters) are bundled in Greek, Spanish and French as well as English. Titles, summaries and bodies use the effective selected locale. Search is accent-insensitive. Chapter Markdown, library JSON and atlas Markdown/JSON/ZIP downloads contain the selected-language chapters; polar guide seasonal appendices are also translated. Stable chapter IDs, original source URLs, dates, numeric values and paragraph counts are preserved. Other pre-existing hardcoded screen prose, image captions, map annotations and source documents retain their original text.

The automatic splash lasts 6.8 seconds, four seconds longer than before. Orbital accents rotate, Mars gently moves and stars pulse. Motion is disabled when Android animations are disabled. The Mars image and all four mission images remain; there is no IBSoft label or Close button on the splash. Startup notices remain offline-only.

This non-debuggable private release uses the existing device-installation certificate for in-place upgrades; it is not a Play Store signing release.

## Verification

Release assembly and lint passed (0 errors, 57 warnings). Three device tests passed: all-locale chapter/search/source coverage, localized atlas archive contents, and French selection/recreation with chapter search. Splash frames confirmed visible motion and automatic transition. Version 1.1.4/code 10 installed in place on Xiaomi; non-debuggable package, exact APK SHA-256 and foreground Tonight/Mars now screen verified. Existing app data retained.

SHA-256: `a3f8a593ad03660f44c1f4035a9cb8c65e2df6f15ac0ab49ee5e55ea441cdb34`
