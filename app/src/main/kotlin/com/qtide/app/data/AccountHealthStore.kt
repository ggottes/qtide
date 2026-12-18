package com.qtide.app.data

import com.qtide.core.model.Service
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Outcome of the last session verification for one connected account. */
enum class HealthStatus { OK, NEEDS_REAUTH, ERROR }

/** One account's health record; [checkedAt] is wall-clock millis of the last verification. */
data class HealthRecord(
    val status: HealthStatus,
    val message: String? = null,
    val checkedAt: Long,
)

/** Shared session-scoped account health: verification results plus services being checked. */
data class HealthSnapshot(
    val records: Map<Service, HealthRecord> = emptyMap(),
    val verifying: Set<Service> = emptySet(),
)

/**
 * In-memory store shared by Home, Services, Service Detail and Connections (through the
 * application container) so a verification started on one screen updates every row at once.
 * Results reset on sign-in/sign-out and the automatic check runs once per app session.
 */
class AccountHealthStore {
    private val _state = MutableStateFlow(HealthSnapshot())
    val state: StateFlow<HealthSnapshot> = _state

    @Synchronized
    fun claimInitialVerification(): Boolean {
        if (initialClaimed) return false
        initialClaimed = true
        return true
    }

    fun setVerifying(service: Service, verifying: Boolean) {
        val current = _state.value
        _state.value = current.copy(
            verifying = if (verifying) current.verifying + service else current.verifying - service,
        )
    }

    fun record(service: Service, record: HealthRecord) {
        val current = _state.value
        _state.value = current.copy(records = current.records + (service to record))
    }

    fun clear(service: Service) {
        val current = _state.value
        _state.value = current.copy(
            records = current.records - service,
            verifying = current.verifying - service,
        )
    }

    /** Drops all session health records (after a backup restore replaced the accounts). */
    fun reset() {
        _state.value = HealthSnapshot()
    }

    private var initialClaimed = false
}
