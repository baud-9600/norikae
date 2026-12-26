# Transit planner for the Mudita Kompakt

[![build](https://github.com/baud-9600/norikae/actions/workflows/build.yml/badge.svg)](https://github.com/baud-9600/norikae/actions/workflows/build.yml) [![Open Weights Endorsed](https://kongeskog.github.io/boycott-claude/badges/open-weights-endorsed.svg)](https://kongeskog.github.io/boycott-claude/) [![Built Without Claude](https://kongeskog.github.io/boycott-claude/badges/no-claude.svg)](https://kongeskog.github.io/boycott-claude/)

Door-to-door public transit for the Kompakt's e-ink screen: search a stop or
address, plan by departure or arrival time, read a trip leg by leg, and open a
walk leg on a black-and-white map. Routing and geocoding come from
[Transitous](https://transitous.org) (MOTIS); the map is MapLibre over
OpenFreeMap tiles. There is no API key or account, and no location history.

The launcher name is *Transit* in English and *Fahrplan* in German. The
application id is `de.asdfghasdfgh.norikae`.

| | |
|:--:|:--:|
| <img src="docs/screenshots/planner.png" width="240" alt="Planner, with sample places"> | <img src="docs/screenshots/results.png" width="240" alt="Connections, with sample data"> |
| *The planner, with sample places: from and to, the filter, and the two nearest stops* | *The sample connections: departure and arrival, the lines, the duration* |
| <img src="docs/screenshots/favourites.png" width="240" alt="Favorites, with sample places"> | <img src="docs/screenshots/about.png" width="240" alt="About, with the version and licences"> |
| *The sample starred stops* | *About: version, licence, libraries and data sources* |

Taken on a real Mudita Kompakt, with sample data.

## Where it comes from

A fork of
[berendsliedrecht/MonoTransit](https://github.com/berendsliedrecht/MonoTransit)
at `1b4d63e` (14 October 2026). The fork's `mk` branch has 29 commits on that
base: rename and package change, icon, string resources and German, the
Gradle/AGP/Kotlin upgrade, signing and release publishing, layout and the MMD
scrollbar, the local/long-distance filter, the stock bar and menu, the starting
point, the two nearest stops, the About page, the demo build, screenshots and
CI. It is not merged upstream.

| Change | Commit | Effect |
|---|---|---|
| Rename | `9eb4143` | Project and package become norikae and `de.asdfghasdfgh.norikae`; own User-Agent |
| Icon and strings | `d2c3ff2`, `10f96c7` | Mudita stock-style transfer mark; all UI text in resources, with German |
| Build stack | `f256d22` | Gradle 8.14.3, AGP 8.13.1, Kotlin 2.2.21, Compose compiler plugin |
| Signing and release | `ea770c7`, `33c91a0` | `signing/` signs debug and release; a `v*` tag verifies and attaches the APK |
| Layout | `6322916`, `40df427` | Top bar; MMD's scrollbar in its own column, so times stay clear |
| Filter | `2600862` | All / Local / Long-distance through MOTIS `transitModes` |
| Bar and settings | `d3663ac`, `63f0099` | Stock bar, menu, settings and the start point; menu, star and settings left to right |
| Nearby and About | `557ab26`, `4a38426` | Two nearest stops under the controls; libraries and privacy on the About page |
| Demo and screenshots | `5c18f55`, `799b802`, `1bf01db` | `-Pdemo` with invented places and trips; screenshots from it |
| Version and CI | `21439c2`, `ac617f7`, `c17c81a`, `d912b8d`, `45f6a78` | 0.1.1, 0.2.0 and 0.4.0; debug build on push |

The tree holds the fork's source only. The signing key, `local.properties` and
the GitHub release state are not in it. Upstream's history before `1b4d63e` is
part of the clone.

## The tree

| | |
|---|---|
| Device | Mudita Kompakt (Android 12), e-ink; `minSdk 28`, `targetSdk 35` |
| App | `de.asdfghasdfgh.norikae`, version 0.4.0 (40000), `arm64-v8a` |
| SDK | `compileSdk 36`, Java 17 |
| Build | JDK 17 (release 21), Gradle 8.14.3, AGP 8.13.1 |
| Kotlin | 2.2.21 (JVM target 17) |
| UI | MMD 1.0.2, Compose 1.9.5, MapLibre 11.11.0 |
| HTTP | Retrofit 2.11.0, OkHttp 4.12.0, `https://api.transitous.org/` |

## What it does

- Search a stop, address or place for **From** and **To**, swap them, and pick
  from favourites or the last eight places.
- Show the two nearest stops under the controls. The fix is used for that
  query and the walk map, and is not stored; it leaves the phone only as the
  query coordinates.
- Leave now, leave at a chosen time, or arrive by one. Results are five
  itineraries from Transitous's `/api/v3/plan`.
- Filter by All, Local or Long-distance; the two restricted modes send fixed
  MOTIS `transitModes` lists.
- Read a trip leg by leg: line, track, headsign, cancelled stops, duration and
  transfers.
- Open a walk leg on a monochrome map with the route, directions and the
  phone's own position; the walk screen requests fine location at runtime.
- Keep a start point in settings; it fills **From** on the next start.

The app is not an offline planner. Every place search and plan is a request to
Transitous; the walk map needs OpenFreeMap tiles.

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
certificate's SHA-256 before uploading. A push to `mk` that changes
`versionName` creates the matching `v<version>` tag and starts that workflow.

The screenshot build is made with `-Pdemo`:

```sh
./gradlew assembleDebug -Pdemo
# -> app-debug.apk as de.asdfghasdfgh.norikae.demo
```

It opens on invented places and trips, reads no location and makes no request.
It is for screenshots only and is not published.

## Getting it

Download
<https://github.com/baud-9600/norikae/releases/latest/download/norikae.apk>
and sideload it. The link always points at the newest release. The version in
this tree is 0.4.0, tagged `v0.4.0`; the newest GitHub release is v0.3.0,
tagged at the upstream base, so check the tag before expecting a feature from
this tree. `norikae.apk.sha256` sits beside the APK, and a versioned APK named
after the tag is published with each release.

## Settings

| Setting | Default | Effect |
|---|---|---|
| Filter | All | No mode filter; Local and Long-distance send fixed `transitModes` |
| Time | Leave now | Leave at or arrive by; arrive-by starts one hour ahead |
| Starting point | not set | Fills **From** at start; a new one replaces it |
| Language | system | English by default; `values-de` gives German |

The Transitous endpoint is shown in settings and is not editable:
`https://api.transitous.org/`.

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

`0.4.0`, `versionCode 40000`, is the version in this tree and is tagged
`v0.4.0`. Unit tests cover walk directions, trip rows, the mode filter,
polylines and labels; there are no instrumentation tests. Routing and the walk
map need a network connection: Transitous for plans, `tiles.openfreemap.org`
for map tiles.

The demo build skips the walk map and the GPS fix, so the map and the location
permission are only exercised on a real install.

The CI step that strips `org.gradle.java.home` has nothing to strip: `f256d22`
removed the macOS JDK path from `gradle.properties`. The workflow still runs
the step, and it is a no-op.

## License

MIT; see [LICENSE](LICENSE). Copyright (c) 2026 Berend Sliedrecht, as in
upstream MonoTransit. The Transitous and OpenStreetMap attribution stays with
the fork.
