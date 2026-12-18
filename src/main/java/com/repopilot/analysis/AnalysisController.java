package com.repopilot.analysis;

import com.repopilot.analysis.model.RepositoryAnalysisResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/repositories")
public class AnalysisController {

    private final RepositoryAnalysisService repositoryAnalysisService;

    public AnalysisController(RepositoryAnalysisService repositoryAnalysisService) {
        this.repositoryAnalysisService = repositoryAnalysisService;
    }

    @GetMapping("/{repositoryId}/analysis")
    public ResponseEntity<RepositoryAnalysisResponse> analyzeRepository(@PathVariable Long repositoryId) {
        return ResponseEntity.ok(repositoryAnalysisService.analyzeRepository(repositoryId));
    }
}