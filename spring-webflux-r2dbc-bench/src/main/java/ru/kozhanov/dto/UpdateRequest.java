package ru.kozhanov.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateRequest (
    @NotNull
    @Min(-32768) @Max(32767)
    Short status
){}
