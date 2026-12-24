# Phobos and Deimos

## Data and coverage

Bundled numerical ephemeris facts are derived directly from NASA/JPL Horizons mar099, retrieved 2026-12-23. Each satellite has 70,273 samples at 900-second intervals, from 2025-12-31 through 2028-01-02 TDB, relative to Mars centre in ICRF, geometric, km and km/s. Production presentation is limited to 2026-01-01 inclusive through 2028-01-01 exclusive UTC, leaving light-time margins. The two binary tables total 3,373,160 bytes. No reference website dataset or satellite code was copied.

Request provenance, ephemeris headers and checksums are in docs/benchmarks/moons. The source interface is https://ssd.jpl.nasa.gov/horizons/ and documented at https://ssd-api.jpl.nasa.gov/doc/horizons.html . The binary stores the numerical scientific results, with source attribution, rather than a copied third-party implementation. No NASA endorsement is implied. Source/license review remains a release gate for the whole application.

Binary MEM1: big-endian magic, satellite integer ID, integer record count, double first epoch (TDB days from J2000), double step seconds, followed by six floats per record (XYZ km, XYZ velocity km/s). Full-precision source output was converted to float32; hashes identify the shipped tables.

## Method and limitations

Cubic Hermite interpolation uses tabulated position and velocity. Apparent Earth-to-Mars geometry comes from Astronomy Engine; satellite states are evaluated with iterated differential light time. TT approximates TDB (periodic difference under about 2 milliseconds). Differential stellar aberration is not separately applied to the relative satellite vector. UTC-to-TT uses the existing leap-second table and its explicit future-expiry warning.

Offsets are geocentric, celestial north up and west right. Apparent marker sizes are illustrative. A simple projected-disk/line-of-sight check identifies moons behind Mars; it does not calculate eclipses, shadow transits, penumbras or detectability. The Earth altitude/darkness filter is separate from sky-plane geometry. Mars glare, weather and equipment can prevent observing a geometrically separated satellite.

Greatest elongations maximize angular separation in 10-minute brackets, refined to a 2-second search interval. This is numerical termination, not a certified physical timing error. The daily search is cached separately from live animation updates.

## Verification

Three independently requested off-grid epochs per moon test interpolation: maximum position difference 0.04643 km for Phobos and 0.000913 km for Deimos. Six held-out JPL apparent geocentric separations differ from the native calculation by at most 0.001587 arcsecond. These checks cover those fixtures, not every date in the data range. Local-maxima/coverage tests also pass; independent elongation-time verification remains outstanding.

The initial Orbit discovery endpoint was unavailable (HTTP 403) and Postman cloud discovery was unavailable without sign-in. Primary JPL documentation and explicit archived requests supplied the contract. This is an offline data ingestion step; the installed application makes no JPL network request.
