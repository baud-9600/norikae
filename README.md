# Transit planner for the Mudita Kompakt

[![build](https://github.com/baud-9600/norikae/actions/workflows/build.yml/badge.svg)](https://github.com/baud-9600/norikae/actions/workflows/build.yml)

Door-to-door public transit for the Kompakt's e-ink screen: search a stop or
address, plan by departure or arrival time, read a trip leg by leg, and open a
walk leg on a black-and-white map. Routing and geocoding come from
[Transitous](https://transitous.org) (MOTIS); the map is MapLibre over
OpenFreeMap tiles. There is no API key or account, and the GPS fix stays on the
device.

| | |
|:--:|:--:|
| ![Planner](docs/screenshots/planner.png) | ![Connections](docs/screenshots/results.png) |
| *The planner, with sample places: from and to, the filter, and the two nearest stops* | *The sample connections: departure and arrival, the lines, the duration* |
| ![Favorites](docs/screenshots/favourites.png) | ![About](docs/screenshots/about.png) |
| *The sample starred stops* | *About: version, licence, data sources and libraries* |

Taken on a real Mudita Kompakt, with sample data.

## Where it comes from

A fork of
[berendsliedrecht/MonoTransit](https://github.com/berendsliedrecht/MonoTransit)
at `1b4d63e` (14 October 2026). The fork's `mk` branch has 17 commits on that
base: the rename and package change, icon, string resources and German, the
Gradle/AGP/Kotlin upgrade, signing, release publishing, layout fixes,
screenshots, the local/long-distance filter, version 0.1.1 and CI. It is not
merged upstream.

| Change | Commit | Effect |
|---|---|---|
| Rename | `9eb4143` | Project and package become norikae and `de.asdfghasdfgh.norikae`; own User-Agent |
| Icon | `d2c3ff2` | Mudita stock-style transfer mark |
| Strings | `10f96c7` | All UI text in resources; full German translation (`Fahrplan`) |
| Build stack | `f256d22` | Gradle 8.14.3, AGP 8.13.1, Kotlin 2.2.21 |
| Signing | `ea770c7` | `signing/` signs debug and release; no fallback key |
| Release | `33c91a0` | A `v*` tag builds, verifies and attaches the APK |
| Layout | `6322916`, `40df427` | Top bar; MMD scrollbar in its own column |
| Docs | `caec89d`, `7c8c3b0`, `f03f8af` | Screenshots of the German UI, the scrollbar and the filter |
| Filter | `2600862` | All / Local / Long-distance through MOTIS `transitModes` |
| Version | `21439c2` | `versionName 0.1.1`, `versionCode 10001` |
| CI | `d912b8d`, `45f6a78` | Debug build on push; strips any local `org.gradle.java.home` |

## The tree

| | |
|---|---|
| Device | Mudita Kompakt (Android 12), e-ink; `minSdk 28`, `targetSdk 35` |
| App | `de.asdfghasdfgh.norikae`, version 0.1.1 (10001), `arm64-v8a` |
| SDK | `compileSdk 36`, Java 17 |
| Build | JDK 17 (release workflow: 21), Gradle 8.14.3, AGP 8.13.1 |
| UI | MMD 1.0.2, Compose 1.9.5, MapLibre 11.11.0 |
| HTTP | Retrofit 2.11.0, OkHttp 4.12.0, `https://api.transitous.org/` |

## Building

```sh
git clone https://github.com/baud-9600/norikae
cd norikae
./gradlew assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

./gradlew testDebugUnitTest
# -> app/build/reports/tests/testDebugUnitTest/index.html
```

`assembleRelease` needs `signing/signing.keystore` and
`signing/signing.properties`; without them it writes an unsigned APK. The
release workflow creates both from repository secrets and checks the signing
certificate's SHA-256 before uploading.

## Getting it

Download
<https://github.com/baud-9600/norikae/releases/latest/download/norikae.apk>
and sideload it. v0.1.1 is the newest release; `norikae.apk.sha256` sits beside
the APK, and a versioned `norikae-v0.1.1.apk` is published too.

## Settings

| Setting | Default | Effect |
|---|---|---|
| Filter | All | No mode filter; Local and Long-distance send fixed MOTIS `transitModes` lists |
| Time | Leave now | Leave at or arrive by; arrive-by needs a time, one hour ahead at first |
| Language | system | English by default; `values-de` gives German |

## Data and attribution

Routing and geocoding: [Transitous](https://transitous.org), over the feeds
listed at <https://transitous.org/sources/>. Every request carries the
`User-Agent` `Norikae/<version> (https://github.com/baud-9600/norikae;
mk@asdfghasdfgh.de)`, and only the public endpoint is used.

Map and address data: ©
[OpenStreetMap](https://www.openstreetmap.org/copyright) contributors,
[ODbL](https://opendatacommons.org/licenses/odbl/). The same two lines are in
the app footer.

## Status

v0.1.1 is the version in this tree and the newest published release. Unit tests
cover walk directions, trip rows, the mode filter, polylines and labels; there
are no instrumentation tests. Routing and the walk map need a network
connection: Transitous for plans, `tiles.openfreemap.org` for map tiles.

The CI step that strips `org.gradle.java.home` has nothing to strip: `f256d22`
removed the macOS JDK path from `gradle.properties`. The workflow still runs
the step, and it is a no-op.

## License

MIT; see [LICENSE](LICENSE). Copyright (c) 2026 Berend Sliedrecht, as in
upstream MonoTransit. The Transitous and OpenStreetMap attribution stays with
the fork.
