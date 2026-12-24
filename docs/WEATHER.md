# Weather provider contract and verification

Open-Meteo Forecast API: https://open-meteo.com/en/docs ; terms https://open-meteo.com/en/terms . Data CC BY 4.0, free endpoint non-commercial only. Commercial release requires a compatible provider plan; no plan was purchased.

Request only after a user presses the location-disclosure button. Coordinates rounded to 0.01 degrees; no site name, elevation or device identifier transmitted. Provider also sees the network IP. HTTPS only in production, no redirects or automatic retries. Up to sixteen forecast days, UTC Unix timestamps, Celsius, m/s, millimetres. Original response nulls stay unavailable. Cache remains private, is marked stale after 3 hours, and is retained on network/service/validation failure.

Primary live probe on 2026-12-23 used the public Greenwich coordinates 51.48, 0.00, not a user site. The saved forecast request has four assertions: HTTP success, UTC hour axis, array alignment for clouds and pressure-level winds, and units. All four passed with Postman CLI 1.77.0 using its URL request command plus the saved assertion script. This older CLI does not support request-file execution; v3 collection execution with JSON reporting also failed. No cloud workspace was created by init. No account is signed in, so the owner-maintained mock search was unavailable; local replay uses the recorded live response.

The initial fixture records the original seven-day request; the expanded request adds total cloud cover, dew point, gusts, sixteen-day range and an explicit model.

Fixture: core/src/test/resources/open-meteo-greenwich.json, captured from the above public probe, licensed CC BY 4.0, credit Open-Meteo. Never compiled into app production assets. Simulation evidence is recorded separately after execution.

Model selection and comparison request two independently labelled forecasts. Available length and fields depend on the model; missing values remain unavailable. Directional low/middle/high-cloud sampling is implemented on explicit request. It uses approximate layers 1.5/4/9 km above the observer, a 6-degree altitude floor and 90 km distance cap, with spherical great-circle destinations; below 3 degrees it falls back to the separately labelled site forecast. Up to three rounded locations are sent, equal locations are deduplicated, forecasts are cached and time/location changes discard mismatched results. These assumed layers are not measured cloud bases. Directional UI network behavior has not yet been end-to-end tested. These are Earth weather forecasts, not direct seeing measurements or Martian weather.

Local simulation verification: `MARSEVENTS_WEATHER_SIM=http://127.0.0.1:4617/weather ./gradlew :core:test --tests org.marsevents.core.WeatherHttpTest --rerun-tasks` passed. Seven GET requests were observed in the Postman simulation log. Success, null cloud data, unit mismatch, 2 MiB size cap, 429/Retry-After, 503 HTML and bounded timeout all matched the expected client result. These are replay/injected conditions, separate from the four live assertions.

Expanded live verification: Best Match and ECMWF IFS 0.25° each passed the four saved assertions and returned 384 hourly entries with 27 weather variables. Separate recorded fixtures cover these responses, null tail values and suffixed model keys. The Android emulator also passed the real-network optional Greenwich test. Other selectable models have not each been live-validated; provider errors are shown without substituting a different model.

The ECMWF live fixture contains precipitation −0.03 mm at three hours. Negative precipitation samples are converted to unavailable (null), never clamped to zero; other fields and hours remain intact. Wrong units, misaligned times, excessive payloads and invalid cloud percentages still reject the response.

## Additional Android verification
The opt-in live WeatherFlowTest passed on the dedicated API 35 emulator: site forecast followed by three directional-layer forecast requests, with all three private cache entries confirmed. This is coverage of that public Athens fixture and provider availability at test time, not all ten model providers or all locations.
