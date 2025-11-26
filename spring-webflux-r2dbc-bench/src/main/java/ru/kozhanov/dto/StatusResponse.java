package ru.kozhanov.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record StatusResponse(UUID id,
     short status,
     OffsetDateTime updatedAt

){}