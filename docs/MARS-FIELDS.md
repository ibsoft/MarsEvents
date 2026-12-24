# Mars information provenance and remaining equivalence checks

The owner requests the same information as Planetary Events, Mars-only. Displaying an analogous field does not establish exact numerical equivalence. No reference embedded code or datasets were copied into production.

Implemented: apparent topocentric RA/Dec/altitude/azimuth; geocentric apparent diameter, phase fraction/angle/defect, Earth/Sun distances, visual magnitude, west central meridian, pole position angle, planetodetic subobserver and subsolar latitudes; NASA Mars24 solar longitude. The disk is spherical and the map illustrative.

Astronomy Engine 2.1.19 supplies planetary vectors and photometry. IAU rotation uses light-time-corrected TT from the IERS leap-second table, with a future-expiry warning. NASA GISS Mars24 seasonal equations were independently implemented from https://www.giss.nasa.gov/tools/mars24/help/algorithm.html; both published worked examples pass at 0.00002 degree/hour tolerance. Four JPL Horizons geometry fixtures check orientation, phase, diameter and subsolar latitude; these are limited benchmarks, not certification for the entire 2000–2050 engineering range.

Five feature centres use USGS/IAU Gazetteer records 5795, 4453, 6288, 1779 and 3663, retrieved 2026-12-23. Olympus Mons and Valles Marineris use the selected MDIM 2.1 network, not the older alternate coordinates also shown by those pages. Albedo centres use planetocentric latitude and are converted from east to west longitude. Source: https://planetarynames.wr.usgs.gov/Feature/{id}. USGS-produced data policy: https://www.usgs.gov/information-policies-and-instructions/copyrights-and-credits . Credit USGS/IAU; no reference-site boundary polygons or magnetic cells copied.

Missing exact information: crustal magnetic regions/area metrics, campaign bulletin and auroral predictions/qualifications, satellite elongations, dispersion and atmospheric overlay model. Their adapters/data contracts and independent validation remain required. Reference reuse permission is still unanswered. Community publication also requires an authorized backend; no location publication or analytics have been added.
