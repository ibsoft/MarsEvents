package org.marsevents.core
import kotlin.math.*
/** Polar stereographic display coordinates; unit radius is 60° latitude. East-positive longitude. */
object PolarProjection {
 data class Point(val x:Double,val y:Double)
 fun project(latitude:Double,longitudeEast:Double,north:Boolean):Point {
  require(latitude.isFinite()&&longitudeEast.isFinite()&&abs(latitude)<=90)
  require(if(north)latitude>=60 else latitude<=-60)
  val r=tan(Math.toRadians((90-abs(latitude))/2))/tan(Math.toRadians(15.0))
  val l=Math.toRadians(longitudeEast)
  return Point(r*sin(l),(if(north)1 else -1)*r*cos(l))
 }
}
