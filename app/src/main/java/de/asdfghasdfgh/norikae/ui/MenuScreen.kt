package de.asdfghasdfgh.norikae.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.asdfghasdfgh.norikae.R

/** The three-dot menu as a screen of its own, as the stock apps have it. */
@Composable
fun MenuScreen(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    BackHandler(onBack = onBack)
    Screen(stringResource(R.string.menu), onBack) {
        ListRow(stringResource(R.string.settings), onClick = onSettings)
        ListRow(stringResource(R.string.about), onClick = onAbout)
    }
}
