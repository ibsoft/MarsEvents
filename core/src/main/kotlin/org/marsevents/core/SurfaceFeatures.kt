package org.marsevents.core

import java.time.*
import kotlin.math.*

data class MarsFeature(val id:Int,val name:String,val latitude:Double,val longitudeWest:Double) {
    val source get()="https://planetarynames.wr.usgs.gov/Feature/$id"
}
data class FeatureView(val centreAngle:Double,val solarAltitude:Double) {
    val visible get()=centreAngle<=70.0&&solarAltitude>=10.0
}
data class FeatureInterval(val start:Instant,val end:Instant)
data class FeatureNight(val feature:MarsFeature,val intervals:List<FeatureInterval>,val transits:List<Instant>)
object SurfaceFeatures {
    // USGS/IAU Gazetteer facts, retrieved 2026-12-23. Planetocentric latitude.
    // Olympus/Valles use selected MDIM 2.1 network. Albedo names use the Gazetteer albedo centres.
    val gazetteerCatalogue=listOf(MarsFeature(5795,"Syrtis Major",9.88,290.0),MarsFeature(4453,"Olympus Mons",18.65,133.80),
        MarsFeature(6288,"Valles Marineris",-14.01,58.59),MarsFeature(1779,"Elysium",24.74,210.0),MarsFeature(3663,"Mare Acidalium",44.66,30.0))
    // Gazetteer table longitudes are east-positive; converted here to west-positive.
    val gazetteerLandmarks=gazetteerCatalogue+listOf(MarsFeature(2429,"Hellas",-39.67,290.0),MarsFeature(5947,"Tharsis",0.0,100.0),
        MarsFeature(5624,"Solis Lacus",-27.72,90.0),MarsFeature(5568,"Sinus Meridiani",-4.94,0.0),
        MarsFeature(6259,"Utopia",49.67,250.0),MarsFeature(3688,"Mare Sirenum",-29.71,155.0),
        MarsFeature(3669,"Mare Cimmerium",-19.78,220.0),MarsFeature(369,"Argyre",-44.66,25.0))
    // Approximate campaign planning centres, matching the reference. Gazetteer facts remain available separately.
    val catalogue=listOf(MarsFeature(5795,"Syrtis Major",8.0,290.0),MarsFeature(4453,"Olympus Mons",18.0,134.0),MarsFeature(6288,"Valles Marineris",-12.0,60.0),MarsFeature(1779,"Elysium",25.0,213.0),MarsFeature(3663,"Mare Acidalium",45.0,30.0))
    val landmarks=catalogue+listOf(MarsFeature(2429,"Hellas",-42.0,290.0),MarsFeature(5947,"Tharsis",0.0,112.0),MarsFeature(5624,"Solis Lacus",-26.0,85.0),MarsFeature(5568,"Sinus Meridiani",-3.0,0.0),MarsFeature(6259,"Utopia",47.0,248.0),MarsFeature(3688,"Mare Sirenum",-30.0,155.0),MarsFeature(3669,"Mare Cimmerium",-20.0,215.0),MarsFeature(369,"Argyre",-50.0,43.0))
    fun view(g:MarsGeometry,f:MarsFeature):FeatureView {
        val normal=g.surface(f.latitude,f.longitudeWest)
        return FeatureView(Math.toDegrees(acos(normal.z.coerceIn(-1.0,1.0))),Math.toDegrees(asin(normal.dot(g.sunInView).coerceIn(-1.0,1.0))))
    }
    fun night(samples:List<SkySample>,minAltitude:Double,maxSun:Double,checkCancelled:()->Unit={}):List<FeatureNight> {
        require(samples.zipWithNext().all{(a,b)->b.instant>a.instant})
        val science=MarsScience()
        val geometries=samples.map {checkCancelled();(science.geometry(it.instant) as? Calculation.Available)?.value}
        return catalogue.map {feature->
            val intervals=mutableListOf<FeatureInterval>();val transits=mutableListOf<Instant>()
            var start:Instant?=null;var last:Instant?=null
            fun close(){val a=start;val b=last;if(a!=null&&b!=null&&b>a)intervals+=FeatureInterval(a,b);start=null;last=null}
            var previous:Pair<Instant,Double>?=null
            samples.forEachIndexed {i,s->
                checkCancelled()
                if(last!=null&&Duration.between(last,s.instant)>Duration.ofMinutes(10))close()
                val g=geometries[i]
                if(g!=null) {
                    val d=wrapDegrees(g.centralMeridianWest-feature.longitudeWest+180)-180
                    val p=previous
                    if(p!=null&&Duration.between(p.first,s.instant)<=Duration.ofMinutes(10)&&p.second<=0&&d>0&&d-p.second<180) {
                        var lo=p.first;var hi=s.instant
                        while(Duration.between(lo,hi).seconds>15) {
                            val mid=lo.plusMillis(Duration.between(lo,hi).toMillis()/2)
                            val mg=(science.geometry(mid) as? Calculation.Available)?.value ?: break
                            if(wrapDegrees(mg.centralMeridianWest-feature.longitudeWest+180)-180>0)hi=mid else lo=mid
                        }
                        transits+=lo.plusMillis(Duration.between(lo,hi).toMillis()/2)
                    }
                    previous=s.instant to d
                } else previous=null
                if(g!=null&&view(g,feature).visible&&s.marsAltitude!=null&&s.marsAltitude>=minAltitude&&s.sunAltitude!=null&&s.sunAltitude<=maxSun) {
                    if(start==null)start=s.instant;last=s.instant
                }else close()
            }
            close();FeatureNight(feature,intervals,transits)
        }
    }
}
