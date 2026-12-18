package com.repopilot.repository.service;

import com.repopilot.repository.dto.RepositoryIngestionResponse;
import com.repopilot.repository.dto.RepositoryResponse;
import com.repopilot.repository.dto.SourceFileResponse;
import com.repopilot.repository.service.GitHubService;
import com.repopilot.repository.service.RepositoryPersistenceService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RepositoryIngestionService {
    private final GitHubService gitHubService;
    private final RepositoryPersistenceService persistenceService;

    public RepositoryIngestionService(
            GitHubService gitHubService,
            RepositoryPersistenceService persistenceService) {
        this.gitHubService = gitHubService;
        this.persistenceService = persistenceService;
    }

    public RepositoryIngestionResponse ingestRepository(String url){
        RepositoryResponse metadata =
                gitHubService.getRepository(url);
        List<SourceFileResponse> sourceFiles =
                gitHubService.getAllSourceFiles(url);
        long totalBytes = sourceFiles.stream()
                .mapToLong(SourceFileResponse::size)
                .sum();

        Long repositoryId = persistenceService.saveRepository(
                metadata,
                sourceFiles
        );

        return new RepositoryIngestionResponse(
                repositoryId,
                metadata.fullName(),
                sourceFiles.size(),
                totalBytes,
                "SUCCESS"
        );
    }
}
