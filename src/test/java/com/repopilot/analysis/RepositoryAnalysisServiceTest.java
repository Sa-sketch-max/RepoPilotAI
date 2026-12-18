package com.repopilot.analysis;

import com.repopilot.analysis.model.RepositoryAnalysisResponse;
import com.repopilot.repository.entity.RepositoryEntity;
import com.repopilot.repository.entity.SourceFileEntity;
import com.repopilot.repository.persistance.RepositoryJpaRepository;
import com.repopilot.repository.persistance.SourceFileJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepositoryAnalysisServiceTest {

    @Mock
    private RepositoryJpaRepository repositoryJpaRepository;

    @Mock
    private SourceFileJpaRepository sourceFileJpaRepository;

    private RepositoryAnalysisService analysisService;

    @BeforeEach
    void setUp() {
        analysisService = new RepositoryAnalysisService(
                repositoryJpaRepository,
                sourceFileJpaRepository,
                new JavaSourceParser()
        );
    }

    @Test
    void shouldAnalyzeOnlyJavaFilesAndTrackSuccessAndFailure() {
        RepositoryEntity repo = mock(RepositoryEntity.class);
        when(repo.getId()).thenReturn(1L);

        SourceFileEntity validJava = mock(SourceFileEntity.class);
        when(validJava.getPath()).thenReturn("src/Main.java");
        when(validJava.getContent()).thenReturn("public class Main { public void run() {} }");

        SourceFileEntity brokenJava = mock(SourceFileEntity.class);
        when(brokenJava.getPath()).thenReturn("src/Broken.java");
        when(brokenJava.getContent()).thenReturn("public class Broken { void test( { }");

        SourceFileEntity readme = mock(SourceFileEntity.class);
        when(readme.getPath()).thenReturn("README.md");

        when(repositoryJpaRepository.findById(1L)).thenReturn(Optional.of(repo));
        when(sourceFileJpaRepository.findByRepositoryId(1L))
                .thenReturn(List.of(validJava, brokenJava, readme));

        RepositoryAnalysisResponse response = analysisService.analyzeRepository(1L);

        assertEquals(1L, response.repositoryId());
        assertEquals(2, response.totalJavaFiles());
        assertEquals(1, response.successfullyParsed());
        assertEquals(1, response.failedToParse());
        assertEquals(2, response.files().size());
        assertTrue(response.files().get(0).parsedFile().parseSuccess());
        assertFalse(response.files().get(1).parsedFile().parseSuccess());
    }

    @Test
    void shouldThrowNotFoundWhenRepositoryDoesNotExist() {
        when(repositoryJpaRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> analysisService.analyzeRepository(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}