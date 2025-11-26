package ru.kozhanov.routing

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import ru.kozhanov.common.*
import ru.kozhanov.db.Database
import ru.kozhanov.repository.StatusRepository
import java.util.*
import kotlin.error


fun Route.statusRoutes(
    repo: StatusRepository
) {

    route("/status") {
        get {
            val idsParam = call.request.queryParameters["ids"]
                ?: return@get call.respond(
                    HttpStatusCode.BadRequest,
                    error("ids query param is required")
                )

            val ids = idsParam
                .split(',')
                .mapNotNull { part ->
                    val trimmed = part.trim()
                    if (trimmed.isEmpty()) null else trimmed.toUuidOrNull()
                }

            if (ids.isEmpty() || ids.size > 50) {
                return@get call.respond(
                    HttpStatusCode.BadRequest,
                    error("ids must be 1..50 UUIDs")
                )
            }

            val list = repo.findMany(ids).map { it.toDto() }
            call.respond(list)
        }


        get("/{id}") {
            val id = call.parameters["id"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "invalid id"))
                return@get
            }
            val found = repo.findOne(id)
            if (found == null) {
                call.respond(HttpStatusCode.NotFound)
            } else {
                call.respond(found.toDto())
            }
        }

        post {
            val body = call.receiveOrBadRequest<CreateStatusRequest>("invalid json")
                ?: return@post

            val id = body.id.toUuidOrNull()
                ?: return@post call.respond(
                    HttpStatusCode.BadRequest,
                    error("invalid id")
                )

            val created = repo.create(id, body.status)
            if (created) {
                call.respond(HttpStatusCode.Created)
            } else {
                call.respond(
                    HttpStatusCode.Conflict,
                    error("already exists")
                )
            }
        }

        put("/{id}") {
            val id = call.parameters["id"]?.toUuidOrNull()
                ?: return@put call.respond(
                    HttpStatusCode.BadRequest,
                    error("invalid id")
                )

            val body = call.receiveOrBadRequest<UpdateStatusRequest>("invalid json")
                ?: return@put

            val updated = repo.update(id, body.status)
            if (updated) {
                call.respond(HttpStatusCode.NoContent)
            } else {
                call.respond(HttpStatusCode.NotFound)
            }
        }
    }
}
