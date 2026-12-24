package org.marsevents.core
import java.time.*
object ReferenceIntervals {
    fun fromSamples(times:List<Instant>,active:List<Boolean>):List<FeatureInterval> {
        require(times.size==active.size&&times.zipWithNext().all{(a,b)->b>a})
        val windows=mutableListOf<FeatureInterval>();var start:Instant?=null
        times.forEachIndexed {i,t->
            if(active[i]&&start==null)start=t
            if((!active[i]||i==times.lastIndex)&&start!=null){val a=checkNotNull(start);if(t>a)windows+=FeatureInterval(a,t);start=null}
        }
        val merged=mutableListOf<FeatureInterval>()
        windows.forEach {next->val last=merged.lastOrNull()
            if(last!=null&&Duration.between(last.end,next.start)<=Duration.ofMinutes(30))merged[merged.lastIndex]=FeatureInterval(last.start,next.end) else merged+=next
        }
        return merged.filter{Duration.between(it.start,it.end)>=Duration.ofMinutes(20)}
    }
}
