package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
class EquipmentTest {
 private fun rig()=Equipment("synthetic","Synthetic optical fixture","Test",200.0,2000.0,2.0,30.0,10.0,50.0,null,12.0,8.0,4.0,1,"Test",0.0,false)
 @Test fun independentlyCalculatedOpticalDimensions() {
  val r=rig();assertEquals(4000.0,r.effectiveFocalMm,0.0);assertEquals(20.0,r.focalRatio,0.0)
  assertEquals(400.0,r.magnification,0.0);assertEquals(.5,r.exitPupilMm,0.0);assertEquals(.125,r.eyepieceFieldDeg,0.0)
  assertEquals(.206264806247,r.pixelScaleArcsec,1e-12);assertEquals(.1718872096,r.cameraWidthDeg,1e-9)
  assertEquals(96.96273622,r.diskPixels(20.0),1e-8)
  assertEquals(r.pixelScaleArcsec*2,r.copy(binning=2).pixelScaleArcsec,0.0)
 }
 @Test fun backupRoundTripCollisionAndInvalidData() {
  val r=rig();assertEquals(listOf(r),EquipmentBackup.decode(EquipmentBackup.encode(listOf(r))))
  val merged=EquipmentBackup.merge(listOf(r),listOf(r));assertEquals(2,merged.size);assertNotEquals(merged[0].id,merged[1].id)
  assertThrows(IllegalArgumentException::class.java){r.copy(focalMm=0.0)}
  assertThrows(IllegalArgumentException::class.java){r.copy(pixelMicrons=Double.NaN)}
  assertThrows(IllegalArgumentException::class.java){EquipmentBackup.decode(EquipmentBackup.encode(listOf(r)).replace("\"binning\":1","\"binning\":1.5"))}
 }
}
