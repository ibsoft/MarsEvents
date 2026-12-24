# Mars geometry conventions

Apparent geocentric line of sight uses Astronomy Engine. Rotation is IAU 2015 through the pinned upstream implementation, evaluated at photon emission time. TT uses the IERS leap-second table (Bulletin C 72; expiry 2027-06-28), plus 32.184 seconds from TAI. Beyond that date the last known offset is extrapolated; it is not guaranteed future time data. UTC≈UT1 and model delta-T remain upstream limitations for planet positions and horizon calculations. No silent fixed TT−UTC throughout history.

Central meridian is west longitude. Displayed subobserver latitude is planetodetic for the 3396.19/3376.2 km reference ellipsoid. Rendering is a spherical approximation; longitude/latitude grid and illumination are computed separately from visual transforms. Pole angle is east of true-of-date north. Observing windows are conservative contiguous 5-minute samples meeting user thresholds; missing data breaks a window and weather is never implicitly certified.

Reference: https://hpiers.obspm.fr/iers/bul/bulc/Leap_Second.dat ; https://ssd.jpl.nasa.gov/horizons/manual.html ; pinned Astronomy Engine source comments identify the rotational model. Four independent geometry epochs are checked in MarsTest, with declared tolerances unchanged. Wider coverage and equality to Planetary Events displayed rounding have not yet been established.
