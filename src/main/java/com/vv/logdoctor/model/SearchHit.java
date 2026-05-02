package com.vv.logdoctor.model;

import java.time.OffsetDateTime;

public record SearchHit(
        String fileName,
        int lineNumber,
        String content,
        String traceId,
        OffsetDateTime logTime,
        double rank
) {
}
