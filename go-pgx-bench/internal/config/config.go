package config

import (
	"errors"
	"os"
	"strconv"
	"time"

	"github.com/joho/godotenv"
)

type Config struct {
	Port                int
	HTTPTimeout         time.Duration
	ShutdownTimeout     time.Duration
	DBHost              string
	DBPort              int
	DBName              string
	DBUser              string
	DBPassword          string
	DBConnectTimeout    time.Duration
	DBAcquireTimeout    time.Duration
	DBTimeout           time.Duration
	DBMaxConns          int32
	DBMinConns          int32
	DBMaxConnLifetime   time.Duration
	DBMaxConnIdleTime   time.Duration
	DBHealthCheckPeriod time.Duration
}

func LoadDotEnv() error {
	if _, err := os.Stat(".env"); err == nil {
		return godotenv.Load(".env")
	}
	return nil
}

func Load() (Config, error) {
	var c Config
	var err error

	c.Port = intFromEnv("PORT", 8080)
	c.HTTPTimeout = durationFromEnv("HTTP_TIMEOUT", 5*time.Second)
	c.ShutdownTimeout = durationFromEnv("SHUTDOWN_TIMEOUT", 10*time.Second)

	c.DBHost = strFromEnv("DB_HOST", "postgres")
	c.DBPort = intFromEnv("DB_PORT", 5432)
	c.DBName = strFromEnv("DB_NAME", "bench")
	c.DBUser = strFromEnv("DB_USER", "bench")
	c.DBPassword = strFromEnv("DB_PASSWORD", "bench")

	c.DBConnectTimeout = durationFromEnv("DB_CONNECT_TIMEOUT", 5*time.Second)
	c.DBAcquireTimeout = durationFromEnv("DB_ACQUIRE_TIMEOUT", 2*time.Second)
	c.DBTimeout = durationFromEnv("DB_TIMEOUT", 1*time.Second)

    poolDefault := intFromEnv("DB_POOL_SIZE", 64)
    c.DBMaxConns = int32(intFromEnv("DB_MAX_CONNS", poolDefault))

    minDefault := 16
    if minDefault < 0 { minDefault = 0 }
    if minDefault > poolDefault { minDefault = poolDefault }
    c.DBMinConns = int32(intFromEnv("DB_MIN_CONNS", minDefault))
	c.DBMaxConnLifetime = durationFromEnv("DB_MAX_CONN_LIFETIME", 30*time.Minute)
	c.DBMaxConnIdleTime = durationFromEnv("DB_MAX_CONN_IDLE_TIME", 5*time.Minute)
	c.DBHealthCheckPeriod = durationFromEnv("DB_HEALTHCHECK_PERIOD", 30*time.Second)

	if c.Port <= 0 {
		err = errors.New("invalid port")
	}
	return c, err
}

func (c Config) Redacted() map[string]any {
	return map[string]any{
		"port":                  c.Port,
		"http_timeout":          c.HTTPTimeout.String(),
		"shutdown_timeout":      c.ShutdownTimeout.String(),
		"db_host":               c.DBHost,
		"db_port":               c.DBPort,
		"db_name":               c.DBName,
		"db_user":               c.DBUser,
		"db_password":           "***",
		"db_connect_timeout":    c.DBConnectTimeout.String(),
		"db_acquire_timeout":    c.DBAcquireTimeout.String(),
		"db_timeout":            c.DBTimeout.String(),
		"db_max_conns":          c.DBMaxConns,
		"db_min_conns":          c.DBMinConns,
		"db_max_conn_lifetime":  c.DBMaxConnLifetime.String(),
		"db_max_conn_idle_time": c.DBMaxConnIdleTime.String(),
		"db_healthcheck_period": c.DBHealthCheckPeriod.String(),
	}
}

func strFromEnv(key, def string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	return def
}
func intFromEnv(key string, def int) int {
	if v := os.Getenv(key); v != "" {
		if n, err := strconv.Atoi(v); err == nil {
			return n
		}
	}
	return def
}
func durationFromEnv(key string, def time.Duration) time.Duration {
	if v := os.Getenv(key); v != "" {
		if d, err := time.ParseDuration(v); err == nil {
			return d
		}
	}
	return def
}
