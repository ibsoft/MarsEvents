package org.marsevents.core

import io.github.cosinekitty.astronomy.*
import java.time.*
import kotlin.math.*

/** All angles are degrees; longitude positive east; elevation metres above ellipsoid. */
data class Site(val id: String, val name: String, val latitude: Double, val longitude: Double,
                val elevation: Double, val zoneId: String, val horizon: Double = 0.0) {
    init {
        require(id.isNotBlank() && name.isNotBlank() && name.length <= 100)
        require(latitude.isFinite() && latitude in -90.0..90.0)
        require(longitude.isFinite() && longitude in -180.0..180.0)
        require(elevation.isFinite() && elevation in -500.0..10000.0)
        require(horizon.isFinite() && horizon in 0.0..60.0)
        require(zoneId in ZoneId.getAvailableZoneIds())
    }
    val zone: ZoneId get() = ZoneId.of(zoneId)
    internal val observer: Observer get() = Observer(latitude, longitude, elevation)
}

enum class Target(val body: Body) {
    SUN(Body.Sun), MOON(Body.Moon), MARS(Body.Mars)
}
enum class Support { EXPERIMENTAL, VALIDATED, UNSUPPORTED }
data class Position(val target: Target, val instant: Instant, val altitude: Double, val azimuth: Double,
                    val rightAscensionHours: Double, val declination: Double, val distanceAu: Double)
data class Crossing(val kind: Kind, val instant: Instant) {
    enum class Kind { SUNRISE, SUNSET, CIVIL_DAWN, CIVIL_DUSK, NAUTICAL_DAWN, NAUTICAL_DUSK,
        ASTRO_DAWN, ASTRO_DUSK, TARGET_RISE, TARGET_SET }
}
data class Night(val start: Instant, val end: Instant, val crossings: List<Crossing>)
sealed interface Calculation<out T> {
    data class Available<T>(val value: T): Calculation<T>
    data object OutOfCoverage: Calculation<Nothing>
    data object Unavailable: Calculation<Nothing>
    data object Unsupported: Calculation<Nothing>
}

/** Adapter boundary. No network, Android, mutable global clock or UI dependency. */
interface Ephemeris {
    fun position(target: Target, instant: Instant, site: Site): Calculation<Position>
    fun night(date: LocalDate, target: Target, site: Site): Calculation<Night>
}

class AstronomyEngine: Ephemeris {
    companion object {
        // Engineering scope, NOT a claim of independent accuracy throughout this interval.
        val first: Instant = Instant.parse("2000-01-01T00:00:00Z")
        val last: Instant = Instant.parse("2051-01-01T00:00:00Z")
        const val source = "Astronomy Engine 2.1.19 (MIT)"
    }
    fun supported(instant: Instant) = instant >= first && instant < last
    override fun position(target: Target, instant: Instant, site: Site): Calculation<Position> {
        if (!supported(instant)) return Calculation.OutOfCoverage
        val t = instant.toAstroTime()
        val eq = equator(target.body, t, site.observer, EquatorEpoch.OfDate, Aberration.Corrected)
        val hor = horizon(t, site.observer, eq.ra, eq.dec, Refraction.None)
        return Calculation.Available(Position(target, instant, hor.altitude, hor.azimuth, eq.ra, eq.dec, eq.dist))
    }
    /** A local observing night is local noon to the following noon (23/24/25h on DST dates). */
    override fun night(date: LocalDate, target: Target, site: Site): Calculation<Night> {
        val start = date.atTime(12, 0).atZone(site.zone).toInstant()
        val end = date.plusDays(1).atTime(12, 0).atZone(site.zone).toInstant()
        if (!supported(start) || !supported(end)) return Calculation.OutOfCoverage
        val days = Duration.between(start, end).seconds / 86400.0
        val events = mutableListOf<Crossing>()
        fun add(body: Body, angle: Double?, direction: Direction, kind: Crossing.Kind) {
            val t = if (angle == null) searchRiseSet(body, site.observer, direction, start.toAstroTime(), days)
                    else searchAltitude(body, site.observer, direction, start.toAstroTime(), days, angle)
            t?.toInstant()?.takeIf { it >= start && it < end }?.let { events += Crossing(kind, it) }
        }
        add(Body.Sun, null, Direction.Rise, Crossing.Kind.SUNRISE)
        add(Body.Sun, null, Direction.Set, Crossing.Kind.SUNSET)
        for ((angle, dawn, dusk) in listOf(Triple(-6.0, Crossing.Kind.CIVIL_DAWN, Crossing.Kind.CIVIL_DUSK),
            Triple(-12.0, Crossing.Kind.NAUTICAL_DAWN, Crossing.Kind.NAUTICAL_DUSK),
            Triple(-18.0, Crossing.Kind.ASTRO_DAWN, Crossing.Kind.ASTRO_DUSK))) {
            add(Body.Sun, angle, Direction.Rise, dawn); add(Body.Sun, angle, Direction.Set, dusk)
        }
        add(target.body, site.horizon, Direction.Rise, Crossing.Kind.TARGET_RISE)
        add(target.body, site.horizon, Direction.Set, Crossing.Kind.TARGET_SET)
        return Calculation.Available(Night(start, end, events.sortedBy { it.instant }))
    }
}

/** The upstream documented UTC≈UT1 approximation (<0.9s); upstream polynomial delta-T, not fixed TT−UTC. */
fun Instant.toAstroTime(): Time = Time((epochSecond - 946728000L + nano / 1e9) / 86400.0)
fun Time.toInstant(): Instant = Instant.ofEpochMilli((946728000000.0 + ut * 86400000.0).roundToLong())

/** Reject local times in DST gaps; require a selected offset for ambiguous overlaps. */
fun resolveLocal(dateTime: LocalDateTime, zone: ZoneId, selectedOffset: ZoneOffset? = null): Instant {
    val offsets = zone.rules.getValidOffsets(dateTime)
    require(offsets.isNotEmpty()) { "Nonexistent local time" }
    require(offsets.size == 1 || (selectedOffset != null && selectedOffset in offsets)) { "Ambiguous local time" }
    val offset = selectedOffset ?: offsets.single()
    require(offset in offsets)
    return dateTime.toInstant(offset)
}

fun angularSeparation(a: Position, b: Position): Double {
    val alt1 = Math.toRadians(a.altitude); val alt2 = Math.toRadians(b.altitude)
    val daz = Math.toRadians(a.azimuth - b.azimuth)
    return Math.toDegrees(acos((sin(alt1)*sin(alt2)+cos(alt1)*cos(alt2)*cos(daz)).coerceIn(-1.0,1.0)))
}
