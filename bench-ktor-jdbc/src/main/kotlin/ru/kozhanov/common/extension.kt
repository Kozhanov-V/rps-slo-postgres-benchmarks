package ru.kozhanov.common

import java.sql.ResultSet
import java.time.OffsetDateTime
import java.util.*

fun Status.toDto() = StatusDto(
    id = id.toString(),
    status = status,
    updatedAt = updatedAt.toString()
)
 fun ResultSet.toStatus(): Status =
    Status(
        id = getObject("id", UUID::class.java),
        status = getShort("status"),
        updatedAt = getObject("updated_at", OffsetDateTime::class.java)
    )