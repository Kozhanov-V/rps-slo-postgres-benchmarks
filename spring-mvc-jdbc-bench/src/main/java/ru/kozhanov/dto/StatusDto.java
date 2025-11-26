package ru.kozhanov.dto;

import java.time.Instant;
import java.util.UUID;

public record StatusDto(UUID id, short status, Instant updatedAt) {}
