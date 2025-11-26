package ru.kozhanov.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record  CreateRequest(UUID id,
    @NotNull
    @Min(-32768) @Max(32767)
    Short status
){}
