package http

import (
	"log/slog"
	"net/http"
	"time"

	"github.com/go-chi/chi/v5"
	chimw "github.com/go-chi/chi/v5/middleware"
	"github.com/prometheus/client_golang/prometheus/promhttp"

	"github.com/your-org/fastgo-chi-pgx/internal/metrics"
	"github.com/your-org/fastgo-chi-pgx/internal/middleware"
	"github.com/your-org/fastgo-chi-pgx/internal/status"
)

func NewRouter(repo *status.Repo, reg *metrics.Registry, logger *slog.Logger, httpTimeout time.Duration) http.Handler {
	r := chi.NewRouter()

	r.Use(chimw.RequestID)
	r.Use(chimw.RealIP)
	r.Use(chimw.Recoverer)
	r.Use(chimw.Timeout(httpTimeout))
	r.Use(middleware.RequestLogger(logger))
	r.Use(metrics.HTTPMetrics(reg))

	r.Get("/health", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		w.WriteHeader(http.StatusOK)
		_, _ = w.Write([]byte(`{"status":"ok"}`))
	})

	h := status.NewHandlers(repo, logger)

	r.Route("/status", func(r chi.Router) {
		r.Get("/", h.GetBatch)
		r.Post("/", h.Create)
		r.Get("/{id}", h.GetOne)
		r.Put("/{id}", h.Update)
	})

	r.Handle("/metrics", promhttp.HandlerFor(reg.PromRegistry, promhttp.HandlerOpts{}))

	return r
}
