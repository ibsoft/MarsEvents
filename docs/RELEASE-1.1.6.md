# MarsEvents 1.1.6 (12)

Invalid form entries now show an error outline and a specific explanation beneath the field. Errors are exposed to accessibility services and clear when corrected. Save checks untouched required fields and scrolls the equipment and journal editors to the first invalid entry.

Covered inputs: equipment profiles and optical values; observing-site names, coordinates, elevations, horizons and time zones; UTC/local dates including daylight-saving gaps and overlaps; journal titles, timestamps and text lengths; reminder titles, dates, lead times and quiet hours; custom night ranges and community date ranges; bounded catalogue searches.

Decimal fields accept a comma or a period. Invalid and non-finite numbers are rejected. Optional equipment fields remain optional. Long input is retained for correction instead of silently truncated. Free-text searches and user notes are not subjected to arbitrary spelling rules.

All 18 new validation messages are available in English, Greek, Spanish and French. The existing language selection and reviewed scientific terminology are preserved.

Verification: 74 core tests passed, including six validation regression tests. Five Android tests passed (equipment errors/corrections, valid save and framing, site validation, reminder validation, and localized resources/catalogues). Release build and lint passed (0 errors; 82 non-blocking warnings). Installed on Xiaomi; version, non-debuggable flag, APK hash, unchanged English language and home-screen startup verified.
