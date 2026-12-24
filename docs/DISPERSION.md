# Atmospheric dispersion

Independent implementation of Edlén 1966 standard-air dispersion, equation 1, DOI https://doi.org/10.1088/0026-1394/2/2/002. First-order differential refraction follows Filippenko 1982, equation 4, DOI https://doi.org/10.1086/131052 (https://www.gtc.iac.es/instruments/osiris%2B/media/filippenko82.pdf).

Wavelengths are vacuum nanometres, supported 350–1000 nm. Standard dry Earth air is 15 °C, 101325 Pa, 300 ppm CO2; no weather correction. Signed offsets toward zenith relative to the selected wavelength use the geometric Mars altitude. Below 2 degrees the app returns unavailable; below 15 degrees it explicitly warns about the plane-parallel approximation. These bounds are display safeguards, not validated precision claims. No ADC prism setting or calibration is inferred. CSV includes units, UTC and assumptions. Reference presets are 412/434/450/557.7/630/650 nm.

Validation checks arithmetic against independently evaluated high-precision decimal values, sign and zenith limits. No atmospheric instrument validation or equivalence certification against the reference website is claimed.
