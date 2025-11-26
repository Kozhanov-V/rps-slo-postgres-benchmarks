APP=fastgo

.PHONY: build run test docker-build up down logs

build:
	go build -o bin/$(APP) ./cmd/app

run:
	go run ./cmd/app

test:
	go test ./...

docker-build:
	docker build -t $(APP):latest .

up:
	docker compose up -d --build

down:
	docker compose down -v

logs:
	docker compose logs -f app
