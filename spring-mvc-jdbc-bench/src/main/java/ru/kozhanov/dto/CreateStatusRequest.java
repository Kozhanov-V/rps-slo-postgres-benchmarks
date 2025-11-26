package ru.kozhanov.dto;

import java.util.UUID;

public record CreateStatusRequest(UUID id, short status) {}