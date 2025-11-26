package ru.kozhanov.service;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.kozhanov.dto.CreateRequest;
import ru.kozhanov.dto.StatusDto;
import ru.kozhanov.dto.UpdateRequest;
import ru.kozhanov.repository.StatusRepository;

import java.util.List;
import java.util.UUID;


@Service
public class StatusService {
    private final StatusRepository repo;

    private static final int MAX_IDS = 50;

    public StatusService(StatusRepository repo) {
        this.repo = repo;
    }


    public Mono<StatusDto> findById(UUID id) {
        return repo.findById(id);
    }


    public Flux<StatusDto> findByIds(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Flux.empty();
        }
        var limited = ids.size() > MAX_IDS ? ids.subList(0, MAX_IDS) : ids;
        return repo.findByIds(limited);
    }


    public Mono<StatusDto> create(CreateRequest req) {
        return repo.create(req.id(), req.status());
    }


    public Mono<StatusDto> update(UUID id, UpdateRequest req) {
        return repo.update(id, req.status());
    }
}