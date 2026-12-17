package com.qtide.app.ui.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.home.HomeViewModel

@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    onExit: (() -> Unit)? = null,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val appState by viewModel.state.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.refresh() }

    QtideScaffold(
        topBar = {
            QtideTopBar(
                title = stringResource(R.string.app_name),
                onBack = if (step > 0) {
                    { step -= 1 }
                } else {
                    onExit
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (step) {
                0 -> {
                    Text(
                        text = stringResource(R.string.onboarding_welcome_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.onboarding_welcome_body),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                    )
                }
                1 -> {
                    Text(
                        text = stringResource(R.string.onboarding_permissions_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.onboarding_notifications_perm),
                        fontSize = 14.sp,
                    )
                    if (appState.notificationsAllowed) {
                        Text(
                            text = stringResource(R.string.onboarding_notifications_granted),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    } else {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= 33) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                                        )
                                    }
                                }
                            },
                        ) { Text(stringResource(R.string.onboarding_notifications_button)) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.onboarding_battery_perm),
                        fontSize = 14.sp,
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        },
                    ) { Text(stringResource(R.string.onboarding_battery_button)) }
                    Text(
                        text = stringResource(R.string.onboarding_skip_perm),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    Text(
                        text = stringResource(R.string.onboarding_usage_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(stringResource(R.string.onboarding_usage_1), fontSize = 14.sp, lineHeight = 21.sp)
                    Text(stringResource(R.string.onboarding_usage_2), fontSize = 14.sp, lineHeight = 21.sp)
                    Text(stringResource(R.string.onboarding_usage_3), fontSize = 14.sp, lineHeight = 21.sp)
                    Text(stringResource(R.string.onboarding_usage_4), fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            when (step) {
                0 -> Button(onClick = { step = 1 }) {
                    Text(stringResource(R.string.onboarding_start))
                }
                1 -> Button(onClick = { step = 2 }) {
                    Text(stringResource(R.string.onboarding_next))
                }
                else -> Button(
                    onClick = {
                        viewModel.completeOnboarding()
                        onDone()
                    },
                ) {
                    Text(stringResource(R.string.onboarding_finish))
                }
            }
        }
        }
    }
}
