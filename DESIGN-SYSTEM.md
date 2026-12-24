# AstroChronos — premium original design system

## Visual direction

A quiet professional observatory instrument, not a game. Planetary rendering is a principal visual focal point, not decoration. Make all charts scientifically interpretable. Original wordmark and icon concept: an orbital arc intersecting a time marker around a planet silhouette, with a legible monochrome version. Generate original assets when needed and document usage rights. No reliance on the reference site's appearance.

Suggested base dark tokens (verify actual contrast per screen): background #090E18, surface #111C2B, elevated #19283A, primary text #EDF4FC, secondary #A7B7CA, accent #6DD8E8, event highlight #FFC477, success #73D7AB, critical #FF808D. Use semantic statuses with labels and icons, never color alone. Light and system-following themes optional but complete when offered. Night vision: black background, deep red surfaces, red typography and red status icons differentiated by shape, not green/cyan/white. Replace bright images with low-luminance red filters or monochrome schematic during red mode. Include configurable dimness and obvious exit. Respect system brightness/accessibility; don't guarantee dark adaptation outside the app.

Typography: system or appropriately licensed humanist sans, tabular figures for times and measurements, concise screen headings. Use clear units beside values. Base layout grid 8dp; typically 16–24dp margins; minimum 48dp touch targets. Titles, body, labels and data figures scale with Android font scale; avoid truncating times, numeric units and translated text.

## Navigation and reference layouts

**Tonight:** Header with site switcher and date/UTC toggle. Hero panel shows next useful event or informative empty state with actual planet graphic. Compact timeline aligns time, event, altitude, twilight and weather. Secondary cards: best observing window, cloud/upper air, Moon and next targets. Primary action opens detailed simulator. Avoid generic welcome banners, filler badges and redundant titles.

**Events:** Calendar/list switch, date range and category filters. Timeline grouped by local observing night (including evening-to-morning). Row: planet/event glyph, meaningful title, start/peak/end or appropriate instant, local/UTC value, observable interval, significance or uncertainty. Event details: interactive geometry, local horizon graph, contacts with legend, source, confidence and coverage, reminder/export/favorite actions. Calendar list supports screen readers; preserve scroll position and filters.

**Solar System:** Select planet with distinctive but coherent artwork. Simulator canvas, compact planetary measurements, time slider plus play/pause, Now, step, speed and fullscreen; pinch zoom and double tap reset as supplementary actions, not only way to operate. Use separate system-wide and disk closeup modes; clearly indicate nonphysical size scaling. Moons/shadows label with optional collision-free names. Coordinate arrows and orientation indicator always accessible. Show precise date and time; render dates only in model's valid range or show limitation.

**Observatory:** Site, equipment cards and tonight's active rig, camera/eyepiece FOV preview (angular units, north/east arrows, scale bar). Session journal: searchable list, chronological notes and attachment previews. Professional PDF output is a clean static report with date, site (optional), event, table, diagrams and provenance.

**More:** Settings, saved sites/rigs, journal shortcut, language, notifications, red mode, data pack usage, privacy, licenses, data validity and help. Each settings option has a visible effect and a sane default; avoid making an inert switch.

## Motion and charts

Compose animations should communicate continuity (e.g. panel navigation and scrub position) rather than decorative movement. Do not auto-play indefinitely outside simulator. Use reduced-motion settings and no flashing. Weather and visibility charts share horizontally aligned time axis; label local/UTC, altitude degrees, horizon, twilight thresholds; show missing data as a gap, and differentiate forecast from computed values. Tap or accessibility actions expose exact values; use contrast and pattern in red mode. Keep chart legends minimal. Implement back navigation and state restoration. Tablets: navigation rail and list-detail panes; landscape: large canvas with side controls. Foldables: avoid controls under hinge and honor insets.

## Acceptance review

Produce screenshots from actual running application for normal dark, red, large font (at least 1.5x), landscape and tablet. Test long Greek/Spanish names, numeric values and status messages. Check contrast and TalkBack labels. No decorative unlabeled controls, clipped content, overlapping labels, unreachable actions, fictitious screen data, or default sample user history in release. Run state audit for empty, loading, offline, error, permission denied, unavailable, out-of-coverage, and success for each screen.
