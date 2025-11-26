package ru.kozhanov.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.kozhanov.dto.CreateRequest;
import ru.kozhanov.dto.StatusDto;
import ru.kozhanov.dto.StatusResponse;
import ru.kozhanov.dto.UpdateRequest;
import ru.kozhanov.service.StatusService;

import java.net.URI;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@Validated
@RequestMapping
public class StatusController {

    private final StatusService service;

    public StatusController(StatusService service) {
        this.service = service;
    }

    @GetMapping(path = "/health", produces = MediaType.TEXT_PLAIN_VALUE)
    public Mono<String> health() {
        return Mono.just("OK");
    }

    @GetMapping(path = "/status/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<StatusResponse> getOne(@PathVariable("id") UUID id) {
        return service.findById(id)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found")))
                .map(StatusDto::toResponse);
    }

    @GetMapping(path = "/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public Flux<StatusResponse> getMany(@RequestParam("ids") String idsParam) {
        List<UUID> ids;
        try {
            ids = Arrays.stream(idsParam.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(UUID::fromString)
                    .toList();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid UUID in 'ids' parameter", ex);
        }

        return service.findByIds(ids)
                .map(StatusDto::toResponse);
    }

    @PostMapping(path = "/status", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<StatusResponse>> create(@Valid @RequestBody CreateRequest req) {
        return service.create(req)
                .map(dto -> ResponseEntity.created(URI.create("/status/" + dto.id()))
                        .body(dto.toResponse()));
    }

    @PutMapping(path = "/status/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<StatusResponse> update(@PathVariable("id") UUID id,
                                       @Valid @RequestBody UpdateRequest req) {
        return service.update(id, req)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found")))
                .map(StatusDto::toResponse);
    }
}
