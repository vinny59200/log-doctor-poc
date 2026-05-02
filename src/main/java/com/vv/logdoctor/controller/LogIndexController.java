package com.vv.logdoctor.controller;

import com.vv.logdoctor.model.IndexResponse;
import com.vv.logdoctor.repository.LogEntryRepository;
import com.vv.logdoctor.service.LogIndexer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
public class LogIndexController {

    private final LogIndexer logIndexer;
    private final LogEntryRepository repository;

    public LogIndexController(LogIndexer logIndexer, LogEntryRepository repository) {
        this.logIndexer = logIndexer;
        this.repository = repository;
    }

    @PostMapping("/api/logs/index")
    public IndexResponse index() throws IOException {
        int indexedLines = logIndexer.reindex();
        return new IndexResponse(logIndexer.logsFolder().toString(), indexedLines);
    }

    @GetMapping("/api/logs/count")
    public Map<String, Object> count() {
        return Map.of("indexedLines", repository.count());
    }
}
