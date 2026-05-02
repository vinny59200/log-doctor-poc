package com.vv.logdoctor.model;

public record LogEvidence(
        String fileName,
        int startLine,
        int endLine,
        String content
) {
}
