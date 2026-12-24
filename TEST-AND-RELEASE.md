# Quality engineering and release checklist

## Test matrix

| Area | Required tests |
|---|---|
| Build | Clean checkout, Gradle wrapper, assembleDebug, unit tests, lint; device instrumentation where available |
| Astronomical engine | Independent fixed reference data, matched coordinate/time assumptions, contacts, phase, angular diameter, altitude, no rise/set, twilight, date and longitude boundaries, grazing cases, uncertainty and coverage |
| Time zones | Europe/Athens DST changes, UTC, America time zones, ±180° longitude, cross-midnight local event list, leap-second model bounds |
| Jupiter | All four moons, transit/eclipses/occultation classification, contact ordering, overlapping intervals, shadow direction, GRS/Oval drift and system conversion |
| Mars/Saturn | Orientation, terminator, central meridian, apparent size, ring tilt where supported, unavailable source handling |
| Optics | mm/µm conversion, Barlow/reducer, FOV, sampling/binning, invalid values, mirror/rotation, telescope view angular scale |
| Weather | Mock response, missing fields, stale data, time indexing, offline, rate-limit and timeout, user location consent |
| Reminders | Permission denied, reboot/reconcile, DST, past event, duplicate scheduling, reminder cancellation, different observing sites, best-effort delivery |
| Data | Schema migrations, process death, backup/import, collision strategy, large/corrupt attachment, no permission, export openability, CSV escaping and ICS UTC/stable UID |
| UI | Each destination, no-data/offline/error, night red scope, font scale, TalkBack, portrait/landscape/tablet, back stack |
| Privacy | No personal data in release logs, manual location workflow, photo picker, user-controlled sharing, no unnecessary permissions or SDK tracking |
| Performance | Startup, memory, frame jank, battery in simulator, cancellation, scroll, long range event query, low-end device |

Use synthetic fixtures for algorithm edge cases and independent authoritative fixtures for accuracy. Keep source metadata and exact reference settings. Tests should fail on meaningful physics/geometry regressions. Use screenshot regression for UI where feasible. Maintain device list with API/OS, GPU, RAM, locale and actual status. Suggested coverage: oldest supported Android version, midrange and current stable Android, at least one lower-memory physical device, one tablet emulator, portrait and landscape, EN/EL/ES. No invented measurements. Record exact benchmark device and median/p95 durations. Starting performance goal: smooth interactions with no UI-thread ephemeris/network work; profile startup and frame pacing before attaching numerical promises.

## Security and privacy

No required account, no tracking, no default background location. Request coarse/fine only if user chooses GPS; manual coordinates always available. Request notification permission when an alert is created; explain limitations. Calendar/share intents and scoped storage; no blanket calendar read or write permission if intent suffices. Photo Picker or document access, metadata removal on share option, report site redaction. Default user data stays on device; verify OS backup policy, provide explicit export/import. No misleading “encrypted database” claim without actual encryption/key-management review. Document forecast/geocoding transmissions and campaign link navigation. Protect imported files against malformed or oversized data and use safe parsing, no dynamic code execution. Verify each dependency license and security update posture.

## Release gate

- Build and tests truly passed and test report checked into docs.
- Each released event type has source provenance, valid date range and benchmark summary.
- Unsupported capabilities are disabled or plainly disclosed; no fabricated data.
- Translation review and real-device accessibility check complete.
- Offline smoke test with fresh install plus any explicitly downloaded packs.
- App name/trademark, original icon, licensed textures/campaign content, third-party notices and data distribution rights reviewed.
- Privacy policy accurate to actual app behavior; Play Data Safety answers and target SDK rules verified against current official Android/Play documentation.
- Review location and notification permissions, backup, battery, exact alarm policy, solar-observation guidance and external service terms.
- Current dependencies locked, reproducible build instructions available, no secrets or signed proprietary files in Git.
- Debug APK verified installable if delivered. Release AAB produced with approved secure signing process only; never commit signing keys/passwords or publish automatically.
- Provide owner-facing release notes, known limitations, validation report, screenshots, support contact placeholder clearly marked for owner to fill, and migration/rollback strategy.
