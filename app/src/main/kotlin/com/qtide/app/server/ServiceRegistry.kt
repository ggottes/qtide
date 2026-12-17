package com.qtide.app.server

import com.qtide.core.dummy.DummyBackend
import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.sources.qobuz.QobuzClient

/**
 * Resolves the backend for each service. Qobuz uses the real [QobuzClient] wired to the
 * live [SecretSource]; Deezer/Tidal stay on [DummyBackend] until their phases.
 */
class ServiceRegistry(
    private val backends: Map<Service, ServiceBackend> = dummyBackends(),
) {
    fun backend(service: Service): ServiceBackend? = backends[service]

    companion object {
        fun dummyBackends(): Map<Service, ServiceBackend> =
            Service.entries.associateWith { DummyBackend(it) }

        fun productionBackends(
            secrets: SecretSource,
            http: HttpClient = OkHttpHttpClient(),
        ): Map<Service, ServiceBackend> = Service.entries.associateWith { service ->
            when (service) {
                Service.QOBUZ -> QobuzClient(secrets, http)
                else -> DummyBackend(service)
            }
        }
    }
}
