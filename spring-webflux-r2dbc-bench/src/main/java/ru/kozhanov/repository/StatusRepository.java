package ru.kozhanov.repository;

import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import ru.kozhanov.dto.StatusDto;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.BiFunction;

@Repository
public class StatusRepository {

    private static final String BASE_SELECT = "SELECT id, status, updated_at FROM status";

    private static final BiFunction<Row, RowMetadata, StatusDto> STATUS_MAPPER =
            (row, meta) -> new StatusDto(
                    row.get("id", UUID.class),
                    Optional.ofNullable(row.get("status", Short.class)).orElse((short) 0),
                    row.get("updated_at", OffsetDateTime.class)
            );

    private final DatabaseClient db;

    public StatusRepository(DatabaseClient db) {
        this.db = db;
    }

    public Mono<StatusDto> findById(UUID id) {
        return db.sql(BASE_SELECT + " WHERE id = :id")
                .bind("id", id)
                .map(STATUS_MAPPER)
                .one();
    }

    public Flux<StatusDto> findByIds(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Flux.empty();
        }
        StringBuilder sb = new StringBuilder(BASE_SELECT).append(" WHERE id IN (");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(":id").append(i);
        }
        sb.append(')');

        DatabaseClient.GenericExecuteSpec spec = db.sql(sb.toString());
        for (int i = 0; i < ids.size(); i++) {
            spec = spec.bind("id" + i, ids.get(i));
        }

        return spec.map(STATUS_MAPPER).all();
    }



    public Mono<StatusDto> create(UUID id, short status) {
        String sql = """
                INSERT INTO status (id, status)
                VALUES (COALESCE(:id, gen_random_uuid()), :status)
                RETURNING id, status, updated_at
                """;

        DatabaseClient.GenericExecuteSpec spec = db.sql(sql)
                .bind("status", status);

        if (id != null) {
            spec = spec.bind("id", id);
        } else {
            spec = spec.bindNull("id", UUID.class);
        }

        return spec.map(STATUS_MAPPER).one();
    }

    public Mono<StatusDto> update(UUID id, short status) {
        String sql = """
                UPDATE status
                SET status = :status, updated_at = now()
                WHERE id = :id
                RETURNING id, status, updated_at
                """;

        return db.sql(sql)
                .bind("status", status)
                .bind("id", id)
                .map(STATUS_MAPPER)
                .one();
    }
}

