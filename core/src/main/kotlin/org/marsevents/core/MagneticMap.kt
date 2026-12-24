package org.marsevents.core

import java.io.DataInputStream
import java.io.InputStream
import java.time.*
import kotlin.math.*

data class MagneticCell(val latitude:Double,val longitudeWest:Double,val gradient:Double,val areaWeight:Double)
data class MagneticVisibility(val facingFraction:Double,val visibleNightFraction:Double,val nightDiskFraction:Double)
data class MagneticNight(val facing:List<FeatureInterval>,val night:List<FeatureInterval>)
class MagneticMap(input:InputStream) {
    private val values:FloatArray
    val cells:List<MagneticCell>
    init {
        DataInputStream(input.buffered()).use {stream->
            values=FloatArray(64800){stream.readFloat().also{require(it.isFinite()&&abs(it)<10000)}}
            require(stream.read()==-1)
        }
        cells=ReferenceRegion.cells.map {cell->MagneticCell(cell.latitude,cell.longitudeWest,sample(cell.latitude,cell.longitudeWest) ?: 0.0,cell.areaWeight)}
        require(cells.isNotEmpty())
    }
    /** Original 1-degree cells; zero-valued unsampled polar cells are unavailable. */
    fun sample(latitude:Double,longitudeWest:Double):Double? {
        require(latitude.isFinite()&&latitude in -90.0..90.0&&longitudeWest.isFinite())
        val row=floor(latitude+90).toInt().coerceIn(0,179);val col=floor(wrapDegrees(-longitudeWest)).toInt()
        val value=values[row*360+col].toDouble()
        if(value==0.0&&(latitude< -87||latitude>85))return null
        return value
    }
    fun visibility(g:MarsGeometry)=ReferenceRegion.visibility(g.subObserverLatitude,g.centralMeridianWest,g.subSolarLatitude,g.subSolarLongitudeWest)
    /** Reference geometry: five-minute samples, bridge <=30 min gaps, discard <20 min events.
     * Observer altitude/darkness clipping happens afterwards and never bridges daylight. */
    fun night(samples:List<SkySample>,minAltitude:Double,maxSun:Double,checkCancelled:()->Unit={}):MagneticNight {
        require(samples.zipWithNext().all{(a,b)->b.instant>a.instant})
        val science=MarsScience()
        val rows=samples.map{s->checkCancelled();(science.geometry(s.instant) as? Calculation.Available)?.value?.let(::visibility)}
        val observing=science.windows(samples,minAltitude,maxSun)
        fun intervals(night:Boolean):List<FeatureInterval> {
            val flags=rows.map{v->v!=null&&(if(night)v.nightDiskFraction>=.003 else v.facingFraction>=.4)}
            return ReferenceIntervals.fromSamples(samples.map{it.instant},flags).flatMap {event->
                observing.mapNotNull {window->val a=maxOf(event.start,window.start);val b=minOf(event.end,window.end);if(b>a)FeatureInterval(a,b) else null}
            }
        }
        return MagneticNight(intervals(false),intervals(true))
    }
    companion object {
        @Volatile private var cached:MagneticMap?=null
        @Synchronized fun bundled()=cached ?: MagneticMap(checkNotNull(MagneticMap::class.java.getResourceAsStream("/ephemerides/mgs-dbr.bin"))).also{cached=it}
    }
}
