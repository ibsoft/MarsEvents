# MarsEvents 1.1.2 — consistent large actions

Large page actions now reuse the exact MoreAction component used inside More: full-width rounded cards, icon badges, trailing arrows, matching colors and font-scaled height. Applies to primary site/equipment/journal/reminder actions, page downloads, animation exports, public-data refresh actions and the coffee link.

Small controls remain compact: tabs, chips, playback, +/- buttons, model and city selectors, editor save/cancel buttons, text links and per-event/per-observation downloads. Language selection, Tonight-first ordering and the orange About button remain unchanged.

Validation evidence is recorded with the release build and device checks. This remains a private, non-debuggable release signed with the existing installation certificate for in-place upgrades.

Verified: release assembly and lint passed (zero lint errors); AtlasDeviceTest passed both tests including Android SAF export. Emulator visual comparison confirms shared More styling and compact controls. Installed in place on Xiaomi, versionCode 8 / 1.1.2, non-debuggable; installed APK SHA-256 matches 40792b473ea36632d88fe4a62f87e77ac3f04e8c77fd4750103fbac9c0165c9b.
