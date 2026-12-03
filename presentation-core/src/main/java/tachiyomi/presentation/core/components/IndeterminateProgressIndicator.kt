package tachiyomi.presentation.core.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.HourglassEmpty
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.LocalEInkMode

/**
 * Material's indeterminate spinner, or in e-ink mode a still hourglass, since a spinner smears there.
 * [contentDescription] is what the e-ink hourglass is announced as; pass null if a label beside it says so.
 */
@Composable
fun IndeterminateProgressIndicator(
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(MR.strings.loading),
    color: Color = ProgressIndicatorDefaults.circularColor,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
) {
    if (LocalEInkMode.current) {
        Icon(
            imageVector = MaterialSymbols.Rounded.HourglassEmpty,
            contentDescription = contentDescription,
            modifier = modifier.size(40.dp),
            tint = color,
        )
    } else {
        CircularProgressIndicator(
            modifier = modifier,
            color = color,
            strokeWidth = strokeWidth,
        )
    }
}
