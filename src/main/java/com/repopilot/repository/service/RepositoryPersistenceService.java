package com.repopilot.repository.service;

import com.repopilot.repository.dto.RepositoryResponse;
import com.repopilot.repository.dto.SourceFileResponse;
import com.repopilot.repository.entity.RepositoryEntity;
import com.repopilot.repository.entity.SourceFileEntity;
import com.repopilot.repository.persistance.RepositoryJpaRepository;
import com.repopilot.repository.persistance.SourceFileJpaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RepositoryPersistenceService {

    private final RepositoryJpaRepository repositoryJpaRepository;
    private final SourceFileJpaRepository sourceFileJpaRepository;

    public RepositoryPersistenceService(
            RepositoryJpaRepository repositoryJpaRepository,
            SourceFileJpaRepository sourceFileJpaRepository
    ) {
        this.repositoryJpaRepository = repositoryJpaRepository;
        this.sourceFileJpaRepository = sourceFileJpaRepository;
    }

    @Transactional
    public Long saveRepository(
            RepositoryResponse metadata,
            List<SourceFileResponse> sourceFiles
    ) {

        RepositoryEntity repository = repositoryJpaRepository
                .findByGithubId(metadata.id())
                .orElse(null);

        if (repository == null) {

            repository = new RepositoryEntity(
                    metadata.id(),
                    metadata.name(),
                    metadata.owner().login(),
                    metadata.fullName(),
                    metadata.description(),
                    metadata.language(),
                    metadata.defaultBranch(),
                    metadata.htmlUrl()
            );

        } else {

            repository.updateMetadata(
                    metadata.name(),
                    metadata.owner().login(),
                    metadata.fullName(),
                    metadata.description(),
                    metadata.language(),
                    metadata.defaultBranch(),
                    metadata.htmlUrl()
            );
        }

        repository = repositoryJpaRepository.save(repository);

        Map<String, SourceFileEntity> existingFiles =
                new HashMap<>();

        for (SourceFileEntity file :
                sourceFileJpaRepository
                        .findAllByRepository_Id(repository.getId())) {

            existingFiles.put(file.getPath(), file);
        }

        List<SourceFileEntity> newFiles = new ArrayList<>();

        for (SourceFileResponse source : sourceFiles) {

            SourceFileEntity existingFile =
                    existingFiles.remove(source.path());

            if (existingFile == null) {

                SourceFileEntity newFile = new SourceFileEntity(
                        repository,
                        source.path(),
                        source.sha(),
                        (long) source.size(),
                        source.content()
                );

                newFiles.add(newFile);

            } else if (existingFile.hasContentChanged(source.sha())) {

                existingFile.updateContent(
                        source.sha(),
                        (long) source.size(),
                        source.content()
                );
            }
        }

        sourceFileJpaRepository.saveAll(newFiles);

        sourceFileJpaRepository.deleteAll(existingFiles.values());

        repository.markIngested();

        return repository.getId();
    }
}