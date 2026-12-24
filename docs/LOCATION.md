# Location entry

Offline city search: 34,306 GeoNames records retrieved 2026-12-23, CC BY 4.0, approximate city centre and recorded/DEM elevation. Names, ASCII and alternate names searchable without network. Cities whose zone is not available in the device tzdb are excluded; manual entry remains available.

Optional device position: foreground, user-triggered, one fix, 20-second timeout, cancellation and ON_STOP cleanup. No background permission/service. No automatic weather lookup or publication. Horizontal accuracy shown; elevation/time zone remain explicit manual fields.

Android target 37 requires the secure session location button for Play distribution. Published AndroidX locationbutton-compose has only 1.0.0-alpha01 as of 2026-12-23 (verified Google Maven metadata and official release notes). This isolated UI dependency is experimental and needs Android 17 secure-rendering and lower-API fallback validation before release. It does not change stable Android/Gradle/Kotlin build tooling. Primary references: https://developer.android.com/guide/topics/permissions/private-alternatives/location-button ; https://developer.android.com/jetpack/androidx/releases/core-locationbutton . Apache 2.0 AndroidX dependency; no copied sample implementation.
