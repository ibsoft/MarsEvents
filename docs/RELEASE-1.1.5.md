# MarsEvents 1.1.5 — complete built-in localization

The remaining built-in UI and scientific text now follow the selected English, Greek, Spanish or French language. Coverage includes Mars now, general and polar seasons, ROI descriptions, image titles/captions/dates, landing mission descriptions, equipment, reminders, journal reports, weather charts, campaigns, community pages, accessibility descriptions, About and download controls. All four locales have 817 matching resource entries. Original source documents, credits, proper names, machine identifiers and private user content remain unchanged. Live provider messages are labelled as original source text.

Localized catalogues are included in image/ROI/mission JSON downloads and atlas ZIP files. Rendered maps, reports and calendar reader-facing fields are localized; source coordinates, file names and event IDs are preserved. The 28 scientific chapters remain available in all four languages.

Greek terminology was reviewed following the owner's feedback: the time chapter is “Αρειανός χρόνος και εποχές”; quadrature and other potentially confusing specialist terms retain their established English wording with clear Greek explanations. Seeing is not translated as transparency. See LOCALIZATION.md for the glossary and maintenance rules.

Version code 11. Non-debuggable private release, signed with the existing installation certificate for an in-place Xiaomi update. The 6.8-second animated splash is preserved.

## Verification

- Release assembly and lint passed: 0 errors, 64 warnings.
- Five device checks passed on the reviewed release: all-language resources/catalogues; profile navigation through seasons, polar seasons, ROI notes and image details; all 28 chapters/search/source metadata; localized chapter archives; French selection and recreation.
- Four core export tests passed.
- Resource coverage and formatting placeholders match across all 817 entries in each language. Catalogue source URLs, credits, coordinates, dates and identifiers were checked against the originals. The delivered APK contains the corrected Greek time-chapter title.
- Version 1.1.5/code 11 installed in place on Xiaomi. Non-debuggable status, exact installed APK hash, preserved English app locale and successful home-screen startup verified. No app data was cleared.

SHA-256: `6886784e92e7b7e827b2861d5d841e741d30c119747da0558222f84d688252fc`

