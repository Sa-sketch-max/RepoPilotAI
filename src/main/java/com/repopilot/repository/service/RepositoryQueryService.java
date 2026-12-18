package com.repopilot.repository.service;

import com.repopilot.repository.dto.*;
import com.repopilot.repository.entity.RepositoryEntity;
import com.repopilot.repository.entity.SourceFileEntity;
import com.repopilot.repository.persistance.RepositoryJpaRepository;
import com.repopilot.repository.persistance.SourceFileJpaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RepositoryQueryService {

    private final RepositoryJpaRepository repositoryJpaRepository;

    private final SourceFileJpaRepository sourceFileJpaRepository;

    public RepositoryQueryService(
            RepositoryJpaRepository repositoryJpaRepository,
            SourceFileJpaRepository sourceFileJpaRepository
    ) {
        this.repositoryJpaRepository = repositoryJpaRepository;
        this.sourceFileJpaRepository = sourceFileJpaRepository;
    }

    public List<StoredRepositoryResponse> getAllRepositories() {

        return repositoryJpaRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public StoredRepositoryResponse getRepository(Long id) {

        return toResponse(findRepository(id));
    }

    public List<StoredFileSummary> getFiles(Long repositoryId) {

        findRepository(repositoryId);

        return sourceFileJpaRepository
                .findAllByRepository_Id(repositoryId)
                .stream()
                .map(file -> new StoredFileSummary(
                        file.getPath(),
                        file.getSha(),
                        file.getSize()
                ))
                .toList();
    }

    public SourceFileResponse getSourceFile(
            Long repositoryId,
            String path
    ) {

        findRepository(repositoryId);

        SourceFileEntity file = sourceFileJpaRepository
                .findByRepository_IdAndPath(
                        repositoryId,
                        path
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Source file not found"
                ));

        return new SourceFileResponse(
                file.getPath(),
                file.getSha(),
                file.getSize(),
                file.getContent()
        );
    }

    private RepositoryEntity findRepository(Long id) {

        return repositoryJpaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Repository not found"
                ));
    }

    private StoredRepositoryResponse toResponse(
            RepositoryEntity repository
    ) {

        return new StoredRepositoryResponse(
                repository.getId(),
                repository.getGithubId(),
                repository.getFullName(),
                repository.getDescription(),
                repository.getLanguage(),
                repository.getDefaultBranch(),
                repository.getHtmlUrl(),
                repository.getCreatedAt(),
                repository.getLastIngestedAt()
        );
    }
}
