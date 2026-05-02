package com.vv.logdoctor.model;

import jakarta.validation.constraints.NotBlank;

import java.time.OffsetDateTime;

public record AnalyzeRequest(
        @NotBlank String issue,
        OffsetDateTime from,
        OffsetDateTime to,
        Integer searchLimit,
        Integer contextRadius
) {
    public int effectiveSearchLimit() {
        return searchLimit == null ? 10 : searchLimit;
    }

    public int effectiveContextRadius() {
        return contextRadius == null ? 30 : contextRadius;
    }
}
