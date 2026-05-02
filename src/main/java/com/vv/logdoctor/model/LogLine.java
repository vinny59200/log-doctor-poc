package com.vv.logdoctor.model;

import java.time.OffsetDateTime;

public record LogLine(
        String fileName,
        int lineNumber,
        String content,
        String logLevel,
        String traceId,
        OffsetDateTime logTime
) {
}
