# Offline Timezone Boundary Dataset Maintenance

JyotishSakha bundles a compact, pre-indexed timezone polygon dataset at
`app/src/main/assets/tz_boundaries.bin.gz` (binary format `TBND` v1), built from
the upstream [`evansiroky/timezone-boundary-builder`](https://github.com/evansiroky/timezone-boundary-builder)
GeoJSON releases (`timezones.geojson.zip`, full historical IANA zones).

## Periodic Refresh Schedule

Refresh the bundled boundary dataset whenever:
- A new IANA tzdata release changes territorial timezone boundaries (typically 1–2 times per year), or
- At least once every 6 months during routine dependency maintenance.

## Refresh Steps

1. Check the latest release tag at `https://github.com/evansiroky/timezone-boundary-builder/releases/latest` (for example, `2026f`).
2. Regenerate the compressed asset from the repository root:
   ```bash
   python3 tools/generate_tz_boundaries.py --version <RELEASE_TAG>
   ```
   Optional flags:
   - `--tolerance <degrees>`: Douglas-Peucker simplification tolerance (default `0.005`, ~550 m at the equator).
   - `--input <path>`: Use a pre-downloaded `timezones.geojson.zip`.
3. Verify the compressed asset stays well under the **10 MB** APK size guardrail:
   ```bash
   ls -lh app/src/main/assets/tz_boundaries.bin.gz
   ```
4. Run the offline timezone and geocoding unit tests to verify lookups across hemispheres, boundary edge cases, and `TimezoneSanitizer` compatibility:
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.jyotish.sakha.data.api.*"
   ```
5. Build the release APK with R8 enabled and verify APK size growth remains within budget:
   ```bash
   ./gradlew assembleRelease --build-cache --parallel --configuration-cache -x lint -x lintVitalRelease -x test
   ls -lh app/build/outputs/apk/release/app-release.apk
   ```
6. Commit the updated `app/src/main/assets/tz_boundaries.bin.gz` along with the release tag note in the commit message.
