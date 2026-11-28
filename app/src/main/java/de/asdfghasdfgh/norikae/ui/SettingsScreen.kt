package de.asdfghasdfgh.norikae.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.text.TextMMD
import de.asdfghasdfgh.norikae.BuildConfig
import de.asdfghasdfgh.norikae.R
import de.asdfghasdfgh.norikae.TransitViewModel
import de.asdfghasdfgh.norikae.api.GeoMatch
import de.asdfghasdfgh.norikae.api.TRANSITOUS_BASE_URL

private const val SOURCES_URL = "https://transitous.org/sources/"
private const val LICENSE_URL = "https://github.com/baud-9600/norikae/blob/mk/LICENSE"

/** The usual departure place, then what the app talks to and who to credit. */
@Composable
fun SettingsScreen(viewModel: TransitViewModel, onBack: () -> Unit) {
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        HomePlacePicker(viewModel, onDismiss = { picking = false })
        return
    }

    BackHandler(onBack = onBack)
    val context = LocalContext.current
    Screen(stringResource(R.string.settings), onBack) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            ListRow(
                title = stringResource(R.string.settings_home),
                detail = viewModel.homePlace?.name ?: stringResource(R.string.settings_home_unset),
                onClick = { picking = true },
            )
            ListRow(stringResource(R.string.settings_version), detail = BuildConfig.VERSION_NAME)
            ListRow(stringResource(R.string.settings_endpoint), detail = TRANSITOUS_BASE_URL)
            ListRow(stringResource(R.string.settings_sources), detail = "transitous.org/sources", onClick = { openSources(context) })
            Spacer(Modifier.height(12.dp))
            TextMMD(
                text = stringResource(R.string.attribution),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Version, licence, the libraries the build pulls in, what the app keeps and who to credit. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    Screen(stringResource(R.string.about), onBack) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            SectionTitle(stringResource(R.string.app_name))
            ListRow(stringResource(R.string.settings_version), detail = BuildConfig.VERSION_NAME)

            SectionTitle(stringResource(R.string.about_license))
            AboutLink("MIT") { open(context, LICENSE_URL) }

            SectionTitle(stringResource(R.string.about_libraries))
            LIBRARIES.forEach { (name, licence) ->
                ListRow(title = name, detail = licence)
            }

            SectionTitle(stringResource(R.string.about_privacy))
            AboutParagraph(stringResource(R.string.about_privacy_text))

            SectionTitle(stringResource(R.string.settings_sources))
            AboutParagraph(stringResource(R.string.about_sources_text))

            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * What the build actually resolves (see `app:dependencies`), grouped by
 * project so the list stays readable. Licences from the published POMs.
 */
private val LIBRARIES = listOf(
    "MapLibre Native" to "BSD-2-Clause",
    "Jetpack Compose" to "Apache-2.0",
    "Material 3" to "Apache-2.0",
    "AndroidX Libraries" to "Apache-2.0",
    "Mudita Mindful Design (MMD)" to "Apache-2.0",
    "Retrofit" to "Apache-2.0",
    "OkHttp and Okio" to "Apache-2.0",
    "Gson" to "Apache-2.0",
    "Kotlin and kotlinx.coroutines" to "Apache-2.0",
    "Timber" to "Apache-2.0",
)

@Composable
private fun SectionTitle(text: String) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

/** A paragraph at the same 16 dp inset as the rows; it wraps, so a long line stays readable. */
@Composable
private fun AboutParagraph(text: String) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    )
}

/** A single-line link in place of a row; the underline is the only difference from plain text. */
@Composable
private fun AboutLink(text: String, onClick: () -> Unit) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** The planner's search, used here to choose the place the app starts from. */
@Composable
private fun HomePlacePicker(viewModel: TransitViewModel, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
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

    SearchPicker(
        placeholder = stringResource(R.string.from_hint),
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
            PickerEntry(match.name.orEmpty(), match.city, match)
        },
        onSelect = { match ->
            viewModel.addRecentPlace(match)
            viewModel.setHome(match)
            onDismiss()
        },
        onDismiss = onDismiss,
        onToggleFavorite = viewModel::toggleFavorite,
        onLongPress = viewModel::removeRecentPlace,
    )
}

private fun openSources(context: Context) = open(context, SOURCES_URL)

private fun open(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
