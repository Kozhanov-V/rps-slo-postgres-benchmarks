package ru.kozhanov.repository


import ru.kozhanov.common.Status
import ru.kozhanov.db.dbDispatcher
import java.time.OffsetDateTime
import java.util.UUID
import javax.sql.DataSource
import kotlinx.coroutines.withContext
import ru.kozhanov.common.toStatus

class StatusRepository(private val ds: DataSource) {

    suspend fun findOne(id: UUID): Status? = withContext(dbDispatcher.dispatcher) {
        ds.connection.use { conn ->
            conn.prepareStatement(
                """
                select id, status, updated_at
                from status
                where id = ?
                """.trimIndent()
            ).use { ps ->
                ps.setObject(1, id)
                ps.executeQuery().use { rs ->
                    if (rs.next()) rs.toStatus() else null
                }
            }
        }
    }

    suspend fun findMany(ids: List<UUID>): List<Status> = withContext(dbDispatcher.dispatcher) {
        if (ids.isEmpty()) return@withContext emptyList<Status>()

        ds.connection.use { conn ->
            val placeholders = ids.joinToString(",") { "?" }
            conn.prepareStatement(
                """
            select id, status, updated_at
            from status
            where id in ($placeholders)
            """.trimIndent()
            ).use { ps ->
                ids.forEachIndexed { index, uuid -> ps.setObject(index + 1, uuid) }
                ps.executeQuery().use { rs ->
                    val out = ArrayList<Status>(ids.size)
                    while (rs.next()) {
                        out += rs.toStatus()
                    }
                    out
                }
            }
        }
    }



    suspend fun create(id: UUID, status: Short): Boolean = withContext(dbDispatcher.dispatcher) {
        ds.connection.use { conn ->
            conn.prepareStatement(
                """
                insert into status (id, status)
                values (?, ?)
                on conflict (id) do nothing
                """.trimIndent()
            ).use { ps ->
                ps.setObject(1, id)
                ps.setShort(2, status)
                ps.executeUpdate() == 1
            }
        }
    }

    suspend fun update(id: UUID, status: Short): Boolean = withContext(dbDispatcher.dispatcher) {
        ds.connection.use { conn ->
            conn.prepareStatement(
                """
                update status
                set status = ?, updated_at = now()
                where id = ?
                """.trimIndent()
            ).use { ps ->
                ps.setShort(1, status)
                ps.setObject(2, id)
                ps.executeUpdate() == 1
            }
        }
    }
}