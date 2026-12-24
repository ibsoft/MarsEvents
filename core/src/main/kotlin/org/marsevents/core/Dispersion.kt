package org.marsevents.core

import kotlin.math.*

/** Edlén (1966), standard dry air: 15 °C, 101325 Pa, 300 ppm CO2.
 * First-order plane-parallel differential refraction; not an ADC calibration. */
object Dispersion {
    fun refractivity(wavelengthNm:Double):Double {
        require(wavelengthNm.isFinite()&&wavelengthNm in 350.0..1000.0)
        val sigma2=(1000.0/wavelengthNm).pow(2)
        return (8342.13+2406030.0/(130.0-sigma2)+15997.0/(38.9-sigma2))*1e-8
    }
    /** Signed displacement toward zenith relative to the reference wavelength, in arcseconds. */
    fun offset(wavelengthNm:Double,referenceNm:Double,altitudeDegrees:Double):Double? {
        val delta=refractivity(wavelengthNm)-refractivity(referenceNm)
        if(!altitudeDegrees.isFinite()||altitudeDegrees<2.0||altitudeDegrees>90.0)return null
        return delta*tan(Math.toRadians(90.0-altitudeDegrees))*206264.80624709636
    }
}
