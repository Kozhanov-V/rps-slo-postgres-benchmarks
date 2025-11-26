package ru.kozhanov.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record StatusDto (
    UUID id,
    short status,
    OffsetDateTime updatedAt
){
public StatusResponse toResponse() { return new StatusResponse(id, status, updatedAt); }
}