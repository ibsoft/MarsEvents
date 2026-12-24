package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
class PolarProjectionTest {
 @Test fun polesAndCardinalMeridiansAgreeWithMapConvention(){
  for(n in listOf(true,false)){
   val h=if(n)1 else -1
   val pole=PolarProjection.project(90.0*h,137.0,n);assertEquals(0.0,pole.x,1e-12);assertEquals(0.0,pole.y,1e-12)
   val zero=PolarProjection.project(60.0*h,0.0,n);assertEquals(0.0,zero.x,1e-12);assertEquals(h.toDouble(),zero.y,1e-12)
   val east=PolarProjection.project(60.0*h,90.0,n);assertEquals(1.0,east.x,1e-12);assertEquals(0.0,east.y,1e-12)
   val wrap=PolarProjection.project(80.0*h,450.0,n);val base=PolarProjection.project(80.0*h,90.0,n);assertEquals(base.x,wrap.x,1e-12)
  }
 }
 @Test fun borealeFallsInCorrectQuadrantAndWrongHemisphereIsRejected(){
  val p=PolarProjection.project(82.54,312.36,true);assertTrue(p.x<0);assertTrue(p.y>0)
  assertThrows(IllegalArgumentException::class.java){PolarProjection.project(-82.35,95.03,true)}
  assertThrows(IllegalArgumentException::class.java){PolarProjection.project(Double.NaN,0.0,true)}
 }
}
