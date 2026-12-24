# Scientific integrity and data plan

## Candidate sources (verify licenses, access and versions first)

| Source | Intended role | Check before use |
|---|---|---|
| Astronomy Engine — https://github.com/cosinekitty/astronomy | Candidate basic planet/Sun/Moon ephemerides, transforms and general events | Kotlin/JVM availability, accuracy bounds, actual feature coverage and MIT notice for selected version |
| NASA JPL Horizons — https://ssd.jpl.nasa.gov/horizons/ | Independent reference vectors, sky positions and geometry | Output coordinate/time settings, ephemeris version, permitted use, access limits and interpretation |
| IMCCE — https://www.imcce.fr/ | Independent Galilean event tables and PHEMU campaign benchmarks | Terms, redistribution rights, contact definitions, event coverage and time scale |
| IAU/WGCCRE publications | Planet pole, rotation and cartographic conventions | Exact publication/version, longitude direction, frame definition, corrections and citation |
| JUPOS — https://jupos.org/ | Candidate measured Jovian feature positions | Rights, measurement epochs, coordinate systems, uncertainty, stale-data policy |
| BAA — https://britastro.org/ | Candidate observing campaign references | Rights for content/links and relevance |
| Open-Meteo — https://open-meteo.com/ | Candidate forecast adapter | API variables, models, attribution, commercial terms, caching, quotas |
| COMEA/IASB campaign sites | Candidate Mars aurora/cloud observation updates | Confirm active bulletin, subscription and API/notification availability and rights |
| NASA/USGS and other planetary map catalogs | Candidate planet textures | Per-asset attribution, source mapping, license or public-domain status and projection |
| IERS — https://www.iers.org/ | Time scales, earth orientation and leap seconds if needed | Valid date coverage, precision requirements, update strategy |

Do not treat public accessibility as redistribution permission. The reference Planetary Events site is not an authoritative substitute for licensed ephemerides. Keep a machine-readable registry recording source ID, provider, dataset name/edition, origin URI, license text/location, scope, coverage, methods, checksum, retrieval date, attribution, constraints and validation results. All optional updates use verified origins, integrity metadata and versioned schema. No scraped website code or copied event tables without permission.

## Accuracy strategy

Choose one canonical coordinate frame for internal calculations and document transforms. Track origin (heliocentric, barycentric, geocentric, topocentric), reference plane, epoch/equinox, apparent vs astrometric, reference frame, units and direction. Handle light-travel time, phase geometry, aberration, precession/nutation, obliquity, refraction and observer elevation to the extent required by the accuracy target. Compare like with like. Distinguish UTC, TT, TDB and UT1; take leap-second and Earth orientation data from documented sources, report extrapolation. Don't assume a fixed TT−UTC across all historical/future dates. Use site IANA zone with valid DST rules; outputs use UTC internally, site local optionally.

Implement contact detection using robust bracketed root finding or another documented method; use event-specific geometry for occultation, umbra/penumbra, visible limb and shadow transit. Bound step size to detect short events and grazing contacts, ensure deterministic ordering and deduplication. Use appropriate body sizes, oblateness and shadow geometry. Simultaneous events are interval intersections, not mere same-date matches. Planet texture does not supply astronomical position or contact truth.

For feature transit predictions use the measured epoch, rotation system, drift and uncertainty. Provide longitude wrapping and direction tests, and warn when stale. Validate coordinate transforms for mirrored/telescope views separately from the astronomical engine.

## Initial acceptance targets (proposed engineering goals, not achieved accuracy)

| Metric | Initial gate |
|---|---|
| Major-body apparent coordinates | ≤1 arcminute angular separation vs a matched authoritative reference for core cases; explicitly document exceptions |
| Rise/set and twilight | ≤2 minutes against a source with matched elevation/horizon/refraction assumptions away from grazing/polar cases; edge cases tested separately |
| Jupiter moon positions | Target ≤0.02 Jovian equatorial radii projected error for validated epochs; confirm feasibility after model spike |
| Simple Jovian events | Target median absolute contact discrepancy ≤1 min and max ≤3 min over an independently sampled validation set, excluding documented ambiguous grazing cases only under predeclared rule |
| Mutual phenomena | Independently agree event classification and contact conventions; set explicit timing/flux scope and numerical tolerances after verified reference audit; absent valid references, do not release predictive feature |
| Planet disk orientation | Target ≤0.5° central meridian and position-angle difference against matched model for benchmark epochs; adjust only through an approved accuracy decision |
| Visibility | Test darkness, altitude, horizon, missing rise/set and partial event overlap independently |

These are initial test thresholds, not promises. Benchmark over available seasons, event types, near-grazing contacts and time ranges; don't tune and evaluate on the same fixtures alone. Record sample counts, median/p95/max errors, coordinate conventions, failures, exclusions, reference provenance, known limits and date coverage. Never claim these targets with only synthetic tests. Mark feature capability Experimental, Validated, Data-only, Unsupported or Out-of-coverage. Expose status to UI where it affects user decisions. Do not equate minute-level contact accuracy with second-level display precision.

## Weather recommendation

Sample the forecast at consistent timestamps for each site. A starting score is the duration of a contiguous interval meeting user-set altitude, darkness, cloud and rain thresholds. Example configurable defaults: altitude ≥25°, solar altitude ≤−6°, cloud ≤30%, precipitation probability ≤20%. Start without opaque AI or a made-up seeing number. If forecast fields are missing, do not certify the window as meeting all conditions. Rank candidates by overlapping target windows, then duration and altitude, with criteria visible. Distinguish actual upper-level wind from label “jet stream” unless the provider's pressure level and interpretation justify it. Avoid repeated coordinate export; explain location-based network use.

## Optics formulas

Effective focal length in mm = telescope focal length × magnifying/reducing factor; effective f-ratio = effective focal length / aperture. Magnification = effective focal length / eyepiece focal length. Exit pupil = aperture / magnification. Approximate eyepiece true FOV ≈ apparent FOV / magnification; when measured field stop exists, angular field = 2 atan(field stop / (2 × effective focal length)). Camera sampling arcsec/pixel ≈ 206.265 × pixel pitch in µm / focal length in mm, multiplied by binning factor when appropriate. Camera angular field for sensor dimension D in mm = 2 atan(D/(2F)). Apparent target pixel span ≈ angular diameter in arcsec / sampling arcsec per pixel. Validate units, finite positive values and realistic range, and label small-angle approximations. Do not imply theoretical diffraction resolution is achieved in real atmospheric conditions.
