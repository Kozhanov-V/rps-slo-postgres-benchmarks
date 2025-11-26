package ru.kozhanov.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class DataSourceConfig {

    @Value("${app.db.host:localhost}") private String host;
    @Value("${app.db.port:5432}") private int port;
    @Value("${app.db.name:appdb}") private String db;
    @Value("${app.db.user:app}") private String user;
    @Value("${app.db.password:app}") private String password;

    @Value("${app.db.pool.max-size:50}") private int maxPool;
    @Value("${app.db.pool.conn-timeout-ms:3000}") private long connTimeoutMs;
    @Value("${app.db.pool.idle-timeout-ms:600000}") private long idleTimeoutMs;
    @Value("${app.db.pool.max-lifetime-ms:1800000}") private long maxLifetimeMs;

    @Value("${app.db.statement-timeout-ms:5000}") private long stmtTimeoutMs;
    @Value("${app.jdbc.query-timeout-seconds:5}") private int queryTimeoutSec;

    @Bean
    public DataSource dataSource() {
        String url = "jdbc:postgresql://" + host + ":" + port + "/" + db;
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(url);
        cfg.setUsername(user);
        cfg.setPassword(password);
        cfg.setMaximumPoolSize(maxPool);
        cfg.setConnectionTimeout(connTimeoutMs);
        cfg.setIdleTimeout(idleTimeoutMs);
        cfg.setMaxLifetime(maxLifetimeMs);

        cfg.setConnectionInitSql("SET statement_timeout = " + stmtTimeoutMs);

        cfg.addDataSourceProperty("preparedStatementCacheQueries", "256");
        cfg.addDataSourceProperty("preparedStatementCacheSizeMiB", "5");
        return new HikariDataSource(cfg);
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource ds) {
        JdbcTemplate jt = new JdbcTemplate(ds);
        jt.setQueryTimeout(queryTimeoutSec);
        return jt;
    }
}