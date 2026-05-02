package com.vv.logdoctor.service;

import com.vv.logdoctor.model.LogEvidence;
import com.vv.logdoctor.model.SearchHit;
import com.vv.logdoctor.repository.LogEntryRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LogSearchService {

    private final LogEntryRepository repository;

    public LogSearchService(LogEntryRepository repository) {
        this.repository = repository;
    }

    public List<LogEvidence> retrieveEvidence(String issue,
                                               OffsetDateTime from,
                                               OffsetDateTime to,
                                               int searchLimit,
                                               int contextRadius) {
        List<SearchHit> hits = repository.search(issue, from, to, searchLimit);

        Map<String, LogEvidence> deduplicated = new LinkedHashMap<>();

        for (SearchHit hit : hits) {
            LogEvidence evidence = repository.contextAround(hit.fileName(), hit.lineNumber(), contextRadius);
            String key = evidence.fileName() + ":" + evidence.startLine() + "-" + evidence.endLine();
            deduplicated.putIfAbsent(key, evidence);
        }

        return deduplicated.values().stream().toList();
    }
}
