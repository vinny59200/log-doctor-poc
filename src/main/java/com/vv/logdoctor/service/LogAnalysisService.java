package com.vv.logdoctor.service;

import com.vv.logdoctor.model.AnalyzeRequest;
import com.vv.logdoctor.model.AnalyzeResponse;
import com.vv.logdoctor.model.LogEvidence;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class LogAnalysisService {

    private final LogSearchService logSearchService;
    private final ChatClient chatClient;

    public LogAnalysisService(LogSearchService logSearchService, ChatClient.Builder chatClientBuilder) {
        this.logSearchService = logSearchService;
        this.chatClient = chatClientBuilder.build();
    }

    public AnalyzeResponse analyze(AnalyzeRequest request) {
        List<LogEvidence> evidence = logSearchService.retrieveEvidence(
                request.issue(),
                request.from(),
                request.to(),
                request.effectiveSearchLimit(),
                request.effectiveContextRadius()
        );

        if (evidence.isEmpty()) {
            return new AnalyzeResponse(
                    request.issue(),
                    evidence,
                    "No relevant log evidence was found with the current full-text search query and time window."
            );
        }

        String evidenceText = evidence.stream()
                .map(this::formatEvidence)
                .collect(Collectors.joining("\n\n---\n\n"));

        String answer = chatClient.prompt()
                .system("""
                        You are a production log analysis assistant.

                        Rules:
                        - Use only the provided log evidence.
                        - Do not invent file names, line numbers, services, users, timestamps, or causes.
                        - If the evidence is insufficient, say so clearly.
                        - Be concrete and technical.
                        - Prefer probable root cause + suggested fix + next checks.
                        """)
                .user("""
                        User issue:
                        %s

                        Time window:
                        from=%s
                        to=%s

                        Log evidence:
                        %s

                        Return:
                        1. Probable root cause
                        2. Suggested fix
                        3. Evidence used, with file name and line range
                        4. Confidence: LOW, MEDIUM, or HIGH
                        5. Next investigation steps
                        """.formatted(request.issue(), request.from(), request.to(), evidenceText))
                .call()
                .content();

        return new AnalyzeResponse(request.issue(), evidence, answer);
    }

    private String formatEvidence(LogEvidence evidence) {
        return """
                File: %s
                Lines: %d-%d
                Content:
                %s
                """.formatted(
                evidence.fileName(),
                evidence.startLine(),
                evidence.endLine(),
                evidence.content()
        );
    }
}
