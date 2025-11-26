package ru.kozhanov.controller;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import ru.kozhanov.dto.CreateStatusRequest;
import ru.kozhanov.dto.StatusDto;
import ru.kozhanov.dto.UpdateStatusRequest;
import ru.kozhanov.exception.NotFoundException;
import ru.kozhanov.service.StatusService;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/status")
public class StatusController {

    private final StatusService service;

    public StatusController(StatusService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public ResponseEntity<StatusDto> getById(@PathVariable UUID id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new NotFoundException("Status with id %s not found".formatted(id)));
    }

    @GetMapping
    public ResponseEntity<List<StatusDto>> getByIds(@RequestParam(name = "ids") String idsCsv) {
        if (!StringUtils.hasText(idsCsv)) {
            return ResponseEntity.ok(List.of());
        }
        List<UUID> ids = Arrays.stream(idsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(UUID::fromString)
                .collect(Collectors.toList());
        if (ids.size() > 50) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        return ResponseEntity.ok(service.findByIds(ids));
    }

    @PostMapping
    public ResponseEntity<StatusDto> create(@RequestBody CreateStatusRequest req) {
        StatusDto created = service.create(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StatusDto> update(@PathVariable UUID id, @RequestBody UpdateStatusRequest req) {
        StatusDto updated = service.update(id, req);
        return ResponseEntity.ok(updated);
    }
}
