create extension if not exists pgcrypto;
create table if not exists status (
  id uuid primary key,
  status smallint not null,
  updated_at timestamptz not null default now()
);
create index if not exists status_updated_at_idx on status(updated_at);
