package org.marsevents.core

import io.github.cosinekitty.astronomy.*
import java.time.*
import kotlin.math.*

data class Vec3(val x:Double,val y:Double,val z:Double) {
    operator fun plus(b:Vec3)=Vec3(x+b.x,y+b.y,z+b.z)
    operator fun minus(b:Vec3)=Vec3(x-b.x,y-b.y,z-b.z)
    operator fun times(s:Double)=Vec3(x*s,y*s,z*s)
    fun dot(b:Vec3)=x*b.x+y*b.y+z*b.z
    fun cross(b:Vec3)=Vec3(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x)
    fun unit():Vec3 {val length=sqrt(dot(this));require(length>0);return this*(1/length)}
}
private fun Vector.v()=Vec3(x,y,z)
private fun radians(d:Double)=Math.toRadians(d)
private fun degrees(r:Double)=Math.toDegrees(r)
fun wrapDegrees(d:Double)=((d%360)+360)%360
fun circularDifference(a:Double,b:Double)=abs(((a-b+540)%360)-180)

data class MarsGeometry(
    val instant:Instant,val diameterArcsec:Double,val illuminatedFraction:Double,val phaseAngle:Double,
    val centralMeridianWest:Double,val subObserverLatitude:Double,val poleAngle:Double,val distanceAu:Double,
    val sunInView:Vec3,val primeInView:Vec3,val eastInView:Vec3,val poleInView:Vec3,
    val solarLongitude:Double,val subSolarLatitude:Double,val magnitude:Double,val heliocentricDistanceAu:Double,
    val source:String="Astronomy Engine / NASA Mars24 independent model",val referencePhaseDefect:Double?=null,val referenceLocalTime:Double?=null,
    val geocentricRightAscensionHours:Double?=null,val geocentricDeclination:Double?=null
) {
    val phaseDefectArcsec get()=referencePhaseDefect ?: diameterArcsec*(1-illuminatedFraction)
    val localSolarTimeHours get()=referenceLocalTime ?: ((12+(wrapDegrees(subSolarLongitudeWest-centralMeridianWest+180)-180)/15)+24)%24
    val subSolarLongitudeWest get()=wrapDegrees(-degrees(atan2(sunInView.dot(eastInView),sunInView.dot(primeInView))))
    val morningEquatorialTerminatorWest get()=wrapDegrees(subSolarLongitudeWest+90.0)
    val eveningEquatorialTerminatorWest get()=wrapDegrees(subSolarLongitudeWest-90.0)
    /** Orthographic unit-sphere projection, screen x right (west), y up (north), z toward observer. */
    fun surface(latitude:Double,longitudeWest:Double):Vec3 {
        val lat=radians(latitude);val lon=radians(-longitudeWest)
        return primeInView*(cos(lat)*cos(lon))+eastInView*(cos(lat)*sin(lon))+poleInView*sin(lat)
    }
}
class MarsScience(private val ephemeris:Ephemeris=AstronomyEngine(),private val preferReference:Boolean=true) {
    fun geometry(instant:Instant):Calculation<MarsGeometry> {
        if(!AstronomyEngine().supported(instant))return Calculation.OutOfCoverage
        if(preferReference)ReferenceEphemeris.geometry(instant)?.let{return Calculation.Available(it)}
        val t=instant.toAstroTime()
        val geo=geoVector(Body.Mars,t,Aberration.Corrected)
        val distance=geo.length()
        val emission=Time.fromTerrestrialTime(TimeScales.ttDays(instant)-distance/173.1446326846693)
        val axis=rotationAxis(Body.Mars,emission)
        val pole=axis.north.v().unit()
        val alpha=radians(axis.ra*15)
        val node=Vec3(-sin(alpha),cos(alpha),0.0)
        val q=pole.cross(node)
        val w=radians(axis.spin)
        val prime=node*cos(w)+q*sin(w)
        val east=node*(-sin(w))+q*cos(w)
        val view=geo.v().unit()*-1.0
        // True-of-date celestial north expressed in J2000, to match Horizons pole PA.
        val celestialNorth=rotationEqdEqj(t).rotate(Vector(0.0,0.0,1.0,t)).v()
        val skyEast=celestialNorth.cross(geo.v()).unit()
        val skyNorth=skyEast.cross(view).unit()
        val right=skyEast*(-1.0)
        fun project(v:Vec3)=Vec3(v.dot(right),v.dot(skyNorth),v.dot(view))
        val sun=(helioVector(Body.Mars,emission).v()*-1.0).unit()
        val observerLat=degrees(asin(view.dot(pole).coerceIn(-1.0,1.0)))
        // Planetodetic latitude for the IAU oblate reference ellipsoid (Horizons quantity 14).
        val detic=degrees(atan(tan(radians(observerLat))*(3396.19*3396.19)/(3376.2*3376.2)))
        val illum=illumination(Body.Mars,t)
        return Calculation.Available(MarsGeometry(instant,
            degrees(2*atan(3396.19/(distance*149597870.7)))*3600,
            illum.phaseFraction,illum.phaseAngle,
            wrapDegrees(-degrees(atan2(view.dot(east),view.dot(prime)))),detic,
            wrapDegrees(degrees(atan2(pole.dot(skyEast),pole.dot(skyNorth)))),distance,
            project(sun),project(prime),project(east),project(pole),
            MarsCalendar.at(instant).solarLongitude,
            degrees(atan(tan(asin(sun.dot(pole).coerceIn(-1.0,1.0)))*(3396.19*3396.19)/(3376.2*3376.2))),
            illum.mag,illum.helioDist))
    }
    fun samples(start:Instant,end:Instant,site:Site,stepSeconds:Long=300):List<SkySample> {
        require(end>start && Duration.between(start,end)<=Duration.ofDays(32))
        require(stepSeconds in 60..3600)
        val count=(Duration.between(start,end).seconds/stepSeconds).toInt()
        return (0..count).map { i ->
            val t=start.plusSeconds(i*stepSeconds)
            val mars=(ephemeris.position(Target.MARS,t,site) as? Calculation.Available)?.value
            val sun=(ephemeris.position(Target.SUN,t,site) as? Calculation.Available)?.value
            SkySample(t,mars?.altitude,sun?.altitude)
        }
    }
    /** Conservative sample-bounded intervals, 5 min grid by default; no sub-grid accuracy claim. */
    fun windows(samples:List<SkySample>,minAltitude:Double,maxSun:Double):List<ObservingWindow> {
        require(minAltitude.isFinite()&&minAltitude in 0.0..90.0&&maxSun.isFinite()&&maxSun in -18.0..0.0)
        require(samples.zipWithNext().all { (a,b)->b.instant>a.instant })
        val result=mutableListOf<ObservingWindow>();var begin:SkySample?=null;var last:SkySample?=null;var peak=-90.0
        fun close() { val a=begin;val b=last;if(a!=null&&b!=null&&b.instant>a.instant) result+=ObservingWindow(a.instant,b.instant,peak);begin=null;last=null;peak=-90.0 }
        for(s in samples) {
            if(last!=null && Duration.between(last!!.instant,s.instant)>Duration.ofMinutes(10))close()
            if(s.marsAltitude!=null&&s.sunAltitude!=null&&s.marsAltitude>=minAltitude&&s.sunAltitude<=maxSun) {
                if(begin==null)begin=s;last=s;peak=max(peak,s.marsAltitude)
            }else close()
        }
        close();return result
    }
}
data class SkySample(val instant:Instant,val marsAltitude:Double?,val sunAltitude:Double?)
data class ObservingWindow(val start:Instant,val end:Instant,val peakSampleAltitude:Double)
