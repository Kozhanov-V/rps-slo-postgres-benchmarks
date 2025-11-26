package ru.kozhanov.service;

import org.springframework.stereotype.Service;
import ru.kozhanov.dto.CreateStatusRequest;
import ru.kozhanov.dto.StatusDto;
import ru.kozhanov.dto.UpdateStatusRequest;
import ru.kozhanov.repository.StatusRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class StatusService {

    private final StatusRepository repo;

    public StatusService(StatusRepository repo) {
        this.repo = repo;
    }

    public Optional<StatusDto> findById(UUID id) {
        return repo.findById(id);
    }

    public List<StatusDto> findByIds(List<UUID> ids) {
        return repo.findByIds(ids);
    }

    public StatusDto create(CreateStatusRequest req) {
        return repo.create(req.id(), req.status());
    }

    public StatusDto update(UUID id, UpdateStatusRequest req) {
        return repo.update(id, req.status())
                .orElseThrow(() -> new RuntimeException("Status with id %s not found".formatted(id)));
    }
}
