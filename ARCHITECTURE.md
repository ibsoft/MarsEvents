# Architecture and interfaces

Native Kotlin, Compose Material 3, coroutines/Flow, repository boundaries and unidirectional UI state. Prefer dependency injection (Hilt or lightweight explicit DI if justified), Room and DataStore, Kotlin serialization, verified Retrofit/Ktor adapter or minimal HTTP client. Select exact libraries only after checking toolchain and licenses; dependency locking or version catalog and Gradle wrapper required. Avoid needless module explosion early.

Suggested project:
```
app/                         entry, navigation, permissions
core/model/                  units, immutable domain objects
core/time/                   clocks, UTC/time scales/time zones
core/astro/                  ephemeris, geometry, event solvers
core/data/                   Room, preferences, data packs, registry
core/network/                opt-in weather/geocoding/bulletins
core/design/                 Compose theme, charts, controls
core/render/                 render engine and schematic fallback
feature/tonight/
feature/events/
feature/solarsystem/
feature/observatory/
feature/journal/
feature/settings/
feature/alerts/
docs/                        ADRs, sources, benchmarks, releases
```
May start as packages and split once useful; domain code should be testable on JVM without Android classes.

## Domain contracts (illustrative, not final code)

- AstroInstant: UTC instant, time-scale context, model validity.
- ObserverSite: ID, label, latitude/longitude degrees, elevation metres, IANA zone, optional horizon.
- AstroState: body, epoch, frame/origin, alt/az, RA/Dec, diameter, phase, orientation, metadata.
- Event: stable ID, category, bodies, interval/contact definitions, model and data source, coverage, accuracy/uncertainty, details, calculation version.
- Visibility: site ID, event ID, intersection intervals, altitude/darkness policy, reasons.
- Forecast: timestamp, provider, model, layer and altitude/pressure semantics, per-field optional values, fetched at, stale status.
- ObservationWindow: start/end UTC, geometry/forecast components, rule explanation.
- SimulationState: epoch, speed, playback, selected objects, projection, orientation, camera.
- Equipment: scoped typed optics and camera components, effective configuration.
- ObservationSession: times, equipment snapshot, optional site, event reference, notes, attachments, weather snapshot.
- AlertSubscription: user preferences, event ID, site ID, scheduled time, state.
- Provenance: source/version/hash, license, validity, uncertainty, validation status.

Define Kotlin sealed results or equivalent: Available<T>, Unavailable(reason), Unsupported(reason), OutOfCoverage(range), Error(retryable, publicMessage). Distinguish unknown data from numeric zero. Avoid strings for units internally; use typed values or strongly documented value classes. Inject Clock and time zone provider. Ephemeris interfaces expose capability and validity; rendering consumes scientifically computed positions rather than using pixel positions to compute event times.

Room: observing_sites, equipment, sessions, attachments, saved_events, subscriptions, source_metadata, forecast_cache and event_cache where appropriate. Foreign keys and migrations. Retain independent immutable snapshot in journal to avoid changing historical observation reports when equipment/site profile changes. DataStore for settings. Keep large files in private storage or user-selected URI; track attachments without overbroad permissions. Provide versioned backup exchange format with size/type/schema checks, clear import preview, deterministic ID collision handling and explicit user choice.

## Background and network

WorkManager for deferred refresh and reminder reconciliation, appropriate platform alarm scheduling for user-requested alerts after checking OS limitations. Apply constraints, backoff, timeout and request deduplication; no persistent foreground service without a legitimate reason. Persist pending state and reconcile on reboot and relevant user/system changes. An offline core must not rely on any server startup. Use caching keyed by model/version/site and date; invalidate when scientific inputs change. Computation runs on background dispatcher, cancellable on changing scrub/search requests, with bounded caches. State immutable and frame rendering decoupled from heavy event calculation.

Network providers use HTTPS, verified service documentation, timeouts, rate limits, explicit user opt-in for location transfer, no secrets bundled into APK. Avoid logging coordinates, high-resolution journal attachments or tokens. No silent scraping. Downloads: allow reviewed endpoints, reasonable limits, schema/integrity verification, transactional install, previous version preserved for rollback, user-visible pack version/size/license, path-safe extraction if using archive. Handle unavailable sources without corrupting current state.

## Rendering

Define a renderer-neutral scene with body geometry, relative moon positions, shadow parameters, orientation, light vector, angular scale, time. Native GPU renderer and optional 2D Compose Canvas schematic share this input. Consider battery/thermal limits, surface lifecycle, texture compression/LOD, low-power mode, app-background pause, bounded frame rate (e.g. 30/60 configurable, profile rather than promise). Use deterministic scientific state interpolation only within validated smooth regions; contact times come from engine. Precompute or cache high-cost ephemerides without hiding source version or stale inputs.
