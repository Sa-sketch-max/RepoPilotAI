package com.repopilot.repository.controller;

import com.repopilot.repository.dto.*;
import com.repopilot.repository.service.GitHubService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.repopilot.repository.dto.RepositoryIngestionResponse;
import com.repopilot.repository.service.RepositoryIngestionService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryController {

    private final GitHubService gitHubService;
    private final RepositoryIngestionService ingestionService;

    public RepositoryController(
            GitHubService gitHubService,
            RepositoryIngestionService ingestionService
    ) {
        this.gitHubService = gitHubService;
        this.ingestionService = ingestionService;
    }

    @PostMapping
    public RepositoryResponse importRepository(@Valid @RequestBody RepositoryRequest request) {
        return gitHubService.getRepository(request.url());
    }

    @PostMapping("/tree")
    public GitTreeResponse getRepositoryTree(
            @Valid @RequestBody RepositoryRequest request) {

        return gitHubService.getRepositoryTree(request.url());
    }

    @PostMapping("/source")
    public SourceFileResponse getSourceFile(
            @Valid @RequestBody SourceFileRequest request) {

        return gitHubService.getSourceFile(
                request.url(),
                request.path()
        );
    }

    @PostMapping("/sources")
    public List<SourceFileResponse> getAllSourceFiles(
            @Valid @RequestBody RepositoryRequest request) {

        return gitHubService.getAllSourceFiles(request.url());
    }

    @PostMapping("/files")
    public List<GitTreeEntry> getEligibleFiles(
            @Valid @RequestBody RepositoryRequest request) {

        return gitHubService.getEligibleFiles(request.url());
    }

    @PostMapping("/ingest")
    public RepositoryIngestionResponse ingestRepository(
            @Valid @RequestBody RepositoryRequest request
    ) {
        return ingestionService.ingestRepository(request.url());
    }
}
