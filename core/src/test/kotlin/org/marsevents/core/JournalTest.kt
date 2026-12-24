package org.marsevents.core
import org.junit.Test
import org.junit.Assert.*
import java.time.Instant
class JournalTest {
 private fun session()=JournalSession("synthetic","Synthetic test",Instant.parse("2026-10-25T01:30:00Z"),"Europe/Athens","Private fixture",38.0,24.0,"=formula\nline","Fixture rig","User-entered","test",4,emptyList(),"Synthetic test only")
 @Test fun redactedPortableExportAndExplicitLocationRoundTrip() {
  val s=session();val redacted=JournalBackup.decode(JournalBackup.encode(listOf(s))).sessions.single()
  assertNull(redacted.latitude);assertEquals("Private site",redacted.siteName);assertEquals(s.notes,redacted.notes)
  assertEquals(s,JournalBackup.decode(JournalBackup.index(listOf(s))).sessions.single())
  assertTrue(JournalBackup.csv(listOf(s)).contains("'=formula"));assertFalse(JournalBackup.csv(listOf(s)).contains("Private fixture"))
  val copies=JournalBackup.importCopies(listOf(s),listOf(s));assertNotEquals(copies[0].id,copies[1].id)
 }
 @Test fun rejectUnsafePhotoNamesAndFutureSchema() {
  assertThrows(IllegalArgumentException::class.java){session().copy(photos=listOf("../private.jpg"))}
  assertThrows(IllegalArgumentException::class.java){JournalBackup.decode(JournalBackup.encode(listOf(session())).replace("\"schema\":1","\"schema\":2"))}
  assertThrows(IllegalArgumentException::class.java){session().copy(latitude=Double.NaN)}
 }
}
