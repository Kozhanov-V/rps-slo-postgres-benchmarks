package main

import (
	"context"
	"errors"
	"fmt"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"runtime"
	"strconv"
	"syscall"
	"time"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	"github.com/your-org/fastgo-chi-pgx/internal/config"
	httpx "github.com/your-org/fastgo-chi-pgx/internal/http"
	"github.com/your-org/fastgo-chi-pgx/internal/metrics"
	"github.com/your-org/fastgo-chi-pgx/internal/status"
)

func main() {

	if v := os.Getenv("GOMAXPROCS"); v == "" {
		runtime.GOMAXPROCS(runtime.NumCPU())
	} else if n, err := strconv.Atoi(v); err == nil && n > 0 {
		runtime.GOMAXPROCS(n)
	}

	level := new(slog.LevelVar)
	switch os.Getenv("LOG_LEVEL") {
	case "DEBUG", "debug":
		level.Set(slog.LevelDebug)
	case "WARN", "warn", "warning":
		level.Set(slog.LevelWarn)
	case "ERROR", "error":
		level.Set(slog.LevelError)
	default:
		level.Set(slog.LevelInfo)
	}
	logger := slog.New(slog.NewJSONHandler(os.Stdout, &slog.HandlerOptions{Level: level}))
	slog.SetDefault(logger)

	_ = config.LoadDotEnv()

	cfg, err := config.Load()
	if err != nil {
		logger.Error("config load failed", slog.String("error", err.Error()))
		os.Exit(1)
	}
	logger.Info("starting service", slog.Any("config", cfg.Redacted()))

	pool, err := newPool(cfg)
	if err != nil {
		logger.Error("db connect failed", slog.String("error", err.Error()))
		os.Exit(1)
	}
	if err := pingDB(pool, cfg.DBConnectTimeout); err != nil {
		logger.Error("db ping failed", slog.String("error", err.Error()))
		os.Exit(1)
	}
	defer pool.Close()

	reg := metrics.NewRegistry()
	metrics.RegisterStandard(reg)
	metrics.RegisterDBPool(reg, pool)

	repo := status.NewRepo(pool, cfg.DBTimeout)
	repo.WithMetrics(reg.DBQueryDuration)

	router := httpx.NewRouter(repo, reg, logger, cfg.HTTPTimeout)

	srv := &http.Server{
		Addr:         fmt.Sprintf(":%d", cfg.Port),
		Handler:      router,
		ReadTimeout:  10 * time.Second,
		WriteTimeout: cfg.HTTPTimeout + 5*time.Second,
		IdleTimeout:  120 * time.Second,
	}

	go func() {
		logger.Info("http listen", slog.Int("port", cfg.Port))
		if err := srv.ListenAndServe(); !errors.Is(err, http.ErrServerClosed) {
			logger.Error("server failed", slog.String("error", err.Error()))
			os.Exit(1)
		}
	}()

	stop := make(chan os.Signal, 1)
	signal.Notify(stop, syscall.SIGINT, syscall.SIGTERM)
	<-stop

	logger.Info("shutting down")
	ctx, cancel := context.WithTimeout(context.Background(), cfg.ShutdownTimeout)
	defer cancel()
	if err := srv.Shutdown(ctx); err != nil {
		logger.Error("server shutdown error", slog.String("error", err.Error()))
	}
	logger.Info("bye")
}

func newPool(cfg config.Config) (*pgxpool.Pool, error) {
	ctx, cancel := context.WithTimeout(context.Background(), cfg.DBConnectTimeout)
	defer cancel()

	dsn := fmt.Sprintf(
		"host=%s port=%d dbname=%s user=%s password=%s sslmode=disable",
		cfg.DBHost, cfg.DBPort, cfg.DBName, cfg.DBUser, cfg.DBPassword,
	)

	pcfg, err := pgxpool.ParseConfig(dsn)
	if err != nil {
		return nil, err
	}

	pcfg.MaxConns = cfg.DBMaxConns
	pcfg.MinConns = cfg.DBMinConns
	pcfg.MaxConnLifetime = cfg.DBMaxConnLifetime
	pcfg.MaxConnIdleTime = cfg.DBMaxConnIdleTime
	pcfg.HealthCheckPeriod = cfg.DBHealthCheckPeriod

	pcfg.ConnConfig.DefaultQueryExecMode = pgx.QueryExecModeCacheStatement

	return pgxpool.NewWithConfig(ctx, pcfg)
}

func pingDB(pool *pgxpool.Pool, timeout time.Duration) error {
	ctx, cancel := context.WithTimeout(context.Background(), timeout)
	defer cancel()
	var one int
	return pool.QueryRow(ctx, "select 1").Scan(&one)
}
