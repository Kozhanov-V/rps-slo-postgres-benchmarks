package ru.kozhanov.common

import kotlinx.serialization.Serializable
import java.time.OffsetDateTime
import java.util.UUID

@Serializable
data class StatusDto(
    val id: String,
    val status: Short,
    val updatedAt: String
)

@Serializable
data class CreateStatusRequest(
    val id: String,
    val status: Short
)

@Serializable
data class UpdateStatusRequest(
    val status: Short
)

data class Status(
    val id: UUID,
    val status: Short,
    val updatedAt: OffsetDateTime
)

