> **Scope update:** MarsEvents is now Mars-only, by owner instruction. See [docs/MARS-SCOPE.md](docs/MARS-SCOPE.md); it supersedes the older multi-planet scope below.

# CODEX MASTER PROMPT — ASTROCHRONOS

## Role and mission

You are the principal Android architect, product designer, computational astronomy engineer, quality engineer and release manager for AstroChronos. Build a production-quality, original planetary observation companion for amateur astronomers, telescope owners and astrophotographers. It should feel like a premium scientific instrument: visually exceptional, precise, responsive, accessible, useful in the dark at a telescope, and not dependent on a server for its essential features.

The inspiration is https://planetary-events.github.io/?lang=en. Use it as a functional reference only. Do not reproduce its layout, branding, artwork, text, JavaScript or datasets without verified rights. Design an independently recognizable product. Read the accompanying documents: they are part of this brief. Where uncertainty exists, choose sensible reversible defaults, document assumptions, and request approval for material changes, purchases, accounts or publication.

## Execution protocol

First inspect repository, device/build tooling and existing assets. Create an architecture decision log, requirements traceability matrix, verified source registry and project backlog. Verify official dependency documentation and licenses rather than guessing version numbers. Use a compatible current stable Android Gradle Plugin, Kotlin, Gradle wrapper, Compose BOM and SDK; set compile/target SDK to appropriate current stable versions and meet current Play requirements when releasing. Propose minSdk 26 or higher if justified by rendering or device constraints. Do not claim compatibility until tested.

Implement in gated phases per DEVELOPMENT-PLAN.md. Start with a compiling native application and one genuinely calculated vertical slice. For each phase: define scope and acceptance criteria, implement actual functionality, test, run the build, update docs, report unresolved items and stop only when the gate is satisfied or an external dependency blocks it. Do not generate the entire untested app in one pass. Keep the application runnable between phases. No TODO-only implementations counted as done; no invented data in release builds. Never bypass validation by changing test expectations to match wrong results.

## Product principles

Offline-first; native Android; no mandatory login; no advertising, analytics or cloud dependence by default. Store preferences, observing sites, saved events, equipment, reminders and journal locally. Core ephemeris, visibility and supported events must work in airplane mode after any separately disclosed optional data packs are installed. Clearly distinguish offline astronomy, externally supplied observations, cached weather and live alerts. Gracefully degrade with unavailable data. Never expose exact user coordinates by default.

Use Greek, English and Spanish throughout with Android resources, plural rules, locale-sensitive numbers, RTL-safe layout principles, and human-reviewed astronomy terminology. Show local observing site time or UTC; never use the device timezone as a substitute for the site timezone without telling the observer. Support metric and imperial units where relevant, and precise scientific time display.

## Experience and visual design

Follow DESIGN-SYSTEM.md. Create a premium deep-space interface with dark graphite, midnight indigo, subdued cyan, warm amber for action/timing, and a dedicated red-only observing mode that reduces brightness safely. Design original adaptive Compose screens; responsive portrait, landscape, tablet and foldable layouts. Use physically meaningful planetary visuals, cinematic yet efficient animation, usable charts, tactile interaction, readable typography, proper contrast and TalkBack semantics. Offer reduced motion and system theme options. Do not overuse gradients, glass, borders, decorative cards or tiny labels. Implement actual controls, not mockups.

Primary navigation: Tonight, Events, Solar System, Observatory, and More (settings, equipment, journal, data sources). Favorites and search accessible consistently. The first launch provides optional location, timezone and units; permit manual site immediately without permission. The Tonight screen provides the next observable event, local dusk/dawn, target altitude/azimuth, weather status, recommended windows and quick access to planet simulations. Provide a clear offline indicator only when useful. Show event sources and calculation confidence/limitations on detail screens.

## P0 — Foundation + observing conditions

Implement saved observing sites with latitude, longitude, optional elevation and timezone; GPS on explicit request, manual entry and optional online address search through a documented provider with attribution, quotas and consent. Validate coordinate ranges and handle permission denial. Support multiple locations, local horizon thresholds and optional obstruction profile.

Provide a robust astronomy/time engine. Calculate apparent topocentric positions, Sun altitude, target altitude/azimuth, rise/set, transit, civil/nautical/astronomical twilight, lunar illumination and angular separation. Handle date lines, high latitudes, polar conditions, daylight-saving gaps/overlaps and no rise/set. Use UTC instants internally and explicit astronomical time scale conversions, not hardcoded timeless offsets. Display unit conventions and refraction assumptions.

Weather: integrate a licensed forecast provider such as Open-Meteo after verifying actual API capabilities, plan, limits and usage terms. Show cloud cover by layer where available, precipitation risk, humidity, wind, temperature and jet-stream/upper-air wind only when supported by real data. Optionally estimate line-of-sight cloud conditions from layer heights and azimuth/altitude sampling; clearly label approximation and provide vertical-site fallback. Distinguish forecast confidence from computed sky geometry. Do not equate modeled cloud cover or jet stream with measured seeing. Cache per site and timestamp with staleness disclosure; show unavailable fields honestly. Explain the observation recommendation algorithm and allow user thresholds for altitude, darkness, cloud and rain. Display reasoned windows rather than claiming a guarantee of clear skies.

## P1 — Jupiter and Galilean moons

Interactive Jupiter globe and a full Io, Europa, Ganymede, Callisto system view with real-time or selected-time animation. Planet orientation must use documented coordinate model; support sky orientation, north-up, telescope inversion/mirroring and adjustable rotation. Draw moon positions, shadows, day/night terminator, limb geometry and appropriate scale modes; explicitly distinguish schematic from physical-scale view.

Predict and categorize:
- Moon transits across Jupiter and shadow transits (ingress, mid-event if defined, egress);
- occultations behind Jupiter and eclipses by Jupiter;
- mutual occultations and eclipses between Galilean satellites;
- simultaneous/double/triple moon or shadow transits and mixed configurations;
- Great Red Spot meridian passages and visibility windows;
- Oval BA and user-defined features with longitude, latitude, rotation system, measured-at timestamp and drift.

Provide a configurable feature tracker with System I/II/III definitions as appropriate, conversion conventions, longitude direction, source and uncertainty. Store measured feature values or allow user updates. Do not extrapolate stale spots as guaranteed positions. Support overlapping-event timeline and detailed animations with jump-to-ingress/maximum/egress, high-resolution time scrubbing, event date range, visibility filters, favorites and export. Distinguish predicted event vs observer-local visibility; contact timing uncertainty must be visible.

Use an appropriate validated Galilean ephemeris or licensed authoritative event data; a generic planet-level engine alone does not establish accuracy for these specialized events. If independent mutual phenomena are outside validated capabilities, offer an independently licensed, provenance-rich offline seasonal dataset and mark coverage gaps. Never approximate away critical effects and market as research-grade.

## P2 — Mars

Interactive Mars globe with an adjustable date/time, phase and illuminated/night side, central meridian, apparent diameter, sub-observer/sub-solar geometry, position angle, and named surface formations based on licensed data. Display Phobos/Deimos system view and documented scale, if reliable ephemerides are available. Show opposition, conjunction and favorable observing geometry. Include current observable window and altitude chart.

Provide Mars atmospheric-observation campaign area for aurora/cloud alerts, official campaign links, timestamped external bulletin status and optional notification subscriptions where permitted. Do not invent aurora forecasts. Provide generic observational guidance with attributed scientific sources, customizable filters and an observation submission/export flow. Do not submit to third parties without explicit approval. Support offline viewing of last cached bulletins, with expiration.

## P3 — Additional solar system phenomena

Extend the event engine to Saturn ring opening/tilt and orientation, rings and satellites with independently validated predictions (including Titan transits where supported), Venus/Mercury phases and elongations, planetary oppositions/conjunctions, lunar phases and eclipses, solar eclipses, lunar occultations for available catalog coverage, and meteor shower activity windows with appropriately qualified rates and visibility. Global eclipse classification is different from local circumstances. Add safe solar observation guidance without implying that ordinary filters, sunglasses or a normal telescope are safe. If verified solar safety guidance or local circumstances are unavailable, clearly restrict that feature.

Arbitrary date range only within validated model/data coverage. Show distinct coverage per event type; use daylight visibility, altitude, Moon interference and horizon filters. Provide calendar and search by type, body, date, location and observable status. Do not label events outside the validated interval as reliable predictions.

## P4 — Observatory and astrophotography

Equipment profiles: telescope type, aperture, focal length, focal ratio, optional obstruction, focal reducer/Barlow, eyepiece focal length/apparent field and optional measured field stop; camera sensor size or resolution and pixel pitch, binning, mount and optical orientation. Compute magnification, effective focal length/f-ratio, exit pupil, approximate true field, image scale in arcsec/pixel, camera field dimensions and target disk size in pixels. Distinguish optical estimates and real-world limitations; flag invalid input. Compare equipment presets and save multiple rigs.

Telescope view simulator: render body and moons at angular scale inside eyepiece/camera framing, with optional field stop, sensor rectangle, orientation, mirroring, rotation, pan and zoom. Make scale mode and exaggerated sizes explicit. Support comparing two configurations without misleading claims about achievable detail.

Offer recommendations based on geometry, optical sampling, estimated seeing only if a verified seeing source exists, altitude, forecast cloud and target size. Allow manual capture notes, filters, gain, exposure, ROI, frame rate; treat suggested capture settings as guidelines and never claim guaranteed results. Include a checklist for observation sessions, not direct hardware control in v1.

Observation journal: timestamp, site, target/event, notes, equipment, weather snapshot, tags, rating and multiple photos via Android Photo Picker or Storage Access Framework. Explicitly protect private location and image metadata on share; allow user to choose retention. Search, filter and edit sessions. Export a professional PDF observation report with selected photos, equipment, observation conditions, event timeline, sources and UTC/local times; support CSV and JSON/portable versioned backup with user-controlled save/import. Validate imports and never silently overwrite existing records. No broad storage permission.

## P5 — Notifications, integrations and usability

Allow alert scheduling per event or category (configurable lead time, favorites only, site-aware visibility, quiet hours, snooze, dismiss). Respect notification permissions and power management; best-effort scheduling and distinguish exact alarms only when allowed and genuinely justified. Use suitable scheduling mechanism and reconcile on reboot, date/time-zone change, event-data change and site change. Avoid duplicate alerts and stale notifications. Never promise precise background delivery Android cannot guarantee.

Add .ics export in UTC with stable identifiers and escaping, CSV export in standard format; invoke Android calendar insertion/share intents rather than requiring broad access, and support revocation/update. Share event summary and optional app deep link with explicit confirmation; don't leak exact coordinates or journal photos automatically. Add an optional home-screen widget showing next event if feasible; data-only, no constant animation or aggressive background polling.

Offer global search, bookmarks, saved filters, persistent simulator playback controls, tutorials, offline data management and credits. Use local preferences for languages, time formats, temperature/distance units, color mode, animation rate and display orientation. Support dark-adapted red mode on all app-owned screens; do not claim it changes external app or system surfaces.

## Simulation requirements

Render accurate planets using procedural or verified original/licensed texture maps, with physically meaningful lighting, limb/phase and axial orientation. Use OpenGL ES or another justified native rendering approach, with Compose Canvas fallback for schematic mode. Separate scientific state from visual transforms; generate frames from absolute simulation time. Never use rendered pixel collision to determine scientific contact times. Provide play/pause, stop, now, step event/time, configurable simulated speed, exact date/time picker, scrub bar, pinch zoom, pan, reset, full-screen and optional keep-awake only while simulation is active. Handle configuration change and process recreation. Offer a low-power 2D mode, reduced motion and bounded texture memory. Do not introduce fake animated moons or arbitrary planet rotations.

## Architecture, safety and delivery

Follow ARCHITECTURE.md, SCIENCE-AND-DATA.md and TEST-AND-RELEASE.md. Use layered modules, dependency injection, typed source metadata, null/Unavailable/Unsupported results, deterministic testable astronomical calculations, Room migrations, DataStore, background work constraints and explicit network errors. Secure HTTPS by default, minimal permissions, no secrets in binary, no arbitrary WebView execution, trusted or reviewed data hosts and validated downloads, checksums and data schema. Treat external content as untrusted text. Local journal and location are private; use Android OS storage protections and optional user-controlled secure backup; no claim that a normal app database has independent encryption unless actually implemented and reviewed.

Deliver an original working Kotlin/Compose project, Gradle wrapper, manifests, resource translations, data registry, reproducible tests, test fixtures and matched license notices, user documentation, privacy policy draft, release checklist and actual build instructions. Produce debug APK only if the build truly succeeds, and release AAB only when release signing/publication is approved. Never publish or create paid services without owner confirmation. Track source attribution and licensing, scientific accuracy, coverage, performance, accessibility and device test results. Report precisely what works and what remains unsupported.

Begin by reading all files, inspecting the repository/toolchain, drafting an actionable Phase 0 plan and implementing the first gated vertical slice. Do not stop at architecture-only narrative.
