package org.marsevents.core

import java.time.Instant
import kotlin.math.*

/** Independent implementation of the published NASA GISS Mars24 / Allison–McEwen equations.
 * This is a seasonal approximation, not the reference site's DE421 dataset. */
object MarsCalendar {
    private fun sinD(v:Double)=sin(Math.toRadians(v))
    private fun cosD(v:Double)=cos(Math.toRadians(v))
    data class Season(val solarLongitude:Double,val equationOfTimeDegrees:Double,val airyMeanHours:Double)
    /** Continuous planet-wide Mars Sol Date; unrelated to a rover's landing sol. */
    fun solDate(instant:Instant):Double {
        require(AstronomyEngine().supported(instant))
        return (TimeScales.ttDays(instant)-4.5)/1.0274912517+44796.0-.0009626
    }
    data class YearDate(val year:Int,val solOfYear:Int,val elapsedSols:Double,val yearLengthSols:Double)
    // NASA PDS Geosciences Node ODE: Mars-year UTC start table, retrieved 2026-12-24.
    // https://ode.rsl.wustl.edu/mars/pagehelp/Content/Web_Interface/Data_Products_Search_Tab/Search_Page.htm
    private val yearStarts=listOf(
        "1998-07-14T18:53:25Z", "2000-05-31T18:19:58Z", "2002-04-18T17:29:56Z",
        "2004-03-05T16:15:54Z", "2006-01-21T16:11:51Z", "2007-12-09T16:00:49Z",
        "2009-10-26T15:00:46Z", "2011-09-13T14:11:44Z", "2013-07-31T13:42:41Z",
        "2015-06-18T12:20:39Z", "2017-05-05T11:32:36Z", "2019-03-23T11:20:34Z",
        "2021-02-07T10:59:32Z", "2022-12-26T10:06:30Z", "2024-11-12T09:33:28Z",
        "2026-09-30T08:16:26Z", "2028-08-17T07:12:24Z", "2030-07-05T07:05:22Z"
    ).map(Instant::parse)
    /** One-based elapsed-sol convention: Sol 1 begins at northern spring equinox.
     * Uses published year starts; outside table coverage return unknown, never extrapolate silently. */
    fun yearDate(instant:Instant):YearDate? {
        val index=yearStarts.indexOfLast{instant>=it}
        if(index<0 || index>=yearStarts.lastIndex)return null
        fun sols(a:Instant,b:Instant)=java.time.Duration.between(a,b).toMillis()/1000.0/88775.244147
        val elapsed=sols(yearStarts[index],instant)
        return YearDate(index+24,floor(elapsed).toInt()+1,elapsed,sols(yearStarts[index],yearStarts[index+1]))
    }
    fun seasonIndex(ls:Double):Int {require(ls.isFinite());return (wrapDegrees(ls)/90).toInt().coerceIn(0,3)}
    fun hemisphereSeason(ls:Double,north:Boolean):String = listOf("Spring","Summer","Autumn","Winter")[(seasonIndex(ls)+if(north)0 else 2)%4]
    fun at(instant:Instant):Season {
        require(AstronomyEngine().supported(instant))
        val d=TimeScales.ttDays(instant)
        val m=19.3871+0.52402073*d
        val terms=arrayOf(doubleArrayOf(.0071,2.2353,49.409),doubleArrayOf(.0057,2.7543,168.173),
            doubleArrayOf(.0039,1.1177,191.837),doubleArrayOf(.0037,15.7866,21.736),
            doubleArrayOf(.0021,2.1354,15.704),doubleArrayOf(.0020,2.4694,95.528),doubleArrayOf(.0018,32.8493,49.095))
        val perturbation=terms.sumOf { (a,t,p)->a*cosD(.985626*d/t+p) }
        val centre=(10.691+3e-7*d)*sinD(m)+.623*sinD(2*m)+.050*sinD(3*m)+.005*sinD(4*m)+.0005*sinD(5*m)+perturbation
        val ls=wrapDegrees(270.3871+.524038496*d+centre)
        val eot=2.861*sinD(2*ls)-.071*sinD(4*ls)+.002*sinD(6*ls)-centre
        val hours=24*((d-4.5)/1.0274912517+44796-.0009626)
        return Season(ls,eot,((hours%24)+24)%24)
    }
}
