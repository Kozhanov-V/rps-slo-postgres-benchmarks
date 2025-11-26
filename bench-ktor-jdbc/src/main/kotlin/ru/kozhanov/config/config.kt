package ru.kozhanov.config


import io.ktor.server.config.*


data class DbPoolCfg(
    val maximumPoolSize: Int,
    val minimumIdle: Int,
    val maxLifetimeMs: Long,
    val idleTimeoutMs: Long,
    val connectionTimeoutMs: Long,
)

data class DbCfg(
    val host: String,
    val port: Int,
    val name: String,
    val user: String,
    val password: String,
    val pool: DbPoolCfg,
    val execThreads: Int
)

data class MetricsCfg(
    val enabled: Boolean,
    val path: String
)

data class AppCfg(
    val db: DbCfg,
    val metrics: MetricsCfg
)

object AppConfig {
    fun load(root: ApplicationConfig): AppCfg {
        val db = root.config("app.db")
        val pool = db.config("pool")
        val metrics = root.config("app.metrics")

        return AppCfg(
            db = DbCfg(
                host = db.property("host").getString(),
                port = db.property("port").getString().toInt(),
                name = db.property("name").getString(),
                user = db.property("user").getString(),
                password = db.property("password").getString(),
                pool = DbPoolCfg(
                    maximumPoolSize = pool.property("maximumPoolSize").getString().toInt(),
                    minimumIdle = pool.property("minimumIdle").getString().toInt(),
                    maxLifetimeMs = pool.property("maxLifetimeMs").getString().toLong(),
                    idleTimeoutMs = pool.property("idleTimeoutMs").getString().toLong(),
                    connectionTimeoutMs = pool.property("connectionTimeoutMs").getString().toLong()
                ),
                execThreads = db.property("execThreads").getString().toInt()
            ),
            metrics = MetricsCfg(
                enabled = metrics.property("enabled").getString().toBooleanStrictOrNull() ?: true,
                path = metrics.property("path").getString()
            )
        )
    }
}