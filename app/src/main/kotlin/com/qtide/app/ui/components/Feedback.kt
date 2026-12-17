package com.qtide.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.qtide.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Shared Snackbar host so copy/clear feedback is shown in-app instead of as a system Toast. */
@Composable
fun QtideSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier)
}

/**
 * Copies text to the clipboard and reports the result through the screen's Snackbar.
 * The previous Snackbar is dismissed first so rapid taps never queue up stale messages.
 */
@Stable
class CopyAction internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val hostState: SnackbarHostState,
) {
    fun copy(label: String, value: String) {
        copyWithMessage(value, context.getString(R.string.copied, label))
    }

    fun copyWithMessage(value: String, message: String) {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newPlainText("Qtide", value))
        showMessage(message)
    }

    fun showMessage(message: String) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            hostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }
}

@Composable
fun rememberCopyAction(hostState: SnackbarHostState): CopyAction {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context, scope, hostState) { CopyAction(context, scope, hostState) }
}
