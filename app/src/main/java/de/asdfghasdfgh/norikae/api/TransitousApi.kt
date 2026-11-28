package de.asdfghasdfgh.norikae.api

import de.asdfghasdfgh.norikae.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.pow

/**
 * Transitous (https://transitous.org): free community-run MOTIS routing over aggregated GTFS.
 * Door-to-door multimodal planning, no API key; intended for non-commercial use.
 */
interface TransitousApi {

    /** Free-text search for stops, addresses and places. */
    @GET("api/v1/geocode")
    suspend fun geocode(@Query("text") text: String): List<GeoMatch>

    /** Stops around a point, nearest first; used for the "In der Nähe" block. */
    @GET("api/v1/reverse-geocode")
    suspend fun reverseGeocode(
        @Query("place") place: String,
        @Query("type") type: String = "STOP",
    ): List<GeoMatch>

    @GET("api/v3/plan")
    suspend fun plan(
        @Query("fromPlace") fromPlace: String,
        @Query("toPlace") toPlace: String,
        @Query("numItineraries") numItineraries: Int = 5,
        @Query("time") time: String? = null,
        @Query("arriveBy") arriveBy: Boolean? = null,
        // Comma-separated MOTIS modes; null keeps the server default (all transit)
        @Query("transitModes") transitModes: String? = null,
    ): PlanResponse
}

/** The one routing backend; the settings screen shows it, so it lives here. */
const val TRANSITOUS_BASE_URL = "https://api.transitous.org/"

fun createTransitousApi(): TransitousApi = Retrofit.Builder()
    .baseUrl(TRANSITOUS_BASE_URL)
    .client(
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        // Transitous policy: identify app, version and a contact method
                        .header(
                            "User-Agent",
                            "Norikae/${BuildConfig.VERSION_NAME} (https://github.com/baud-9600/norikae; mk@asdfghasdfgh.de)",
                        )
                        .build(),
                )
            }
            .build(),
    )
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create(TransitousApi::class.java)

data class GeoMatch(
    val type: String? = null, // STOP, ADDRESS or PLACE
    val name: String? = null,
    val id: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val areas: List<GeoArea> = emptyList(),
) {
    val city: String? get() = areas.firstOrNull { it.default }?.name

    /** Value for the plan endpoint: stop id when available, else raw coordinates. */
    val place: String? get() = if (type == "STOP" && !id.isNullOrBlank()) id else lat?.let { "$it,$lon" }
}

data class GeoArea(val name: String? = null, val default: Boolean = false)

data class PlanResponse(val itineraries: List<Itinerary> = emptyList())

data class Itinerary(
    val startTime: String? = null,
    val endTime: String? = null,
    val duration: Long = 0, // seconds
    val transfers: Int = 0,
    val legs: List<PlanLeg> = emptyList(),
)

data class PlanLeg(
    val mode: String? = null,
    val routeShortName: String? = null,
    val headsign: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val scheduledStartTime: String? = null,
    val scheduledEndTime: String? = null,
    val duration: Long = 0, // seconds
    val distance: Double? = null, // meters, walk legs only
    val from: PlanStop? = null,
    val to: PlanStop? = null,
    val legGeometry: EncodedPolyline? = null,
    val steps: List<WalkStep> = emptyList(), // walk legs only
) {
    val isTransit: Boolean get() = mode != "WALK"
}

data class PlanStop(
    val name: String? = null,
    val track: String? = null,
    val cancelled: Boolean = false,
)

data class WalkStep(
    val distance: Double = 0.0, // meters
    val streetName: String? = null,
    val polyline: EncodedPolyline? = null,
)

data class LatLon(val lat: Double, val lon: Double)

data class EncodedPolyline(
    val points: String? = null,
    val precision: Int = 6, // decimal places; Transitous v3 sends 6
) {
    /** Google polyline algorithm with a variable precision factor. */
    fun decode(): List<LatLon> {
        val encoded = points ?: return emptyList()
        val factor = 10.0.pow(precision)
        val out = mutableListOf<LatLon>()
        var index = 0
        var lat = 0L
        var lon = 0L
        fun next(): Long {
            var result = 0L
            var shift = 0
            var b: Int
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f).toLong() shl shift)
                shift += 5
            } while (b >= 0x20)
            return if (result and 1L != 0L) (result shr 1).inv() else result shr 1
        }
        try {
            while (index < encoded.length) {
                lat += next()
                lon += next()
                out.add(LatLon(lat / factor, lon / factor))
            }
        } catch (_: IndexOutOfBoundsException) {
            // Truncated polyline: keep the points decoded so far.
        }
        return out
    }
}

private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Transitous UTC timestamp in the device's local time. */
fun String?.toPlanTime(): OffsetDateTime? = this?.let {
    runCatching { OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.systemDefault()).toOffsetDateTime() }.getOrNull()
}

fun OffsetDateTime?.asClock(): String = this?.format(CLOCK) ?: "--:--"

/**
 * "Today", "Tomorrow" or a localized day and month. The two labels and the
 * pattern come from the string resources, so the UI owns every word.
 */
fun LocalDate.asDayLabel(
    today: LocalDate,
    todayLabel: String,
    tomorrowLabel: String,
    pattern: String,
    locale: Locale = Locale.getDefault(),
): String = when (this) {
    today -> todayLabel
    today.plusDays(1) -> tomorrowLabel
    else -> format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** Clock time for today, day label plus clock otherwise. */
fun OffsetDateTime.asPlanLabel(
    today: LocalDate,
    todayLabel: String,
    tomorrowLabel: String,
    pattern: String,
    locale: Locale = Locale.getDefault(),
): String = if (toLocalDate() == today) {
    asClock()
} else {
    "${toLocalDate().asDayLabel(today, todayLabel, tomorrowLabel, pattern, locale)} ${asClock()}"
}
