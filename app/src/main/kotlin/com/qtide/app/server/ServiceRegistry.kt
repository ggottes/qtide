package com.qtide.app.server

import com.qtide.core.dummy.DummyBackend
import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.sources.amazon.AmazonClient
import com.qtide.core.sources.amazon.AmazonEngine
import com.qtide.core.sources.apple.AppleClient
import com.qtide.core.sources.apple.AppleEngine
import com.qtide.core.sources.deezer.DeezerClient
import com.qtide.core.sources.qobuz.QobuzClient
import com.qtide.core.sources.tidal.TidalClient

/**
 * Resolves the backend for each service: real clients wired to the live [SecretSource],
 * so sign-in/sign-out takes effect without restarting the server.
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
            appleEngine: AppleEngine,
            amazonEngine: AmazonEngine,
        ): Map<Service, ServiceBackend> = Service.entries.associateWith { service ->
            when (service) {
                Service.DEEZER -> DeezerClient(secrets, http)
                Service.QOBUZ -> QobuzClient(secrets, http)
                Service.TIDAL -> TidalClient(secrets, http)
                Service.APPLE -> AppleClient(appleEngine)
                Service.AMAZON -> AmazonClient(amazonEngine, secrets)
            }
        }
    }
}
