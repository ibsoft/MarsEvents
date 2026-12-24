package org.marsevents
import org.marsevents.core.*
import java.time.Instant

/** Keep machine identifiers and RFC 5545 syntax stable while localizing reader-facing fields. */
internal fun localizedCalendar(entries:List<Exports.CalendarEntry>,created:Instant)=
 Exports.entriesCalendar(entries,created,AppText.get(R.string.extra_26))
internal fun localizedCrossingCalendar(events:List<Crossing>,siteId:String,created:Instant)=
 Exports.calendar(events,siteId,created,{crossingName(it,org.marsevents.core.Target.MARS)},AppText.get(R.string.extra_27))
