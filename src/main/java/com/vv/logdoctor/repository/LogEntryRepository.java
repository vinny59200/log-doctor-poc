package com.vv.logdoctor.repository;

import com.vv.logdoctor.model.LogEvidence;
import com.vv.logdoctor.model.LogLine;
import com.vv.logdoctor.model.SearchHit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class LogEntryRepository {

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "to", "of", "for", "from", "after", "before", "with",
            "without", "and", "or", "is", "are", "was", "were", "be", "been",
            "user", "issue", "problem", "clicking", "click", "button"
    );

    private final JdbcTemplate jdbcTemplate;

    public LogEntryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void clear() {
        jdbcTemplate.update("DELETE FROM log_entries");
    }

    public void saveAll(List<LogLine> lines) {
        jdbcTemplate.batchUpdate("""
                INSERT INTO log_entries(file_name, line_number, content, log_level, trace_id, log_time)
                VALUES (?, ?, ?, ?, ?, ?)
                """, lines, 500, (ps, line) -> {
            ps.setString(1, line.fileName());
            ps.setInt(2, line.lineNumber());
            ps.setString(3, line.content());
            ps.setString(4, line.logLevel());
            ps.setString(5, line.traceId());
            ps.setTimestamp(6, toTimestamp(line.logTime()));
        });
    }

    public long count() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM log_entries", Long.class);
        return count == null ? 0 : count;
    }

    public List<SearchHit> search(String query, OffsetDateTime from, OffsetDateTime to, int limit) {
        String tsQuery = toRelaxedPrefixOrTsQuery(query);

        StringBuilder sql = new StringBuilder("""
                SELECT file_name,
                       line_number,
                       content,
                       trace_id,
                       log_time,
                       ts_rank(search_vector, to_tsquery('simple', ?)) AS rank
                FROM log_entries
                WHERE search_vector @@ to_tsquery('simple', ?)
                """);

        List<Object> params = new ArrayList<>();
        params.add(tsQuery);
        params.add(tsQuery);

        if (from != null) {
            sql.append(" AND log_time >= ? ");
            params.add(toTimestamp(from));
        }

        if (to != null) {
            sql.append(" AND log_time <= ? ");
            params.add(toTimestamp(to));
        }

        sql.append(" ORDER BY rank DESC, file_name, line_number LIMIT ? ");
        params.add(limit);

        return jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> new SearchHit(
                        rs.getString("file_name"),
                        rs.getInt("line_number"),
                        rs.getString("content"),
                        rs.getString("trace_id"),
                        rs.getObject("log_time", OffsetDateTime.class),
                        rs.getDouble("rank")
                ),
                params.toArray()
        );
    }

    private String toRelaxedPrefixOrTsQuery(String rawQuery) {
        String normalized = rawQuery == null ? "" : rawQuery.toLowerCase();

        String query = Arrays.stream(normalized.split("[^a-z0-9_]+"))
                .map(String::trim)
                .filter(token -> token.length() >= 3)
                .filter(token -> !STOP_WORDS.contains(token))
                .distinct()
                .map(token -> token + ":*")
                .collect(Collectors.joining(" | "));

        if (query.isBlank()) {
            return "error:* | exception:* | failed:* | fail:*";
        }

        return query;
    }

    public LogEvidence contextAround(String fileName, int lineNumber, int radius) {
        int startLine = Math.max(1, lineNumber - radius);
        int endLine = lineNumber + radius;

        return jdbcTemplate.queryForObject("""
                SELECT file_name,
                       MIN(line_number) AS start_line,
                       MAX(line_number) AS end_line,
                       string_agg(line_number || ': ' || content, E'\n' ORDER BY line_number) AS content
                FROM log_entries
                WHERE file_name = ?
                  AND line_number BETWEEN ? AND ?
                GROUP BY file_name
                """,
                (rs, rowNum) -> new LogEvidence(
                        rs.getString("file_name"),
                        rs.getInt("start_line"),
                        rs.getInt("end_line"),
                        rs.getString("content")
                ),
                fileName, startLine, endLine
        );
    }

    private Timestamp toTimestamp(OffsetDateTime value) {
        return value == null ? null : Timestamp.from(value.toInstant());
    }
}
