> **Scope update:** MarsEvents is now Mars-only, by owner instruction. See [docs/MARS-SCOPE.md](docs/MARS-SCOPE.md); it supersedes the older multi-planet scope below.

# Phased development plan

Use milestones, not arbitrary calendar promises. Estimated effort for an experienced Android developer with astronomy expertise is several months, especially if specialized ephemerides and scientific-grade validation are developed rather than imported. Codex speeds implementation, not independent validation or legal/licensing review.

| Phase | Deliverable | Exit gate |
|---|---|---|
| 0 — discovery and skeleton | Repository, toolchain, original design tokens, navigation, official source/license audit, engine spike, first Tonight slice | Fresh build and unit test pass; real Sun and Jupiter altitude at manual site and known instant matches benchmark within documented first-slice tolerance; no external service required; decisions recorded |
| 1 — core astronomy | Time, coordinates, horizon, twilight, site profiles, localization and offline engine | Edge-case tests including DST, polar locations and longitude wrap; source/accuracy registry; Android device renders real data |
| 2 — Jupiter MVP | Globe/schematic system, simple and shadow transits, occultations, Jupiter eclipses, visibility, timeline | Independent position and contact benchmarks passed; event geometry and orientation tested; unvalidated phenomena marked unsupported |
| 3 — advanced Jupiter | Mutual phenomena, simultaneous events, GRS/Oval BA/custom feature tracking, export | Seasonal or predictive data rights verified; matching event IDs, uncertainty and coverage; repeatable benchmark report |
| 4 — weather and planning | Forecast adapter, cloud layers, upper air if available, best window, filters, cached status | Mocked API tests; verified terms and real sample; offline fallback and stale labels; no unsupported weather fields |
| 5 — Mars | Phase/globe/surface markings, local visibility, campaign bulletin and subscription adapter | Source provenance; central meridian and orientation fixtures; stale bulletin and opt-in behaviors tested |
| 6 — observatory | Equipment calculator, eyepiece/camera simulator, observation journal, report/backup/export | Numerical optics tests; image orientation/fov tests; local privacy; tested report and backup round trip |
| 7 — wider solar system | Saturn, Mercury/Venus, lunar and solar events, occultations, meteor showers | Each type has separate valid coverage, source and independent accuracy checks; implement capability gating rather than unsupported claims |
| 8 — alerts and refinement | Notifications, calendar, widget if viable, full language review, responsive design | Permissions denied/accepted, reboot reconciliation, DST, alert deduplication, TalkBack, red mode, keyboard and landscape |
| 9 — release readiness | Real device matrix, profiling, privacy/legal review, Play policy check, documentation and reproducible artifacts | No release-blocker defects; no unlicensed content; offline smoke test; release signing procedure documented; owner approves release |

## Scope management

First usable beta: phases 0–2 with manual sites, offline visibility and Jupiter simple phenomena. Next beta: phases 3–6. Production v1: only features independently validated and licenses approved, including weather and alerts when available. Wider solar system features may ship in stages instead of silently degrading accuracy. No requirement to fabricate unsupported event data to meet a milestone.

## Per-phase process

Create a short implementation plan and acceptance checklist. Work in a dedicated branch if the owner agrees. Add source/tests together and preserve existing data using migrations. Run Gradle tasks discovered in repository; typical tasks include `./gradlew assembleDebug test lint` and connected tests when a device is available. Record exact commands and output status, fixture provenance, dependency changes and assumptions. Update the backlog with blocked/verified status. Request owner review before integrations requiring credentials, significant new network use, licensed data procurement, signing or publishing.

## Definition of done

Every visible feature has genuine working state, loading/empty/error/offline behavior, localizations, semantics, test coverage and scientific limitations documented. Build is reproducible and no placeholder/mock data reaches release. Measurements are sourced. No claims of accuracy beyond tested coverage. No known critical defects or missing license notices. Preserve a clear route to roll back data migrations and app releases.
