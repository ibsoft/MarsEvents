# MarsEvents localization

Supported languages: English, Greek, Spanish and French. Keep the existing Profile/More language selector and Android locale behavior. User-authored observations, equipment names, places, source URLs, proper names, original credits, licence documents and raw provider messages must not be silently rewritten. Live provider messages are explicitly labelled as original messages. Machine-readable field names and persisted event/state identifiers stay stable.

UI resources live in `values`, `values-el`, `values-es` and `values-fr`. `complete_ui.xml` contains the remaining UI, accessibility and rendered-export labels; `extra_ui.xml` contains localized display values for model identifiers and descriptions. `AppText` supports callbacks, notifications and bitmap/PDF rendering outside composition, retaining only application context and resolving the current locale on every call. Compose screens are recreated by the existing language selection mechanism; translated seasonal lists are getters rather than process-lifetime snapshots.

Scientific text and catalogues live in `assets/i18n/{el,es,fr}`. `scienceAsset` resolves the selected locale for chapters, images, polar regions and mission catalogues. Images themselves and original provenance are unchanged. JSON/Markdown/ZIP downloads use these same translated catalogues. Source hashes, coordinates, dates, scientific values and file names must match the originals.

## Greek wording preference

Use natural, clear Greek explanations. When a specialist translation is ambiguous or sounds like a literal dictionary substitution, retain the established English technical term. Do not mix Greek and Latin look-alike letters within a word.

The time chapter is **Αρειανός χρόνος και εποχές**, not “Sol, ρολόγια και εποχές”. Retain **sol**, **Mars Sol Date**, **MTC**, **quadrature**, **maximum elongation**, **ephemeris**, **seeing**, **albedo**, **binning**, **central obstruction**, **terminator** and **dust fans** where they are clearer. Quadrature descriptions explain the 90° geometry in Greek. Do not equate seeing with atmospheric transparency. Prefer **διαστήματα παρατήρησης** to literal “observing windows”, and **σκάφη προσεδάφισης** to awkward lander wording. Review surrounding grammar whenever retaining an English term.

## Checks

`FullLocaleDeviceTest` checks resource formatting, catalogue completeness, scientific/source preservation, localized archive metadata and real profile-driven navigation through general seasons, polar seasons, ROI notes and image details in Greek, Spanish and French. `ScienceLocaleDeviceTest` checks all 28 chapters, search and chapter archives. `LocaleDeviceTest.frenchSelectionSurvivesRecreation` checks persistence after activity recreation. Core `ExportTest` covers calendar/CSV formats.

Every locale must have the same resource keys and placeholders. Preserve calendar UIDs and RFC 5545 escaping/folding when translating reader-facing calendar fields. Keep source documents and private user content separate from translated application copy.

## Release 1.1.7 additions

All four locales contain 851 matching string keys with matching positional placeholders. The eight mountains/regions and five environment entries in atlas/landforms.json and atlas/environment.json have localized descriptions and captions; scienceAsset resolves their translations under assets/i18n/{el,es,fr}/atlas. Image hashes, source credits, coordinates and dates are identical across languages. ScienceAdditionsDeviceTest verifies localized guides, images, archives and ROI export data.
