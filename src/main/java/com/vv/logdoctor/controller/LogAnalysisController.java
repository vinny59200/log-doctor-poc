package com.vv.logdoctor.controller;

import com.vv.logdoctor.model.AnalyzeRequest;
import com.vv.logdoctor.model.AnalyzeResponse;
import com.vv.logdoctor.service.LogAnalysisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
public class LogAnalysisController {

    private final LogAnalysisService logAnalysisService;

    public LogAnalysisController(LogAnalysisService logAnalysisService) {
        this.logAnalysisService = logAnalysisService;
    }

    @PostMapping("/api/analyze")
    public AnalyzeResponse analyze(@Valid @RequestBody AnalyzeRequest request) {
        return logAnalysisService.analyze(request);
    }
}
