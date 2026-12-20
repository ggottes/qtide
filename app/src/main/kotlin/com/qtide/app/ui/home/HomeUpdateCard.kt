package com.qtide.app.ui.home

import com.qtide.app.update.UpdateState

enum class HomeUpdateKind { AVAILABLE, DOWNLOADING, DOWNLOADED, FAILED }

data class HomeUpdateCardModel(
    val kind: HomeUpdateKind,
    val version: String,
    val bytesRead: Long = 0L,
    val totalBytes: Long = 0L,
    val sizeBytes: Long = 0L,
)

/**
 * Pure visibility/state rules for the Home update card:
 *  - Available / Downloading / DownloadFailed / Downloaded show the card;
 *  - "Later" stores the version in `settings.updateDismissedVersion`, hiding Available and
 *    DownloadFailed for that same version (a newer version shows again);
 *  - a completed download is never hidden: the card switches to "Install" instead;
 *  - every other update state (idle, checking, up to date, check failed) shows nothing.
 */
object HomeUpdateCards {

    fun model(state: UpdateState, dismissedVersion: String?): HomeUpdateCardModel? = when (state) {
        is UpdateState.Available ->
            if (dismissedVersion == state.info.version) null
            else HomeUpdateCardModel(
                HomeUpdateKind.AVAILABLE,
                state.info.version,
                sizeBytes = state.info.apk?.size ?: 0L,
            )
        is UpdateState.Downloading -> HomeUpdateCardModel(
            HomeUpdateKind.DOWNLOADING,
            state.info.version,
            state.bytesRead,
            state.totalBytes,
            sizeBytes = state.info.apk?.size ?: 0L,
        )
        is UpdateState.Downloaded -> HomeUpdateCardModel(
            HomeUpdateKind.DOWNLOADED,
            state.info.version,
            sizeBytes = state.info.apk?.size ?: 0L,
        )
        is UpdateState.DownloadFailed ->
            if (dismissedVersion == state.info.version) null
            else HomeUpdateCardModel(
                HomeUpdateKind.FAILED,
                state.info.version,
                sizeBytes = state.info.apk?.size ?: 0L,
            )
        else -> null
    }

    /** Value stored in `settings.updateDismissedVersion` when the user taps "Later". */
    fun dismissedVersionAfterLater(version: String): String = version
}
