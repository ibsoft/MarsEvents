# Selected-view and animation exports

The selected Mars view exports PNG at 1152 × 1344 pixels. GIF and silent AVC/MP4 contain 72 frames at 384 × 448 pixels, with 80 ms frame timestamps and a selected 1/6/24-hour astronomical range. Grid, named markers, pan, zoom, rotation, mirror and color mode are preserved. UTC and source credits remain outside the transformed disk.

GIF uses the original fixed-palette encoder; MP4 uses Android MediaCodec, EGL and MediaMuxer on a dedicated thread. No new encoder library was added. Encoding support varies by device; errors are shown and unfinished files removed. Files stage in private cache and are saved through the system document picker. Cancellation removes the staged file. No storage permission or automatic upload is used.

Android emulator tests passed: independent PNG/PDF readers; GIF duration and dimensions; MP4 decoding, top/bottom orientation and twelve monotonic 80 ms sample timestamps; actual Mars GIF/MP4 generation; cancellation cleanup. A real ACTION_CREATE_DOCUMENT flow saved the 14,061,609-byte GIF fixture to the emulator Downloads directory. Physical-device encoder coverage and long-run performance remain release checks.
