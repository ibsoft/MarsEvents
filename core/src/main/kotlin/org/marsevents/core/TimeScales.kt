package org.marsevents.core

import io.github.cosinekitty.astronomy.Time
import java.time.Instant

/** IERS Bulletin C 72 table retrieved 2026-12-23; table expiry 2027-06-28.
 * UTC leap-second input 23:59:60 is not representable by java.time.Instant.
 * Beyond expiry retain last known offset, explicitly marked extrapolated. */
object TimeScales {
    val expiry: Instant = Instant.parse("2027-06-28T00:00:00Z")
    private val changes = listOf(
        "1999-01-01T00:00:00Z" to 32, "2006-01-01T00:00:00Z" to 33,
        "2009-01-01T00:00:00Z" to 34, "2012-07-01T00:00:00Z" to 35,
        "2015-07-01T00:00:00Z" to 36, "2017-01-01T00:00:00Z" to 37
    ).map { Instant.parse(it.first) to it.second }
    fun ttDays(instant: Instant): Double {
        require(instant >= AstronomyEngine.first)
        val taiUtc = changes.last { instant >= it.first }.second
        return instant.toAstroTime().ut + (taiUtc + 32.184) / 86400.0
    }
    fun dynamicalTime(instant: Instant): Time = Time.fromTerrestrialTime(ttDays(instant))
    fun extrapolated(instant: Instant) = instant >= expiry
}
