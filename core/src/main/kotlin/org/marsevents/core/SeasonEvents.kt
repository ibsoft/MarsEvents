package org.marsevents.core

import io.github.cosinekitty.astronomy.*
import java.time.*
import kotlin.math.*

data class SeasonEvent(val instant:Instant,val kind:Kind,val solarLongitude:Double?=null,val source:String="Independent numerical search · experimental",val description:String?=null) {
    enum class Kind { OPPOSITION, EAST_QUADRATURE, WEST_QUADRATURE, RETROGRADE_START, RETROGRADE_END, CLOSEST_APPROACH, APHELION, MAX_PHASE, SOLAR_LONGITUDE }
}

/** Numerical searches in independently licensed Astronomy Engine and NASA Mars24 models.
 * Two-day bracketing, 30-second numerical termination. That is not an accuracy claim.
 * Stationary points are defined in apparent geocentric RA, not ecliptic longitude. */
class SeasonEvents {
    private fun signed(v:Double)=wrapDegrees(v+180)-180
    private fun longitude(t:Instant,body:Body)=equatorialToEcliptic(geoVector(body,t.toAstroTime(),Aberration.Corrected)).elon
    private fun rightAscension(t:Instant):Double {
        val v=geoVector(Body.Mars,t.toAstroTime(),Aberration.Corrected)
        val ofDate=rotationEqjEqd(t.toAstroTime()).rotate(v)
        return wrapDegrees(Math.toDegrees(atan2(ofDate.y,ofDate.x)))
    }
    private fun derivative(t:Instant,angle:Boolean=false,f:(Instant)->Double):Double {
        val delta=f(t.plusSeconds(3600))-f(t.minusSeconds(3600))
        return if(angle)signed(delta) else delta
    }
    private fun root(a:Instant,b:Instant,f:(Instant)->Double):Instant {
        var lo=a;var hi=b;var flo=f(lo)
        while(Duration.between(lo,hi).seconds>30) {
            val mid=lo.plusMillis(Duration.between(lo,hi).toMillis()/2);val fm=f(mid)
            if((flo<=0)==(fm<=0)){lo=mid;flo=fm}else hi=mid
        }
        return lo.plusMillis(Duration.between(lo,hi).toMillis()/2)
    }
    fun find(start:Instant,end:Instant,checkCancelled:()->Unit={}):Calculation<List<SeasonEvent>> {
        require(end>start&&Duration.between(start,end)<=Duration.ofDays(740))
        if(!AstronomyEngine().supported(start)||!AstronomyEngine().supported(end.minusNanos(1)))return Calculation.OutOfCoverage
        val result=mutableListOf<SeasonEvent>()
        fun scan(f:(Instant)->Double,positive:Boolean?,kind:(Boolean)->SeasonEvent.Kind,ls:Double?=null,angular:Boolean=false) {
            var a=start;var fa=f(a)
            while(a<end) {
                checkCancelled()
                val b=minOf(a.plusSeconds(172800),end);val fb=f(b)
                val rising=fa<=0&&fb>0;val falling=fa>=0&&fb<0
                if((rising||falling)&&(positive==null||positive==rising)&&(!angular||abs(fb-fa)<180)) {
                    val t=root(a,b,f)
                    if(t>=start&&t<end) result+=SeasonEvent(t,kind(rising),ls)
                }
                a=b;fa=fb
            }
        }
        for((angle,kind) in listOf(180.0 to SeasonEvent.Kind.OPPOSITION,90.0 to SeasonEvent.Kind.EAST_QUADRATURE,270.0 to SeasonEvent.Kind.WEST_QUADRATURE))
            scan({signed(longitude(it,Body.Mars)-longitude(it,Body.Sun)-angle)},null,{kind},angular=true)
        scan({derivative(it,true,::rightAscension)},null,{if(it)SeasonEvent.Kind.RETROGRADE_END else SeasonEvent.Kind.RETROGRADE_START})
        scan({derivative(it){t->geoVector(Body.Mars,t.toAstroTime(),Aberration.Corrected).length()}},true,{SeasonEvent.Kind.CLOSEST_APPROACH})
        scan({derivative(it){t->helioVector(Body.Mars,t.toAstroTime()).length()}},false,{SeasonEvent.Kind.APHELION})
        scan({derivative(it){t->illumination(Body.Mars,t.toAstroTime()).phaseAngle}},false,{SeasonEvent.Kind.MAX_PHASE})
        for(ls in listOf(0.0,30.0,45.0,90.0,135.0,180.0,225.0,270.0,315.0))
            scan({signed(MarsCalendar.at(it.coerceIn(AstronomyEngine.first,AstronomyEngine.last.minusNanos(1))).solarLongitude-ls)},true,{SeasonEvent.Kind.SOLAR_LONGITUDE},ls,true)
        val matched=result.filterNot{it.instant>=ReferenceEphemeris.first&&it.instant<=ReferenceEphemeris.last}+
            ReferenceSeasonEvents.events.filter{it.instant>=start&&it.instant<end}
        return Calculation.Available(matched.sortedBy{it.instant})
    }
}
