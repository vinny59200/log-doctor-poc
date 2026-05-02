package com.vv.logdoctor.service;

import com.vv.logdoctor.model.LogLine;
import com.vv.logdoctor.repository.LogEntryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class LogIndexer {

    private static final Pattern LEVEL_PATTERN = Pattern.compile("\\b(ERROR|WARN|INFO|DEBUG|TRACE)\\b");
    private static final Pattern TRACE_ID_PATTERN = Pattern.compile("\\b(?:traceId|trace_id|correlationId|corrId|requestId)=([A-Za-z0-9_.:-]+)");

    // Matches timestamps like:
    // 2026-05-02T10:14:01.100Z
    // 2026-05-02T10:14:01Z
    // 2026-05-02T10:14:01.100+02:00
    private static final Pattern ISO_OFFSET_TIMESTAMP_PATTERN = Pattern.compile(
            "^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?(?:Z|[+-]\\d{2}:\\d{2}))"
    );

    private final LogEntryRepository repository;
    private final Path logsFolder;

    public LogIndexer(LogEntryRepository repository,
                      @Value("${app.logs.folder}") String logsFolder) {
        this.repository = repository;
        this.logsFolder = Path.of(logsFolder);
    }

    public int reindex() throws IOException {
        if (!Files.exists(logsFolder)) {
            Files.createDirectories(logsFolder);
        }

        repository.clear();

        List<Path> files;
        try (var stream = Files.walk(logsFolder)) {
            files = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".log") || path.toString().endsWith(".txt"))
                    .toList();
        }

        int total = 0;

        for (Path file : files) {
            List<String> lines = Files.readAllLines(file);
            List<LogLine> batch = new ArrayList<>();

            String relativeFileName = logsFolder.relativize(file).toString().replace("\\", "/");

            for (int i = 0; i < lines.size(); i++) {
                String content = lines.get(i);
                batch.add(new LogLine(
                        relativeFileName,
                        i + 1,
                        content,
                        extractLogLevel(content),
                        extractTraceId(content),
                        extractTimestamp(content)
                ));
            }

            repository.saveAll(batch);
            total += batch.size();
        }

        return total;
    }

    private String extractLogLevel(String line) {
        Matcher matcher = LEVEL_PATTERN.matcher(line);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String extractTraceId(String line) {
        Matcher matcher = TRACE_ID_PATTERN.matcher(line);
        return matcher.find() ? matcher.group(1) : null;
    }

    private OffsetDateTime extractTimestamp(String line) {
        Matcher matcher = ISO_OFFSET_TIMESTAMP_PATTERN.matcher(line);

        if (!matcher.find()) {
            return null;
        }

        try {
            return OffsetDateTime.parse(matcher.group(1));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public Path logsFolder() {
        return logsFolder;
    }
}
