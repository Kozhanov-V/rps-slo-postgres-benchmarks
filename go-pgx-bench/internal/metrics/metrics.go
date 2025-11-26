package metrics

import (
	"net/http"
	"strconv"
	"time"

	"github.com/go-chi/chi/v5"
	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/prometheus/client_golang/prometheus"
)

type Registry struct {
	PromRegistry *prometheus.Registry

	HTTPRequests      *prometheus.CounterVec
	HTTPDuration      *prometheus.HistogramVec
	DBQueryDuration   *prometheus.HistogramVec
	DBAcquireDuration *prometheus.HistogramVec
}

func NewRegistry() *Registry {
	reg := prometheus.NewRegistry()

	httpReq := prometheus.NewCounterVec(prometheus.CounterOpts{
		Name: "http_requests_total",
		Help: "Total HTTP requests",
	}, []string{"method", "route", "status"})

	httpDur := prometheus.NewHistogramVec(prometheus.HistogramOpts{
		Name:    "http_request_duration_seconds",
		Help:    "HTTP request duration in seconds",
		Buckets: prometheus.DefBuckets,
	}, []string{"method", "route", "status"})

	dbDur := prometheus.NewHistogramVec(prometheus.HistogramOpts{
		Name:    "db_query_duration_seconds",
		Help:    "DB query duration in seconds",
		Buckets: []float64{0.001, 0.002, 0.005, 0.01, 0.02, 0.05, 0.1, 0.2, 0.5, 1},
	}, []string{"op"})

	dbAcquire := prometheus.NewHistogramVec(prometheus.HistogramOpts{
		Name:    "db_acquire_duration_seconds",
		Help:    "DB pool acquire duration in seconds",
		Buckets: []float64{0.0005, 0.001, 0.002, 0.005, 0.01, 0.02, 0.05, 0.1},
	}, []string{"result"})

	reg.MustRegister(httpReq, httpDur, dbDur, dbAcquire)

	return &Registry{
		PromRegistry:      reg,
		HTTPRequests:      httpReq,
		HTTPDuration:      httpDur,
		DBQueryDuration:   dbDur,
		DBAcquireDuration: dbAcquire,
	}
}

func RegisterStandard(r *Registry) {
	r.PromRegistry.MustRegister(
		prometheus.NewProcessCollector(prometheus.ProcessCollectorOpts{}),
		prometheus.NewGoCollector(),
	)
}

func RegisterDBPool(r *Registry, pool *pgxpool.Pool) {
	acquired := prometheus.NewGaugeFunc(
		prometheus.GaugeOpts{Name: "db_pool_acquired_conns", Help: "Currently acquired connections"},
		func() float64 { return float64(pool.Stat().AcquiredConns()) },
	)
	idle := prometheus.NewGaugeFunc(
		prometheus.GaugeOpts{Name: "db_pool_idle_conns", Help: "Currently idle connections"},
		func() float64 { return float64(pool.Stat().IdleConns()) },
	)
	total := prometheus.NewGaugeFunc(
		prometheus.GaugeOpts{Name: "db_pool_total_conns", Help: "Total connections in pool"},
		func() float64 { return float64(pool.Stat().TotalConns()) },
	)
	constructing := prometheus.NewGaugeFunc(
		prometheus.GaugeOpts{Name: "db_pool_constructing_conns", Help: "Constructing connections"},
		func() float64 { return float64(pool.Stat().ConstructingConns()) },
	)
	maxconns := prometheus.NewGaugeFunc(
		prometheus.GaugeOpts{Name: "db_pool_max_conns", Help: "Max connections allowed"},
		func() float64 { return float64(pool.Config().MaxConns) },
	)

	r.PromRegistry.MustRegister(acquired, idle, total, constructing, maxconns)
}

func HTTPMetrics(r *Registry) func(http.Handler) http.Handler {
	return func(next http.Handler) http.Handler {
		return http.HandlerFunc(func(w http.ResponseWriter, req *http.Request) {
			start := time.Now()
			sw := &statusWriter{ResponseWriter: w, status: http.StatusOK}
			next.ServeHTTP(sw, req)

			route := routePattern(req)
			statusLabel := strconv.Itoa(sw.status)
			r.HTTPRequests.WithLabelValues(req.Method, route, statusLabel).Inc()
			r.HTTPDuration.WithLabelValues(req.Method, route, statusLabel).Observe(time.Since(start).Seconds())
		})
	}
}


type statusWriter struct {
	http.ResponseWriter
	status int
}

func (sw *statusWriter) WriteHeader(code int) {
	sw.status = code
	sw.ResponseWriter.WriteHeader(code)
}

func routePattern(r *http.Request) string {
	if rc := chi.RouteContext(r.Context()); rc != nil {
		if p := rc.RoutePattern(); p != "" {
			return p
		}
	}
	return r.URL.Path
}
