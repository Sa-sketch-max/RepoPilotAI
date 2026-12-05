package com.repopilot.repository.controller;

import com.repopilot.repository.dto.RepositoryRequest;
import com.repopilot.repository.dto.RepositoryResponse;
import com.repopilot.repository.service.GitHubService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryController {

    private final GitHubService gitHubService;

    public RepositoryController(GitHubService gitHubService) {
        this.gitHubService = gitHubService;

    }

    @PostMapping
    public RepositoryResponse importRepository(@Valid @RequestBody RepositoryRequest request) {
        return gitHubService.getRepository(request.url());
    }
}
