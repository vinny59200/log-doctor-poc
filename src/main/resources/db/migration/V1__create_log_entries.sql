CREATE TABLE IF NOT EXISTS log_entries (
    id BIGSERIAL PRIMARY KEY,
    file_name TEXT NOT NULL,
    line_number INTEGER NOT NULL,
    content TEXT NOT NULL,
    log_level TEXT,
    trace_id TEXT,
    log_time TIMESTAMPTZ,
    search_vector TSVECTOR GENERATED ALWAYS AS (
        to_tsvector('simple', coalesce(content, ''))
    ) STORED
);

CREATE INDEX IF NOT EXISTS idx_log_entries_search_vector
    ON log_entries USING GIN (search_vector);

CREATE INDEX IF NOT EXISTS idx_log_entries_file_line
    ON log_entries (file_name, line_number);

CREATE INDEX IF NOT EXISTS idx_log_entries_trace_id
    ON log_entries (trace_id);

CREATE INDEX IF NOT EXISTS idx_log_entries_level
    ON log_entries (log_level);
