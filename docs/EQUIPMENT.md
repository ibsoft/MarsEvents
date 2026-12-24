# Equipment and Mars framing

Private equipment profiles include telescope type, aperture, focal length, reducer/Barlow factor, central obstruction, eyepiece focal length/apparent field/optional field stop, sensor dimensions, pixel pitch, binning, mount/capture notes and rotation/mirroring. There is no equipment telemetry or network lookup. No invented user equipment is prepopulated.

Formulas: effective focal length = focal length × multiplier; f-ratio = effective focal length/aperture; magnification = effective focal length/eyepiece; exit pupil = aperture/magnification; approximate eyepiece true field = apparent field/magnification (or measured field stop/focal length in radians); pixel scale = 206.26480624709636 × pixel pitch (micrometres) × binning/effective focal length (mm); camera angle = 2 atan(sensor dimension/(2f)); Mars binned diameter = apparent diameter/pixel scale.

Independent manufacturer references checked 2026-12-24:
- Celestron optical-tube manual: https://s3.amazonaws.com/celestron-site-support-files/support_files/1299179004_91024inst0405.pdf (magnification and approximate true field).
- Tele Vue, Pixel Peeping: https://televue.com/televueopticstalk/2023/08/16/pixel-peeping/ (pixel scale and sampling context).
- ICRAR, Resolving the Night Sky: https://www.icrar.org/wp-content/uploads/2021/11/Resolving-the-night-sky-updated-2021.pdf (pixel-scale equation).

The preview retains Mars/moon angular positions and disk scale within a sensor rectangle or circular eyepiece field. Pinch/pan changes display framing, not the equipment calculation. Telescope orientation applies to the sky relative to the frame. Moon point markers are visible symbols, not physical moon diameters. It does not simulate seeing, diffraction, vignetting or achievable detail; central obstruction is retained as metadata, not used to invent image quality.

Storage follows the application's existing small private-file approach: one versioned AtomicFile JSON, at most 200 profiles, bounded strict import, validated fields, import preview, collision-copy IDs and explicit deletion. No Room schema or existing data store is changed. This incremental implementation is a documented departure from the original aspirational Room architecture; future migration must preserve IDs and snapshots. Read failure disables writes and preserves the original file. Portable JSON and formula-safe CSV exports use the system document picker.
