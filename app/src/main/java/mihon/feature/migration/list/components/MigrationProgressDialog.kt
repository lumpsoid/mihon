package mihon.feature.migration.list.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.DialogProperties
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.AlertDialog
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.LocalEInkMode
import tachiyomi.presentation.core.util.rememberEInkSampled

@Composable
fun MigrationProgressDialog(
    migratedCount: Int,
    totalCount: Int,
    exitMigration: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {
            TextButton(onClick = exitMigration) {
                Text(text = stringResource(MR.strings.migrationListScreen_progressDialog_cancelLabel))
            }
        },
        text = {
            if (LocalEInkMode.current) {
                // A filling bar redraws on every manga on e-ink, so there the progress is a count
                val shownCount = rememberEInkSampled { migratedCount }
                Text(
                    text = stringResource(
                        MR.strings.migrationListScreen_progressDialog_count,
                        shownCount,
                        totalCount,
                    ),
                )
            } else {
                val progress = if (totalCount == 0) 0f else migratedCount.toFloat() / totalCount
                val progressAnimated by animateFloatAsState(
                    targetValue = progress,
                    animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                    label = "migration_progress",
                )
                LinearProgressIndicator(
                    progress = { progressAnimated },
                )
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    )
}
