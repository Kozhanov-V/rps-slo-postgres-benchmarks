package ru.kozhanov.routing

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import ru.kozhanov.db.Database
import ru.kozhanov.repository.StatusRepository

fun Application.installRoutes(
    db: Database
) {
    val statusRepository = StatusRepository(db.dataSource)

    routing {
        get("/health") { call.respondText("OK") }

        statusRoutes(statusRepository)
    }
}
