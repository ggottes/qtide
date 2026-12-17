package com.qtide.app.server

import com.qtide.core.dummy.DummyBackend
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend

/**
 * Resolves the backend for each service. Phase 1 wires [DummyBackend] for all three;
 * real Deezer/Qobuz/Tidal clients replace them in later phases.
 */
class ServiceRegistry(
    private val backends: Map<Service, ServiceBackend> = dummyBackends(),
) {
    fun backend(service: Service): ServiceBackend? = backends[service]

    companion object {
        fun dummyBackends(): Map<Service, ServiceBackend> =
            Service.entries.associateWith { DummyBackend(it) }
    }
}
