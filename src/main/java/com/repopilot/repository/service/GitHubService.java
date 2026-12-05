package com.repopilot.repository.service;

import com.repopilot.repository.dto.RepositoryResponse;
import com.repopilot.repository.util.RepositoryUrlParser;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class GitHubService {
    private final RestClient restClient;

    public GitHubService() {
        this.restClient = RestClient.builder()
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("User-Agent", "RepoPilot-AI")
                .build();
    }

    public RepositoryResponse getRepository(String url) {
        String[] parts = RepositoryUrlParser.parse(url);

        String owner = parts[0];
        String repository = parts[1];

        return restClient.get()
                .uri("/repos/{owner}/{repo}", owner, repository)
                .retrieve()
                .body(RepositoryResponse.class);
    }


}
