package tachiyomi.presentation.core.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.IndeterminateProgressIndicator
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.LocalEInkMode

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val eInkMode = LocalEInkMode.current
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (eInkMode) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                IndeterminateProgressIndicator(contentDescription = null)
                Text(
                    text = stringResource(MR.strings.loading),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            IndeterminateProgressIndicator()
        }
    }
}
