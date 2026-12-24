package org.marsevents.core

import kotlin.math.*

data class CloudSamplePoint(val field:String,val layerKm:Double,val latitude:Double,val longitude:Double,val distanceKm:Double) {
    val key get()=WeatherContract.coordinate(latitude)+","+WeatherContract.coordinate(longitude)
}
object DirectionalClouds {
    /** Approximate layer intersections: 1.5/4/9 km above observer; elevation floor 6°, range cap 90 km.
     * Great-circle destination on a 6371 km sphere. No directional result below 3° altitude. */
    fun points(site:Site,altitude:Double,azimuth:Double):List<CloudSamplePoint> {
        require(altitude.isFinite()&&altitude in -90.0..90.0&&azimuth.isFinite())
        if(altitude<3.0)return emptyList()
        val phi=Math.toRadians(site.latitude);val lambda=Math.toRadians(site.longitude);val bearing=Math.toRadians(azimuth)
        return listOf("cloud_cover_low" to 1.5,"cloud_cover_mid" to 4.0,"cloud_cover_high" to 9.0).map{(field,height)->
            val distance=(height/tan(Math.toRadians(altitude.coerceAtLeast(6.0)))).coerceIn(0.0,90.0)
            val arc=distance/6371.0
            val lat=asin((sin(phi)*cos(arc)+cos(phi)*sin(arc)*cos(bearing)).coerceIn(-1.0,1.0))
            val lon=lambda+atan2(sin(bearing)*sin(arc)*cos(phi),cos(arc)-sin(phi)*sin(lat))
            CloudSamplePoint(field,height,Math.toDegrees(lat),wrapDegrees(Math.toDegrees(lon)+180)-180,distance)
        }
    }
}
