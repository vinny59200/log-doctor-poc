package com.vv.logdoctor.model;

public record IndexResponse(
        String folder,
        int indexedLines
) {
}
