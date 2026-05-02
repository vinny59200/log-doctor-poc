package com.vv.logdoctor.model;

import java.util.List;

public record AnalyzeResponse(
        String issue,
        List<LogEvidence> evidence,
        String llmAnalysis
) {
}
