package ru.kozhanov.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import ru.kozhanov.config.DbCfg
import ru.kozhanov.db.dbDispatcher

class Database private constructor(
    val dataSource: HikariDataSource
) {
    fun close() {
        dataSource.close()
        dbDispatcher.shutdown()
    }

    companion object {
        fun create(cfg: DbCfg): Database {
            val hc = HikariConfig().apply {
                jdbcUrl = "jdbc:postgresql://${cfg.host}:${cfg.port}/${cfg.name}"
                username = cfg.user
                password = cfg.password
                maximumPoolSize = cfg.pool.maximumPoolSize
                minimumIdle = cfg.pool.minimumIdle
                maxLifetime = cfg.pool.maxLifetimeMs
                idleTimeout = cfg.pool.idleTimeoutMs
                connectionTimeout = cfg.pool.connectionTimeoutMs
                driverClassName = "org.postgresql.Driver"

                addDataSourceProperty("reWriteBatchedInserts", "true")
                addDataSourceProperty("stringtype", "unspecified")

                addDataSourceProperty("prepareThreshold", "5")
            }
            hc.initializationFailTimeout = 0
            hc.validationTimeout = 5000


            dbDispatcher.initialize(cfg.execThreads)
            return Database(HikariDataSource(hc))
        }
    }
}