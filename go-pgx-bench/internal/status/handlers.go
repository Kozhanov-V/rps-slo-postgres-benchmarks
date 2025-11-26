package status

import (
	"encoding/json"
	"errors"
	"log/slog"
	"net/http"
	"strings"

	"github.com/go-chi/chi/v5"
	"github.com/google/uuid"
	"github.com/jackc/pgx/v5"
)

type Handlers struct {
	repo   *Repo
	logger *slog.Logger
}

func NewHandlers(repo *Repo, logger *slog.Logger) *Handlers {
	return &Handlers{repo: repo, logger: logger}
}

func (h *Handlers) GetOne(w http.ResponseWriter, r *http.Request) {
	idStr := chi.URLParam(r, "id")
	id, err := uuid.Parse(idStr)
	if err != nil {
		http.Error(w, "bad id", http.StatusBadRequest)
		return
	}

	s, err := h.repo.Get(r.Context(), id)
	if errors.Is(err, pgx.ErrNoRows) {
		http.Error(w, "not found", http.StatusNotFound)
		return
	}
	if err != nil {
		h.logger.Error("db get error", slog.String("id", id.String()), slog.String("error", err.Error()))
		http.Error(w, "db error", http.StatusInternalServerError)
		return
	}
	writeJSON(w, http.StatusOK, s)
}

func (h *Handlers) GetBatch(w http.ResponseWriter, r *http.Request) {
	q := r.URL.Query().Get("ids")
	if q == "" {
		http.Error(w, "ids required", http.StatusBadRequest)
		return
	}
	parts := strings.Split(q, ",")
	if len(parts) > 50 {
		http.Error(w, "max 50 ids", http.StatusBadRequest)
		return
	}
	ids := make([]uuid.UUID, 0, len(parts))
	for _, p := range parts {
		idStr := strings.TrimSpace(p)
		if idStr == "" {
			http.Error(w, "bad id in list", http.StatusBadRequest)
			return
		}
		id, err := uuid.Parse(idStr)
		if err != nil {
			http.Error(w, "bad id in list", http.StatusBadRequest)
			return
		}
		ids = append(ids, id)
	}

	list, err := h.repo.GetBatch(r.Context(), ids)
	if err != nil {
		http.Error(w, "db error", http.StatusInternalServerError)
		return
	}
	writeJSON(w, http.StatusOK, list)
}

type createReq struct {
	ID     uuid.UUID `json:"id"`
	Status int16     `json:"status"`
}

func (h *Handlers) Create(w http.ResponseWriter, r *http.Request) {
	var req createReq
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		http.Error(w, "bad json", http.StatusBadRequest)
		return
	}
	if req.ID == uuid.Nil {
		http.Error(w, "id required", http.StatusBadRequest)
		return
	}
	s := Status{ID: req.ID, Status: req.Status}
	if err := h.repo.Create(r.Context(), s); err != nil {
		http.Error(w, "db error", http.StatusInternalServerError)
		return
	}
	writeJSON(w, http.StatusCreated, s)
}

type updateReq struct {
	Status int16 `json:"status"`
}

func (h *Handlers) Update(w http.ResponseWriter, r *http.Request) {
	id, err := uuid.Parse(chi.URLParam(r, "id"))
	if err != nil {
		http.Error(w, "bad id", http.StatusBadRequest)
		return
	}
	var req updateReq
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		http.Error(w, "bad json", http.StatusBadRequest)
		return
	}

	s, err := h.repo.Update(r.Context(), id, req.Status)
	if errors.Is(err, pgx.ErrNoRows) {
		http.Error(w, "not found", http.StatusNotFound)
		return
	}
	if err != nil {
		http.Error(w, "db error", http.StatusInternalServerError)
		return
	}
	writeJSON(w, http.StatusOK, s)
}

func writeJSON(w http.ResponseWriter, code int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(code)
	_ = json.NewEncoder(w).Encode(v)
}
