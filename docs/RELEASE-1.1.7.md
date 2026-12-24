# MarsEvents 1.1.7 (13)

- Live apparent disk diameter in arcseconds on Mars now, calculated at the card’s current time rather than the selected observing date.
- Mountains & regions: Olympus Mons, Tharsis, Elysium, Valles Marineris, Hellas, Gale/Mount Sharp, Syrtis Major and Jezero. Each entry has scientific descriptions, observation targets, a NASA image, credit, source links and downloads.
- Mars environment: soil/regolith, sand and dust storms, dust devils, magnetic fields and the atmosphere, with five more scientific images and observing guidance.
- Eight USGS/IAU feature-centre ROIs on a selectable, zoomable context map, with coordinate-system/network documentation and PNG/CSV exports. The illustrative basemap is Solar System Scope / INOVE, CC BY 4.0; markers are not image footprints or measured boundaries.
- Opposition & event alerts under More: upcoming events for three Earth years, opposition/all-event filters, individual or bulk scheduling, configurable lead time and optional quiet hours. Existing notification permission checks, snooze, dismiss, persistence and reboot/update rescheduling remain in use. Android can delay alarms for battery management.
- Localized guide text, captions and controls in English, Greek, Spanish and French. Original scientific images and source metadata remain unchanged. Includes ZIP guide/image archives, Markdown chapters and original-image links.
- Retains the 1.1.6 field-validation improvements: invalid fields show a clear explanation and an error outline; errors clear as corrected.

Verified: release assembly and lint passed; three science device tests passed, including guide navigation, event calculations, localized images/maps and archives. The corrected numeric-coordinate CSV regression passed separately. Reminder delivery, deduplication, reconciliation, snooze and dismiss passed on the emulator. Resource checks confirm 851 matching keys across four languages.

Installed on Xiaomi on 24 December 2026 with version 1.1.7/code 13, non-debuggable flags and identical installed/distributed APK SHA-256 verified. Existing data and English selection preserved. New pages were checked on the physical phone. No alerts were automatically scheduled; select them under More → Opposition & event alerts.

Final APK SHA-256: f04c490b3ca06b84eb2536b0a379b70937a8e977b501df9c231653b33bb66e16.
