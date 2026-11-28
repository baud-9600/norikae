package de.asdfghasdfgh.norikae.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.lazy.LazyColumnMMD
import com.mudita.mmd.components.text.TextMMD
import de.asdfghasdfgh.norikae.R
import de.asdfghasdfgh.norikae.TransitViewModel

/** The saved places; a tap makes one the destination, as the picker would. */
@Composable
fun FavoritesScreen(viewModel: TransitViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val favorites = viewModel.favoritePlaces
    Screen(stringResource(R.string.favorites), onBack) {
        if (favorites.isEmpty()) {
            TextMMD(
                text = stringResource(R.string.no_favorites),
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumnMMD(
                modifier = Modifier.fillMaxSize(),
                isScrollbarVisible = true,
            ) {
                items(favorites.size) { index ->
                    val match = favorites[index]
                    ListRow(
                        title = match.name.orEmpty(),
                        detail = match.city,
                        onClick = {
                            viewModel.setDestination(match)
                            onBack()
                        },
                    )
                }
            }
        }
    }
}
