package org.marsevents.core

import java.io.DataInputStream
import kotlin.math.*

/** NASA MGS-derived selection published by Planetary Events, reused with permission.
 * Fractional area weights are authoritative; they are not cell-centre threshold tests. */
object ReferenceRegion {
    data class Cell(val latitude:Double,val longitudeWest:Double,val areaWeight:Double)
    private data class Data(val cells:List<Cell>,val strong:ByteArray,val selected:ByteArray)
    private val data:Data by lazy {
        DataInputStream(checkNotNull(javaClass.getResourceAsStream("/ephemerides/magnetic-region.bin")).buffered()).use {s->
            require(s.readInt()==0x4d455231);val n=s.readInt();require(n==522)
            val cells=List(n){Cell(s.readDouble(),s.readDouble(),s.readDouble()).also{require(it.latitude in -90.0..90.0&&it.longitudeWest in 0.0..360.0&&it.areaWeight>0&&it.areaWeight<=1)}}
            val strong=ByteArray(8100).also{s.readFully(it)};val selected=ByteArray(8100).also{s.readFully(it)};require(s.read()==-1)
            Data(cells,strong,selected)
        }
    }
    val cells get()=data.cells
    /** 0: outside; 1: strong magnetic crust; 2: selected auroral-search region. */
    fun classification(latitude:Double,longitudeWest:Double):Int {
        require(latitude.isFinite()&&longitudeWest.isFinite()&&latitude in -90.0..90.0)
        val row=floor(90-latitude).toInt().coerceIn(0,179);val col=floor(wrapDegrees(-longitudeWest)).toInt()
        val i=row*360+col;val bit=1 shl (7-(i and 7))
        return if(data.selected[i/8].toInt() and bit!=0)2 else if(data.strong[i/8].toInt() and bit!=0)1 else 0
    }
    /** Matches the reference's spherical-cell convention at supplied planetodetic latitudes. */
    fun visibility(observerLatitude:Double,centralMeridianWest:Double,solarLatitude:Double,solarLongitudeWest:Double):MagneticVisibility {
        fun vec(lat:Double,west:Double):Vec3 {val p=Math.toRadians(lat);val l=Math.toRadians(-west);return Vec3(cos(p)*cos(l),cos(p)*sin(l),sin(p))}
        val observer=vec(observerLatitude,centralMeridianWest);val sun=vec(solarLatitude,solarLongitudeWest)
        var total=0.0;var face=0.0;var night=0.0;var projected=0.0
        cells.forEach {cell->
            val p=vec(cell.latitude,cell.longitudeWest);val mu=p.dot(observer);total+=cell.areaWeight
            if(mu>0){face+=cell.areaWeight;if(p.dot(sun)<0){night+=cell.areaWeight;projected+=cell.areaWeight*mu}}
        }
        return MagneticVisibility(face/total,night/total,projected*12.5*PI/32400)
    }
}
