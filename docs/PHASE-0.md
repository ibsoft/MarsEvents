# Phase 0 implementation plan

1. Pin compatible Android tooling and a MIT-licensed offline Kotlin ephemeris.
2. Implement a JVM domain adapter with explicit time/frame conventions, manual site validation and local-night bounds.
3. Build original Compose navigation, persistent manual sites, real Sun/Jupiter positions and twilight; translate every visible string to EN/EL/ES.
4. Fetch independent Horizons airless topocentric fixtures, test DST/poles/boundaries, assemble, lint, install and exercise an emulator.
5. Record evidence and blockers before moving to Phase 1. No screen or unavailable capability counts as implemented science.

Acceptance: fresh build, unit tests, real Sun and Jupiter altitude benchmark ≤1 arcminute for declared cases; source/license records; app runs without network permission.
