package ru.kozhanov.common

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import java.util.*

fun error(message: String): Map<String, String> =
    mapOf("error" to message)

fun String.toUuidOrNull(): UUID? =
    runCatching { UUID.fromString(this) }.getOrNull()

suspend inline fun <reified T : Any> ApplicationCall.receiveOrBadRequest(
    errorMessage: String
): T? =
    runCatching { receive<T>() }
        .getOrElse {
            respond(
                HttpStatusCode.BadRequest,
                error(errorMessage)
            )
            null
        }