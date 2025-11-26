package ru.kozhanov

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.metrics.micrometer.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import kotlinx.serialization.json.Json
import org.slf4j.event.Level
import ru.kozhanov.config.AppConfig
import ru.kozhanov.db.Database
import ru.kozhanov.routing.installRoutes

fun Application.module() {
    val cfg = AppConfig.load(environment.config)
    install(ContentNegotiation) {
        json(
            Json {
                prettyPrint = false
                ignoreUnknownKeys = false
                encodeDefaults = false
            }
        )
    }

    install(CallLogging) {
        level = Level.WARN
        filter { call -> call.request.path().startsWith("/status") }
    }

    if (cfg.metrics.enabled) {
        val prometheus = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
        install(MicrometerMetrics) {
            registry = prometheus
            distributionStatisticConfig = DistributionStatisticConfig.builder()
                .percentilesHistogram(false)
                .build()
        }
        routing {
            get(cfg.metrics.path) {
                call.respondText(prometheus.scrape())
            }
        }
    }

    val db = Database.create(cfg.db)
    installRoutes(db)

    environment.monitor.subscribe(ApplicationStopped) {
        db.close()
    }
}

