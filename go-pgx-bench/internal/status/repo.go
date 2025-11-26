package status

import (
	"context"
	"errors"
	"fmt"
	"time"

	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgtype"
	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/prometheus/client_golang/prometheus"
)

const unnestThreshold = 128

type Status struct {
	ID        uuid.UUID `json:"id"`
	Status    int16     `json:"status"`
	UpdatedAt time.Time `json:"updated_at"`
}

type Repo struct {
	pool       *pgxpool.Pool
	timeout    time.Duration
	dbQueryObs *prometheus.HistogramVec
}

func NewRepo(pool *pgxpool.Pool, timeout time.Duration) *Repo {
	return &Repo{pool: pool, timeout: timeout}
}

func (r *Repo) WithMetrics(obs *prometheus.HistogramVec) {
	r.dbQueryObs = obs
}

func (r *Repo) timeObserve(op string, start time.Time) {
	if r.dbQueryObs != nil {
		r.dbQueryObs.WithLabelValues(op).Observe(time.Since(start).Seconds())
	}
}

func (r *Repo) Get(ctx context.Context, id uuid.UUID) (Status, error) {
	start := time.Now()
	defer r.timeObserve("get", start)

	ctx, cancel := context.WithTimeout(ctx, r.timeout)
	defer cancel()

	var s Status
	var pid pgtype.UUID
	err := r.pool.QueryRow(ctx,
		`select id, status, updated_at from status where id = $1`,
		id,
	).Scan(&pid, &s.Status, &s.UpdatedAt)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return Status{}, err
		}
		return Status{}, fmt.Errorf("get status %s: %w", id, err)
	}

	if !pid.Valid {
		return Status{}, fmt.Errorf("get status %s: uuid is null/invalid", id)
	}

	u, err := uuid.FromBytes(pid.Bytes[:])
	if err != nil {
		return Status{}, fmt.Errorf("get status %s: convert uuid: %w", id, err)
	}

	s.ID = u
	return s, nil
}

func (r *Repo) GetBatch(ctx context.Context, ids []uuid.UUID) ([]Status, error) {
	start := time.Now()
	defer r.timeObserve("get_batch", start)

	if len(ids) == 0 {
		return nil, nil
	}

	ctx, cancel := context.WithTimeout(ctx, r.timeout)
	defer cancel()

	rows, err := r.pool.Query(ctx,
		`select id, status, updated_at
		   from status
		  where id = any($1::uuid[])`,
		ids,
	)
	if err != nil {
		return nil, fmt.Errorf("get_batch query: %w", err)
	}
	defer rows.Close()

	out := make([]Status, 0, len(ids))
	for rows.Next() {
		var (
			s   Status
			pid pgtype.UUID
		)

		if err := rows.Scan(&pid, &s.Status, &s.UpdatedAt); err != nil {
			return nil, fmt.Errorf("get_batch scan: %w", err)
		}
		if !pid.Valid {
			continue
		}

		u, err := uuid.FromBytes(pid.Bytes[:])
		if err != nil {
			return nil, fmt.Errorf("get_batch convert uuid: %w", err)
		}
		s.ID = u
		out = append(out, s)
	}

	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("get_batch rows: %w", err)
	}

	return out, nil
}


func (r *Repo) Create(ctx context.Context, s Status) error {
	start := time.Now()
	defer r.timeObserve("create", start)

	ctx, cancel := context.WithTimeout(ctx, r.timeout)
	defer cancel()

	_, err := r.pool.Exec(ctx,
		`insert into status (id, status) values ($1, $2)`,
		s.ID, s.Status,
	)
	return err
}

func (r *Repo) Update(ctx context.Context, id uuid.UUID, statusVal int16) (Status, error) {
	start := time.Now()
	defer r.timeObserve("update", start)

	ctx, cancel := context.WithTimeout(ctx, r.timeout)
	defer cancel()

	var s Status
	err := r.pool.QueryRow(ctx,
		`update status 
		 set status = $2, updated_at = now() 
		 where id = $1 
		 returning id, status, updated_at`,
		id, statusVal,
	).Scan(&s.ID, &s.Status, &s.UpdatedAt)
	if errors.Is(err, pgx.ErrNoRows) {
		return Status{}, err
	}
	return s, err
}
