package ru.kozhanov.repository;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.kozhanov.dto.StatusDto;

import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Repository
public class StatusRepository {

    private final JdbcTemplate jdbc;

    private static final RowMapper<StatusDto> ROW_MAPPER = (rs, rowNum) ->
            new StatusDto(
                    UUID.fromString(rs.getString("id")),
                    rs.getShort("status"),
                    rs.getTimestamp("updated_at").toInstant()
            );

    public StatusRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<StatusDto> findById(UUID id) {
        try {
            StatusDto dto = jdbc.queryForObject(
                    "SELECT id, status, updated_at FROM status WHERE id = ?",
                    ROW_MAPPER,
                    id
            );
            return Optional.ofNullable(dto);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<StatusDto> findByIds(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        String placeholders = IntStream.range(0, ids.size()).mapToObj(i -> "?").collect(Collectors.joining(","));
        String sql = "SELECT id, status, updated_at FROM status WHERE id IN (" + placeholders + ")";
        return jdbc.query(con -> {
            PreparedStatement ps = con.prepareStatement(sql);
            for (int i = 0; i < ids.size(); i++) {
                ps.setObject(i + 1, ids.get(i));
            }
            return ps;
        }, ROW_MAPPER);
    }



    public StatusDto create(UUID id, short status) {
        final String sql = """
      INSERT INTO status (id, status)
      VALUES (COALESCE(?::uuid, gen_random_uuid()), ?)
      RETURNING id, status, updated_at
      """;
        return jdbc.queryForObject(sql, ROW_MAPPER, id, status);
    }

    public Optional<StatusDto> update(UUID id, short status) {
        final String sql = """
      UPDATE status SET status = ?, updated_at = now()
      WHERE id = ?
      RETURNING id, status, updated_at
      """;
        try {
            return Optional.ofNullable(jdbc.queryForObject(sql, ROW_MAPPER, status, id));
        } catch (org.springframework.dao.EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

}