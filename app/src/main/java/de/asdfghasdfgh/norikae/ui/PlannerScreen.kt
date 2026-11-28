package de.asdfghasdfgh.norikae.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Subway
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.Tram
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.asdfghasdfgh.norikae.BuildConfig
import de.asdfghasdfgh.norikae.R
import de.asdfghasdfgh.norikae.TransitFilter
import de.asdfghasdfgh.norikae.TransitViewModel
import de.asdfghasdfgh.norikae.api.GeoMatch
import de.asdfghasdfgh.norikae.api.Itinerary
import de.asdfghasdfgh.norikae.api.PlanLeg
import de.asdfghasdfgh.norikae.api.asClock
import de.asdfghasdfgh.norikae.api.toPlanTime
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.lazy.LazyColumnMMD
import com.mudita.mmd.components.text.TextMMD

private enum class PickTarget { From, To }

@Composable
fun PlannerScreen(viewModel: TransitViewModel) {
    var picking by remember { mutableStateOf<PickTarget?>(null) }
    var pickingTime by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Itinerary?>(null) }
    var walking by remember { mutableStateOf<PlanLeg?>(null) }
    var menu by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }
    var connections by remember { mutableStateOf(false) }
    var favoritesOpen by remember { mutableStateOf(false) }

    val walk = walking
    if (walk != null) {
        WalkScreen(leg = walk, onBack = { walking = null })
        return
    }

    val detail = selected
    if (detail != null) {
        TripDetailScreen(itinerary = detail, onBack = { selected = null }, onWalk = { walking = it })
        return
    }

    if (connections) {
        ConnectionsScreen(
            viewModel = viewModel,
            onBack = { connections = false },
            onSelectTrip = { selected = it },
        )
        return
    }

    if (favoritesOpen) {
        FavoritesScreen(viewModel, onBack = { favoritesOpen = false })
        return
    }

    if (pickingTime) {
        DepartureTimePicker(
            initial = viewModel.departAt,
            onConfirm = {
                viewModel.setDeparture(it)
                pickingTime = false
            },
            onDismiss = { pickingTime = false },
        )
        return
    }

    val pick = picking
    if (pick != null) {
        var query by remember(pick) { mutableStateOf("") }
        fun matches(m: GeoMatch) = query.isBlank() || m.name.orEmpty().contains(query, ignoreCase = true)
        val favorites = viewModel.favoritePlaces.filter(::matches)
        val recents = viewModel.recentPlaces
            .filter(::matches)
            .filterNot { viewModel.isFavorite(it) }
        val results = viewModel.placeResults
            .filter { query.isNotBlank() }
            .filterNot { r -> (favorites + recents).any { it.name == r.name && it.city == r.city } }
        val favoriteLabel = stringResource(R.string.favorite)
        val recentLabel = stringResource(R.string.recent)
        val stopLabel = stringResource(R.string.stop)
        val addressLabel = stringResource(R.string.address)
        SearchPicker(
            placeholder = stringResource(if (pick == PickTarget.From) R.string.from_hint else R.string.to_hint),
            query = query,
            onQueryChange = {
                query = it
                viewModel.searchPlaces(it)
            },
            entries = favorites.map { match ->
                PickerEntry(
                    match.name.orEmpty(),
                    listOfNotNull(favoriteLabel, match.city).joinToString(", "),
                    match,
                    favorite = true,
                )
            } + recents.map { match ->
                PickerEntry(
                    match.name.orEmpty(),
                    listOfNotNull(recentLabel, match.city).joinToString(", "),
                    match,
                )
            } + results.map { match ->
                PickerEntry(
                    match.name.orEmpty(),
                    placeSublabel(match, stopLabel, addressLabel),
                    match,
                )
            },
            onSelect = { match ->
                viewModel.addRecentPlace(match)
                if (pick == PickTarget.From) viewModel.fromPlace = match else viewModel.toPlace = match
                picking = null
            },
            onDismiss = { picking = null },
            onToggleFavorite = viewModel::toggleFavorite,
            onLongPress = viewModel::removeRecentPlace,
        )
        return
    }

    if (settings) {
        SettingsScreen(viewModel, onBack = { settings = false })
        return
    }

    if (about) {
        AboutScreen(onBack = { about = false })
        return
    }

    if (menu) {
        MenuScreen(
            onBack = { menu = false },
            onSettings = {
                menu = false
                settings = true
            },
            onAbout = {
                menu = false
                about = true
            },
        )
        return
    }

    PlannerContent(
        viewModel = viewModel,
        onPickFrom = { picking = PickTarget.From },
        onPickTo = { picking = PickTarget.To },
        onPickTime = { pickingTime = true },
        onPlan = {
            viewModel.planTrip()
            connections = true
        },
        onOpenFavorites = { favoritesOpen = true },
        onOpenMenu = { menu = true },
        onOpenSettings = { settings = true },
    )
}

private fun placeSublabel(match: GeoMatch, stopLabel: String, addressLabel: String): String? {
    val type = when (match.type) {
        "STOP" -> stopLabel
        "ADDRESS" -> addressLabel
        else -> null
    }
    return listOfNotNull(type, match.city).joinToString(", ").ifBlank { null }
}

@Composable
private fun PlannerContent(
    viewModel: TransitViewModel,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onPickTime: () -> Unit,
    onPlan: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    RequestNearbyStops(viewModel)
    val destination = viewModel.toPlace
    val favorite = destination != null && viewModel.isFavorite(destination)
    // The main screen's bar, as in the other apps; the screens pushed from it
    // bring their own bar with a back arrow. The star fills with the current
    // destination and opens the saved places.
    Screen(
        stringResource(R.string.app_name),
        actions = {
            // Left to right: menu, favorites, settings.
            BarIcon(BarIcons.More, onOpenMenu)
            BarIcon(if (favorite) BarIcons.StarFilled else BarIcons.Star, onOpenFavorites)
            BarIcon(BarIcons.Settings, onOpenSettings)
        },
    ) {
        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButtonMMD(onClick = onPickFrom, modifier = Modifier.fillMaxWidth()) {
                            TextMMD(viewModel.fromPlace?.name ?: stringResource(R.string.from), fontSize = 16.sp)
                        }
                        OutlinedButtonMMD(onClick = onPickTo, modifier = Modifier.fillMaxWidth()) {
                            TextMMD(viewModel.toPlace?.name ?: stringResource(R.string.to), fontSize = 16.sp)
                        }
                    }
                    IconButton(onClick = viewModel::swapPlaces) {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = stringResource(R.string.cd_swap),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButtonMMD(onClick = viewModel::toggleArriveBy) {
                        TextMMD(
                            stringResource(if (viewModel.arriveBy) R.string.arrive else R.string.leave),
                            fontSize = 16.sp,
                        )
                    }
                    OutlinedButtonMMD(onClick = onPickTime, modifier = Modifier.weight(1f)) {
                        TextMMD(viewModel.departAt.planLabel(), fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterButton(
                        label = stringResource(R.string.filter_all),
                        selected = viewModel.transitFilter == TransitFilter.All,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTransitFilter(TransitFilter.All) },
                    )
                    FilterButton(
                        label = stringResource(R.string.filter_local),
                        selected = viewModel.transitFilter == TransitFilter.Local,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTransitFilter(TransitFilter.Local) },
                    )
                    FilterButton(
                        label = stringResource(R.string.filter_long_distance),
                        selected = viewModel.transitFilter == TransitFilter.LongDistance,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.selectTransitFilter(TransitFilter.LongDistance) },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                PrimaryButtonMMD(
                    onClick = onPlan,
                    enabled = viewModel.fromPlace != null && viewModel.toPlace != null && !viewModel.isPlanning,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextMMD(
                        stringResource(if (viewModel.isPlanning) R.string.planning else R.string.plan_trip),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

            }
            NearbyStops(viewModel)
            Spacer(modifier = Modifier.weight(1f))

            AttributionFooter()
        }
    }
}

/** One last-known fix for the nearby list; the fix is not kept. */
@Composable
private fun RequestNearbyStops(viewModel: TransitViewModel) {
    // The demo build ships its own stops; never ask for or read the location.
    if (BuildConfig.DEMO) return
    val context = LocalContext.current
    val granted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    LaunchedEffect(granted) {
        if (!granted) return@LaunchedEffect
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        // Updates would keep the radio busy for a list the user reads once.
        val fix = runCatching {
            manager.allProviders
                .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
                .maxByOrNull { it.time }
        }.getOrNull() ?: return@LaunchedEffect
        viewModel.loadNearby(fix.latitude, fix.longitude)
    }
}

/** The two nearest stops, silent without a fix and while a plan runs. */
@Composable
private fun NearbyStops(viewModel: TransitViewModel) {
    val stops = viewModel.nearbyStops
    if (viewModel.isPlanning || stops.isEmpty()) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp),
    ) {
        Canvas(Modifier.size(22.dp), onDraw = BarIcons.Bus)
        Spacer(Modifier.width(8.dp))
        TextMMD(
            text = stringResource(R.string.nearby),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    stops.forEach { stop ->
        ListRow(
            title = stop.match.name.orEmpty(),
            detail = distanceLabel(stop.metres),
            onClick = { viewModel.useAsDeparture(stop.match) },
        )
    }
}

/** The plan's results, one screen of their own so the form stays in place. */
@Composable
private fun ConnectionsScreen(
    viewModel: TransitViewModel,
    onBack: () -> Unit,
    onSelectTrip: (Itinerary) -> Unit,
) {
    BackHandler(onBack = onBack)
    Screen(stringResource(R.string.connections), onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            when {
                viewModel.isPlanning -> TextMMD(
                    stringResource(R.string.planning),
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                viewModel.planError != null -> TextMMD(
                    stringResource(R.string.plan_error, viewModel.planError.orEmpty()),
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                viewModel.trips.isEmpty() -> TextMMD(
                    stringResource(R.string.no_results),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                else -> LazyColumnMMD(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    isScrollbarVisible = true,
                ) {
                    items(viewModel.trips.size) { index ->
                        val itinerary = viewModel.trips[index]
                        ItineraryRow(itinerary, onClick = { onSelectTrip(itinerary) })
                        if (index < viewModel.trips.lastIndex) HorizontalDividerMMD()
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    if (selected) {
        PrimaryButtonMMD(onClick = onClick, modifier = modifier) {
            TextMMD(label, fontSize = 14.sp, maxLines = 1)
        }
    } else {
        OutlinedButtonMMD(onClick = onClick, modifier = modifier) {
            TextMMD(label, fontSize = 14.sp, maxLines = 1)
        }
    }
}

// Transitous usage policy requires a visible link to its data sources page,
// and OSM attribution guidelines require crediting OpenStreetMap contributors.
@Composable
private fun AttributionFooter() {
    val context = LocalContext.current
    TextMMD(
        text = stringResource(R.string.attribution),
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://transitous.org/sources/")))
                }
            }
            .padding(vertical = 6.dp),
    )
}

@Composable
private fun ItineraryRow(itinerary: Itinerary, onClick: () -> Unit) {
    val minutes = itinerary.duration / 60
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    ) {
        TextMMD(
            text = "${itinerary.startTime.toPlanTime().asClock()} - ${itinerary.endTime.toPlanTime().asClock()}",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        LegSummary(itinerary, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        TextMMD(stringResource(R.string.duration_short, minutes / 60, minutes % 60), fontSize = 16.sp)
    }
}

// Icon plus line name while they fit (up to 2 legs), icons only up to 4,
// then a transfer count.
@Composable
private fun LegSummary(itinerary: Itinerary, modifier: Modifier = Modifier) {
    val legs = itinerary.legs.filter { it.isTransit }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier,
    ) {
        if (legs.size <= 4) {
            legs.forEachIndexed { index, leg ->
                if (index > 0) TextMMD("+", fontSize = 14.sp, modifier = Modifier.padding(horizontal = 3.dp))
                Icon(
                    imageVector = legIcon(leg.mode),
                    contentDescription = leg.displayLabel(),
                    modifier = Modifier.size(20.dp),
                )
                // Trains: the departure track is more useful at a glance than
                // the train's own ID ("EST 9381").
                val name = when (leg.mode) {
                    "BUS", "TRAM", "SUBWAY", "FERRY" -> leg.routeShortName
                    else -> leg.from?.track?.let { stringResource(R.string.track, it) } ?: leg.routeShortName
                }
                if (legs.size <= 2 && !name.isNullOrBlank()) {
                    TextMMD(
                        text = name,
                        fontSize = 14.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                }
            }
        } else {
            TextMMD(
                pluralStringResource(R.plurals.transfers, itinerary.transfers, itinerary.transfers),
                fontSize = 14.sp,
                maxLines = 1,
            )
        }
    }
}

private fun legIcon(mode: String?): ImageVector = when (mode) {
    "BUS" -> Icons.Outlined.DirectionsBus
    "TRAM" -> Icons.Outlined.Tram
    "SUBWAY" -> Icons.Outlined.Subway
    "FERRY" -> Icons.Outlined.DirectionsBoat
    else -> Icons.Outlined.Train
}
