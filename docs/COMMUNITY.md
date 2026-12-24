# Public observing community

The native view reads the same public Planetary Events relay as the reference: GET `/sites` and GET `/visits?from=YYYY-MM-DD&to=YYYY-MM-DD`. On 2026-12-24 these returned HTTP 200. No POST, visit telemetry or location publication is performed by the native view. Optional participation opens the official site, where the user reviews and makes the sharing choice.

`sites` is an array of [latitude, longitude, place name, country, submission count, last visit]; `total` and `visits` provide provider counters. Names and country values are displayed as text, never HTML. Sites are approximate public cells; nearby cells within 12 km are grouped when place names match or are missing, following the reference. Submission counts must not be labelled as people or observers. The searchable list exposes the same data as the pinch/pan/tap map. CSV/JSON preserve source records; PNG captures the current map view.

Visit data is [date, country, count] plus a counter-start date. Date selection is validated, the chart aggregates by date, and country totals are available as text and CSV/JSON. These are website visits, not MarsEvents users. Reads are explicit, bounded and cached through the same validated public-feed adapter as COMEA. Error responses retain the last valid data. No claim is made that the public relay will remain available indefinitely.

World outline: Natural Earth public domain, simplified by Planetary Events, reused with permission. Independent native equirectangular rendering with grid, markers, zoom and pan. The outline is not a boundary authority or surveying product. https://www.naturalearthdata.com/about/terms-of-use/

Tests use conspicuously synthetic public-location records for grouping/validation, and do not post test sites to the real community backend.
