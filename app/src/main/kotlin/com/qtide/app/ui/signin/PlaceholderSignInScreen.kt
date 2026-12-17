package com.qtide.app.ui.signin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qtide.app.R
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.core.model.Service

/**
 * Sign-in screens arrive with each service's phase (Qobuz is live; Deezer/Tidal follow).
 * Until then the buttons stay visible and land here with a clear placeholder note.
 */
@Composable
fun PlaceholderSignInScreen(
    service: Service,
    manual: Boolean,
    onBack: () -> Unit,
) {
    QtideScaffold(
        topBar = {
            QtideTopBar(
                title = "${stringResource(R.string.signin_placeholder_title)} · ${service.displayName}",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.coming_soon_note),
                style = MaterialTheme.typography.titleMedium,
            )
            val note = if (manual) {
                stringResource(R.string.manual_placeholder)
            } else {
                stringResource(
                    when (service) {
                        Service.DEEZER -> R.string.signin_placeholder_deezer
                        Service.QOBUZ -> R.string.signin_placeholder_qobuz
                        Service.TIDAL -> R.string.signin_placeholder_tidal
                    },
                )
            }
            Text(
                text = note,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
