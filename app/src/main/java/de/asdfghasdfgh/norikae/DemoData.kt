package de.asdfghasdfgh.norikae

import de.asdfghasdfgh.norikae.api.GeoArea
import de.asdfghasdfgh.norikae.api.GeoMatch
import de.asdfghasdfgh.norikae.api.Itinerary
import de.asdfghasdfgh.norikae.api.PlanLeg
import de.asdfghasdfgh.norikae.api.PlanStop
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Invented content for `-Pdemo` builds. Every name, coordinate and time is made
 * up, so screenshots look the same on every phone and nothing leaves the device.
 */
internal object DemoData {

    private fun stop(name: String, id: String, lat: Double, lon: Double) = GeoMatch(
        type = "STOP",
        name = name,
        id = id,
        lat = lat,
        lon = lon,
        areas = listOf(GeoArea(name = "Demo City", default = true)),
    )

    val from: GeoMatch = stop("Sample Square", "demo:sample-square", 52.5000, 13.4000)
    val to: GeoMatch = stop("Demo Station", "demo:demo-station", 52.5100, 13.4200)

    val favorites: List<GeoMatch> = listOf(
        from,
        stop("Central Plaza", "demo:central-plaza", 52.5050, 13.4100),
    )

    /** What the picker's type-ahead finds, so search works without the network. */
    val places: List<GeoMatch> = favorites + to

    val nearby: List<NearbyStop> = listOf(
        NearbyStop(stop("Demo Stop", "demo:demo-stop", 52.5009, 13.4012), 180),
        NearbyStop(from, 240),
    )

    val trips: List<Itinerary> by lazy { demoTrips() }

    private fun demoTrips(): List<Itinerary> = listOf(
        itinerary(
            start = 8 * 60 + 12,
            end = 8 * 60 + 34,
            transfers = 0,
            legs = listOf(
                walk(minutes = 4, metres = 280.0),
                transit(
                    mode = "TRAM",
                    line = "M4",
                    headsign = "Demo Station",
                    from = "Sample Square", fromTrack = "2",
                    to = "Central Plaza", toTrack = "1",
                    start = 8 * 60 + 16, end = 8 * 60 + 28,
                ),
                walk(minutes = 6, metres = 460.0),
            ),
        ),
        itinerary(
            start = 8 * 60 + 21,
            end = 8 * 60 + 49,
            transfers = 1,
            legs = listOf(
                walk(minutes = 3, metres = 210.0),
                transit(
                    mode = "BUS",
                    line = "120",
                    headsign = "Market Street",
                    from = "Sample Square", fromTrack = null,
                    to = "Market Street", toTrack = null,
                    start = 8 * 60 + 24, end = 8 * 60 + 34,
                ),
                transit(
                    mode = "BUS",
                    line = "5",
                    headsign = "Demo Station",
                    from = "Market Street", fromTrack = null,
                    to = "Demo Station", toTrack = "3",
                    start = 8 * 60 + 37, end = 8 * 60 + 45,
                ),
                walk(minutes = 4, metres = 300.0),
            ),
        ),
        itinerary(
            start = 8 * 60 + 30,
            end = 8 * 60 + 50,
            transfers = 0,
            legs = listOf(
                walk(minutes = 6, metres = 420.0),
                transit(
                    mode = "SUBWAY",
                    line = "U2",
                    headsign = "Demo Station",
                    from = "Sample Square", fromTrack = null,
                    to = "Demo Station", toTrack = null,
                    start = 8 * 60 + 36, end = 8 * 60 + 46,
                ),
                walk(minutes = 4, metres = 290.0),
            ),
        ),
    )

    // Walk legs carry no geometry or steps on purpose: the detail screen then
    // offers no directions, so the map (and its tiles) never open in a demo.
    private fun walk(minutes: Long, metres: Double) = PlanLeg(
        mode = "WALK",
        duration = minutes * 60,
        distance = metres,
    )

    private fun transit(
        mode: String,
        line: String,
        headsign: String,
        from: String,
        fromTrack: String?,
        to: String,
        toTrack: String?,
        start: Int,
        end: Int,
    ): PlanLeg {
        val startTime = at(start)
        val endTime = at(end)
        return PlanLeg(
            mode = mode,
            routeShortName = line,
            headsign = headsign,
            startTime = startTime,
            endTime = endTime,
            scheduledStartTime = startTime,
            scheduledEndTime = endTime,
            duration = ((end - start) * 60).toLong(),
            from = PlanStop(from, fromTrack),
            to = PlanStop(to, toTrack),
        )
    }

    private fun itinerary(start: Int, end: Int, transfers: Int, legs: List<PlanLeg>) = Itinerary(
        startTime = at(start),
        endTime = at(end),
        duration = ((end - start) * 60).toLong(),
        transfers = transfers,
        legs = legs,
    )

    /** Today at the sample clock time, in the device's own offset. */
    private fun at(minutes: Int): String = LocalDate.now()
        .atTime(LocalTime.of(minutes / 60, minutes % 60))
        .atZone(ZoneId.systemDefault())
        .toOffsetDateTime()
        .toString()
}
