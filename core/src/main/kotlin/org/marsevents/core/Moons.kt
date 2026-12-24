package org.marsevents.core

import io.github.cosinekitty.astronomy.*
import java.io.DataInputStream
import java.io.InputStream
import java.time.*
import kotlin.math.*

enum class MarsMoon(val code:Int) { PHOBOS(401), DEIMOS(402) }
class MoonTable(input:InputStream) {
    val moon:MarsMoon
    val firstTdbDays:Double
    val stepSeconds:Double
    private val count:Int
    private val states:FloatArray
    init {
        DataInputStream(input.buffered()).use {data->
            require(data.readInt()==0x4d454d31)
            val code=data.readInt();moon=MarsMoon.entries.first{it.code==code}
            count=data.readInt();require(count in 2..200000)
            firstTdbDays=data.readDouble();stepSeconds=data.readDouble()
            require(firstTdbDays.isFinite()&&stepSeconds==900.0)
            states=FloatArray(count*6){data.readFloat().also{require(it.isFinite())}}
            require(data.read()==-1)
        }
    }
    /** Cubic Hermite interpolation using the published position and velocity at each knot. */
    fun position(tdbDays:Double):Vec3? {
        if(!tdbDays.isFinite())return null
        val index=(tdbDays-firstTdbDays)*86400/stepSeconds
        if(index<0||index>count-1)return null
        val i=floor(index).toInt().coerceAtMost(count-2);val u=index-i
        val h00=2*u*u*u-3*u*u+1;val h10=u*u*u-2*u*u+u;val h01=-2*u*u*u+3*u*u;val h11=u*u*u-u*u
        fun component(axis:Int)=h00*states[i*6+axis]+h10*stepSeconds*states[i*6+axis+3]+h01*states[(i+1)*6+axis]+h11*stepSeconds*states[(i+1)*6+axis+3]
        return Vec3(component(0),component(1),component(2))
    }
}
data class MoonPosition(val moon:MarsMoon,val instant:Instant,val westArcsec:Double,val northArcsec:Double,val separationArcsec:Double,val behindDisk:Boolean,val inShadow:Boolean=false)
data class MoonElongation(val position:MoonPosition)
class MoonScience(private val tables:List<MoonTable>) {
    init {require(tables.map{it.moon}.toSet()==MarsMoon.entries.toSet())}
    companion object {
        private val shared by lazy { MoonScience(MarsMoon.entries.map{moon->MoonTable(checkNotNull(MoonScience::class.java.getResourceAsStream("/ephemerides/${moon.code}.bin")))}) }
        fun bundled()=shared
        val first:Instant=Instant.parse("2026-01-01T00:00:00Z")
        val end:Instant=Instant.parse("2028-01-01T00:00:00Z")
    }
    fun positions(instant:Instant):List<MoonPosition>? {
        if(instant<first||instant>=end)return null
        val t=instant.toAstroTime();val geo=geoVector(Body.Mars,t,Aberration.Corrected)
        val mars=Vec3(geo.x,geo.y,geo.z)*149597870.7;val distance=sqrt(mars.dot(mars));val observer=mars.unit()*-1.0
        val n=rotationEqdEqj(t).rotate(Vector(0.0,0.0,1.0,t));val northPole=Vec3(n.x,n.y,n.z)
        val east=northPole.cross(mars).unit();val north=east.cross(observer).unit();val west=east*-1.0
        val tt=TimeScales.ttDays(instant)
        val heliocentric=helioVector(Body.Mars,t)
        val sun=Vec3(-heliocentric.x,-heliocentric.y,-heliocentric.z).unit()
        return tables.map {table->
            var emission=tt-distance/299792.458/86400
            var relative=table.position(emission) ?: return null
            repeat(2){emission=tt-(distance-relative.dot(observer))/299792.458/86400;relative=table.position(emission) ?: return null}
            val x=relative.dot(west);val y=relative.dot(north);val z=relative.dot(observer);val radial=distance-z
            val projected=hypot(x,y)
            MoonPosition(table.moon,instant,atan2(x,radial)*206264.80624709636,atan2(y,radial)*206264.80624709636,
                atan2(projected,radial)*206264.80624709636,z<0&&projected<3396.19,inCylindricalShadow(relative,sun))
        }
    }
    /** Reference-style cylindrical shadow approximation; not eclipse contact predictions. */
    fun inCylindricalShadow(relative:Vec3,sunDirection:Vec3):Boolean {
        val sun=sunDirection.unit();val along=relative.dot(sun)
        val perpendicular=relative-sun*along
        return along<0 && perpendicular.dot(perpendicular)<3390.0*3390.0
    }
    /** One approximate revolution sampled from JPL states with the observer basis fixed.
     * This is a trajectory overview, not an osculating ellipse or event search. */
    fun tracks(instant:Instant):Map<MarsMoon,List<Pair<Double,Double>>> {
        if(instant<first||instant>=end)return emptyMap()
        val t=instant.toAstroTime();val geo=geoVector(Body.Mars,t,Aberration.Corrected)
        val mars=Vec3(geo.x,geo.y,geo.z)*149597870.7;val distance=sqrt(mars.dot(mars));val observer=mars.unit()*-1.0
        val n=rotationEqdEqj(t).rotate(Vector(0.0,0.0,1.0,t));val east=Vec3(n.x,n.y,n.z).cross(mars).unit()
        val north=east.cross(observer).unit();val west=east*-1.0
        val emission=TimeScales.ttDays(instant)-distance/299792.458/86400
        return tables.associate {table->
            val period=if(table.moon==MarsMoon.PHOBOS)27553.0 else 109123.0
            table.moon to (0..60).mapNotNull {i->table.position(emission+(i/60.0-.5)*period/86400)?.let {v->
                val radial=distance-v.dot(observer)
                atan2(v.dot(west),radial)*206264.80624709636 to atan2(v.dot(north),radial)*206264.80624709636
            }}
        }
    }
    /** Local angular-separation maxima, 10-minute brackets refined to a 2-second interval.
     * Numerical termination is not a physical timing accuracy guarantee. */
    fun elongations(start:Instant,end:Instant,checkCancelled:()->Unit={}):List<MoonElongation>? {
        require(end>start&&Duration.between(start,end)<=Duration.ofHours(26))
        if(start<first.plusSeconds(600)||end>=Companion.end.minusSeconds(600))return null
        val times=generateSequence(start.minusSeconds(600)){it.plusSeconds(600)}.takeWhile{it<=end.plusSeconds(600)}.toList()
        val values=times.map{checkCancelled();positions(it) ?: return null}
        val result=mutableListOf<MoonElongation>()
        for(moon in MarsMoon.entries)for(i in 1 until times.lastIndex) {
            fun at(index:Int)=values[index].first{it.moon==moon}.separationArcsec
            if(at(i)>at(i-1)&&at(i)>=at(i+1)) {
                var lo=times[i-1];var hi=times[i+1]
                while(Duration.between(lo,hi).toMillis()>2000) {
                    checkCancelled();val width=Duration.between(lo,hi).toMillis()
                    val a=lo.plusMillis(width/3);val b=hi.minusMillis(width/3)
                    fun separation(t:Instant)=checkNotNull(positions(t)).first{it.moon==moon}.separationArcsec
                    if(separation(a)<separation(b))lo=a else hi=b
                }
                val peak=lo.plusMillis(Duration.between(lo,hi).toMillis()/2)
                if(peak>=start&&peak<end)result+=MoonElongation(checkNotNull(positions(peak)).first{it.moon==moon})
            }
        }
        return result.sortedBy{it.position.instant}
    }
}
