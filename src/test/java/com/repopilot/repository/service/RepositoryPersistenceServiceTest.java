package com.repopilot.repository.service;

import com.repopilot.repository.dto.RepositoryResponse;
import com.repopilot.repository.dto.SourceFileResponse;
import com.repopilot.repository.entity.RepositoryEntity;
import com.repopilot.repository.entity.SourceFileEntity;
import com.repopilot.repository.persistance.RepositoryJpaRepository;
import com.repopilot.repository.persistance.SourceFileJpaRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class RepositoryPersistenceServiceTest {

    @Autowired
    private RepositoryPersistenceService persistenceService;

    @Autowired
    private RepositoryJpaRepository repositoryJpaRepository;

    @Autowired
    private SourceFileJpaRepository sourceFileJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private RepositoryResponse metadata;

    @BeforeEach
    void setUp() {

        metadata = mock(
                RepositoryResponse.class,
                RETURNS_DEEP_STUBS
        );

        when(metadata.id()).thenReturn(-10001L);
        when(metadata.name()).thenReturn("test-repository");
        when(metadata.owner().login()).thenReturn("test-owner");
        when(metadata.fullName())
                .thenReturn("test-owner/test-repository");
        when(metadata.defaultBranch()).thenReturn("main");
        when(metadata.language()).thenReturn("Java");
        when(metadata.htmlUrl())
                .thenReturn("https://github.com/test-owner/test-repository");
    }

    @Test
    void shouldPersistRepositoryAndSourceFiles() {

        Long repositoryId = persistenceService.saveRepository(
                metadata,
                List.of(createFile("Main.java", "sha1", "class Main {}"))
        );

        flushAndClear();

        RepositoryEntity repository = repositoryJpaRepository
                .findById(repositoryId)
                .orElseThrow();

        assertEquals("test-repository", repository.getName());
        assertNotNull(repository.getLastIngestedAt());

        SourceFileEntity file = sourceFileJpaRepository
                .findByRepository_IdAndPath(
                        repositoryId,
                        "Main.java"
                )
                .orElseThrow();

        assertEquals("class Main {}", file.getContent());
        assertEquals("sha1", file.getSha());
    }

    @Test
    void shouldPreventDuplicateIngestion() {

        List<SourceFileResponse> files = List.of(
                createFile("Main.java", "sha1", "class Main {}")
        );

        Long firstId = persistenceService.saveRepository(
                metadata,
                files
        );

        flushAndClear();

        Long secondId = persistenceService.saveRepository(
                metadata,
                files
        );

        flushAndClear();

        assertEquals(firstId, secondId);

        assertEquals(
                1L,
                sourceFileJpaRepository.countByRepository_Id(firstId)
        );
    }

    @Test
    void shouldSynchronizeModifiedAddedAndRemovedFiles() {

        Long repositoryId = persistenceService.saveRepository(
                metadata,
                List.of(
                        createFile("Main.java", "sha1", "class Main {}"),
                        createFile("Old.java", "sha2", "class Old {}")
                )
        );

        flushAndClear();

        persistenceService.saveRepository(
                metadata,
                List.of(
                        createFile("Main.java", "sha3",
                                "class Main { int value; }"),
                        createFile("New.java", "sha4", "class New {}")
                )
        );

        flushAndClear();

        SourceFileEntity modifiedFile = sourceFileJpaRepository
                .findByRepository_IdAndPath(
                        repositoryId,
                        "Main.java"
                )
                .orElseThrow();

        assertEquals("sha3", modifiedFile.getSha());
        assertEquals(
                "class Main { int value; }",
                modifiedFile.getContent()
        );

        assertTrue(sourceFileJpaRepository
                .findByRepository_IdAndPath(repositoryId, "New.java")
                .isPresent());

        assertTrue(sourceFileJpaRepository
                .findByRepository_IdAndPath(repositoryId, "Old.java")
                .isEmpty());

        assertEquals(
                2L,
                sourceFileJpaRepository
                        .countByRepository_Id(repositoryId)
        );
    }

    private SourceFileResponse createFile(
            String path,
            String sha,
            String content
    ) {

        return new SourceFileResponse(
                path,
                sha,
                (long) content.getBytes(StandardCharsets.UTF_8).length,
                content
        );
    }

    private void flushAndClear() {

        entityManager.flush();
        entityManager.clear();
    }
}