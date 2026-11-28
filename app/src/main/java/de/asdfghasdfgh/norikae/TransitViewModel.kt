package de.asdfghasdfgh.norikae

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.asdfghasdfgh.norikae.api.GeoMatch
import de.asdfghasdfgh.norikae.api.Itinerary
import de.asdfghasdfgh.norikae.api.createTransitousApi
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** What the plan may use: everything, local transport only, or long-distance only. */
enum class TransitFilter { All, Local, LongDistance }

/** A stop around the last fix, with the straight-line distance in metres. */
data class NearbyStop(val match: GeoMatch, val metres: Int)

class TransitViewModel(application: Application) : AndroidViewModel(application) {

    private val transitous by lazy { createTransitousApi() }
    private val prefs by lazy { application.getSharedPreferences("norikae", Context.MODE_PRIVATE) }

    var fromPlace by mutableStateOf<GeoMatch?>(null)
    var toPlace by mutableStateOf<GeoMatch?>(null)
    var homePlace by mutableStateOf<GeoMatch?>(null); private set
    var departAt by mutableStateOf<OffsetDateTime?>(null); private set // null = leave now
    var arriveBy by mutableStateOf(false); private set
    var transitFilter by mutableStateOf(TransitFilter.All); private set
    var trips by mutableStateOf<List<Itinerary>>(emptyList()); private set
    var isPlanning by mutableStateOf(false); private set
    var planError by mutableStateOf<String?>(null); private set
    var hasPlanned by mutableStateOf(false); private set

    var placeResults by mutableStateOf<List<GeoMatch>>(emptyList()); private set
    var nearbyStops by mutableStateOf<List<NearbyStop>>(emptyList()); private set
    var recentPlaces by mutableStateOf<List<GeoMatch>>(emptyList()); private set
    var favoritePlaces by mutableStateOf<List<GeoMatch>>(emptyList()); private set
    private var placeSearchJob: Job? = null

    init {
        if (BuildConfig.DEMO) {
            // The screenshot build starts on invented places and skips the stored
            // ones, so every device opens on the same screen.
            fromPlace = DemoData.from
            toPlace = DemoData.to
            homePlace = DemoData.from
            favoritePlaces = DemoData.favorites
            nearbyStops = DemoData.nearby
            transitFilter = TransitFilter.All
        } else {
            recentPlaces = loadPlaces("recent_places")
            favoritePlaces = loadPlaces("favorite_places")
            homePlace = loadPlace("home_place")
            // A stored start point fills the from field as the app opens, so the
            // usual commute is one tap away; without one the field stays empty.
            fromPlace = homePlace
            transitFilter = runCatching {
                TransitFilter.valueOf(prefs.getString("transit_filter", "") ?: "")
            }.getOrDefault(TransitFilter.All)
        }
    }

    /** Remember a picked place; most recent first, deduplicated, persisted. */
    fun addRecentPlace(match: GeoMatch) {
        recentPlaces = (listOf(match) + recentPlaces.filterNot { samePlace(it, match) }).take(8)
        savePlaces("recent_places", recentPlaces)
    }

    fun removeRecentPlace(match: GeoMatch) {
        recentPlaces = recentPlaces.filterNot { samePlace(it, match) }
        savePlaces("recent_places", recentPlaces)
    }

    fun isFavorite(match: GeoMatch): Boolean = favoritePlaces.any { samePlace(it, match) }

    fun toggleFavorite(match: GeoMatch) {
        favoritePlaces =
            if (isFavorite(match)) favoritePlaces.filterNot { samePlace(it, match) }
            else favoritePlaces + match
        savePlaces("favorite_places", favoritePlaces)
    }

    private fun samePlace(a: GeoMatch, b: GeoMatch) = a.name == b.name && a.city == b.city

    private fun loadPlaces(key: String): List<GeoMatch> = runCatching {
        Gson().fromJson(prefs.getString(key, null), Array<GeoMatch>::class.java)?.toList()
    }.getOrNull().orEmpty()

    private fun loadPlace(key: String): GeoMatch? = runCatching {
        Gson().fromJson(prefs.getString(key, null), GeoMatch::class.java)
    }.getOrNull()

    private fun savePlaces(key: String, places: List<GeoMatch>) {
        prefs.edit().putString(key, Gson().toJson(places)).apply()
    }

    /** Set where the user usually leaves from; it is also the current "from". */
    fun setHome(match: GeoMatch) {
        homePlace = match
        fromPlace = match
        prefs.edit().putString("home_place", Gson().toJson(match)).apply()
    }

    /** Make a saved place the destination, as picking it in the list would. */
    fun setDestination(match: GeoMatch) {
        addRecentPlace(match)
        toPlace = match
    }

    /** Take a nearby stop as the departure; the rest of the plan is untouched. */
    fun useAsDeparture(match: GeoMatch) {
        fromPlace = match
    }

    /**
     * The two stops nearest one fix. The fix is only used for this query and
     * is deliberately not stored; without a usable one the list stays empty.
     */
    fun loadNearby(lat: Double, lon: Double) {
        // Demo stops are fixed; no fix is read and no query is sent.
        if (BuildConfig.DEMO) return
        viewModelScope.launch {
            runCatching { transitous.reverseGeocode("$lat,$lon") }
                .onSuccess { matches ->
                    nearbyStops = matches
                        .filter { it.type == "STOP" && it.name != null }
                        .map { NearbyStop(it, metresBetween(lat, lon, it)) }
                        .sortedBy { it.metres }
                        .take(2)
                }
        }
    }

    fun swapPlaces() {
        val from = fromPlace
        fromPlace = toPlace
        toPlace = from
    }

    /** Set the local/long-distance filter and, when results are on screen, ask again. */
    fun selectTransitFilter(filter: TransitFilter) {
        if (filter == transitFilter) return
        transitFilter = filter
        prefs.edit().putString("transit_filter", filter.name).apply()
        if (!isPlanning && (hasPlanned || trips.isNotEmpty()) && fromPlace != null && toPlace != null) planTrip()
    }

    /** Set an explicit planning time; null returns to "leave now". */
    fun setDeparture(time: OffsetDateTime?) {
        if (time == null) resetDeparture() else departAt = time
    }

    /** Toggle between "leave at" and "arrive by"; arrive-by needs a concrete time to aim for. */
    fun toggleArriveBy() {
        arriveBy = !arriveBy
        if (arriveBy && departAt == null) {
            departAt = OffsetDateTime.now(ZoneId.systemDefault()).plusHours(1)
        }
    }

    fun resetDeparture() {
        departAt = null
        arriveBy = false
    }

    fun searchPlaces(query: String) {
        placeSearchJob?.cancel()
        if (query.length < 3) {
            placeResults = emptyList()
            return
        }
        if (BuildConfig.DEMO) {
            placeResults = DemoData.places.filter { it.name.orEmpty().contains(query, ignoreCase = true) }
            return
        }
        placeSearchJob = viewModelScope.launch {
            delay(300)
            // Failures just leave the previous type-ahead results in place
            runCatching { transitous.geocode(query) }.onSuccess { matches ->
                placeResults = matches
                    .filter { it.name != null && it.place != null }
                    .distinctBy { it.name to it.city }
                    .take(10)
            }
        }
    }

    fun planTrip() {
        if (BuildConfig.DEMO) {
            // The same results screen as a real plan, filled from DemoData.
            planError = null
            hasPlanned = true
            isPlanning = false
            trips = DemoData.trips
            return
        }
        val from = fromPlace?.place ?: return
        val to = toPlace?.place ?: return
        viewModelScope.launch {
            isPlanning = true
            planError = null
            hasPlanned = false
            runCatching {
                transitous.plan(
                    from,
                    to,
                    time = departAt?.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    arriveBy = if (arriveBy) true else null,
                    transitModes = transitFilter.transitModes(),
                )
            }
                .onSuccess { response ->
                    // Arrive-by results come back chronologically; put the itinerary
                    // arriving closest to the requested time on top
                    trips =
                        if (arriveBy) response.itineraries.sortedByDescending { it.endTime.orEmpty() }
                        else response.itineraries
                }
                .onFailure {
                    planError = it.message ?: getApplication<Application>().getString(R.string.plan_failed)
                    trips = emptyList()
                }
            hasPlanned = true
            isPlanning = false
        }
    }
}

// MOTIS transitModes. "TRANSIT" is deliberately absent from both lists: it
// expands to every mode, long-distance included. RAIL is absent for the same
// reason; the local set names its regional and suburban parts instead.
internal fun TransitFilter.transitModes(): String? = when (this) {
    TransitFilter.All -> null
    TransitFilter.Local -> LOCAL_TRANSIT_MODES
    TransitFilter.LongDistance -> LONG_DISTANCE_TRANSIT_MODES
}

private const val LOCAL_TRANSIT_MODES =
    "TRAM,SUBWAY,FERRY,BUS,REGIONAL_RAIL,SUBURBAN,FUNICULAR,AERIAL_LIFT,ODM,RIDE_SHARING,FLEX,OTHER"
private const val LONG_DISTANCE_TRANSIT_MODES =
    "HIGHSPEED_RAIL,LONG_DISTANCE,NIGHT_RAIL,COACH,AIRPLANE"

/** Straight-line metres between the fix and a stop, as the row shows it. */
private fun metresBetween(lat: Double, lon: Double, match: GeoMatch): Int {
    val toLat = match.lat ?: return Int.MAX_VALUE
    val toLon = match.lon ?: return Int.MAX_VALUE
    val dLat = Math.toRadians(toLat - lat)
    val dLon = Math.toRadians(toLon - lon)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat)) * cos(Math.toRadians(toLat)) * sin(dLon / 2) * sin(dLon / 2)
    return (2 * 6_371_000.0 * asin(min(1.0, sqrt(a)))).roundToInt()
}
