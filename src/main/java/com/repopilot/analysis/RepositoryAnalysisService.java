package com.repopilot.analysis;

import com.repopilot.analysis.model.AnalyzedFileResult;
import com.repopilot.analysis.model.ParsedJavaFile;
import com.repopilot.analysis.model.RepositoryAnalysisResponse;
import com.repopilot.repository.entity.RepositoryEntity;
import com.repopilot.repository.entity.SourceFileEntity;
import com.repopilot.repository.persistance.RepositoryJpaRepository;
import com.repopilot.repository.persistance.SourceFileJpaRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RepositoryAnalysisService {
    private final RepositoryJpaRepository repositoryJpaRepository;
    private final SourceFileJpaRepository sourceFileJpaRepository;
    private final JavaSourceParser javaSourceParser;

    public RepositoryAnalysisService(
            RepositoryJpaRepository repositoryJpaRepository,
            SourceFileJpaRepository sourceFileJpaRepository,
            JavaSourceParser javaSourceParser
    ) {
        this.repositoryJpaRepository = repositoryJpaRepository;
        this.sourceFileJpaRepository = sourceFileJpaRepository;
        this.javaSourceParser = javaSourceParser;
    }

    @Transactional(readOnly = true)
    public RepositoryAnalysisResponse analyzeRepository(Long repositoryId){
        RepositoryEntity repository = repositoryJpaRepository.findById(repositoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Repository not found with Id"
+ repositoryId));

        List<SourceFileEntity> sourceFiles = sourceFileJpaRepository.findByRepositoryId(repository.getId());

        List<AnalyzedFileResult> analyzedFiles = sourceFiles.stream()
                .filter(file -> file.getPath() != null && file.getPath().endsWith(".java"))
                .map(file -> {
                    ParsedJavaFile parsed = javaSourceParser.parse(file.getContent());
                    return new AnalyzedFileResult(file.getPath(), parsed);
                })
                .toList();

        int successCount = (int) analyzedFiles.stream()
                .filter(f -> f.parsedFile().parseSuccess())
                .count();
        int failedCount = analyzedFiles.size()-successCount;

        return new RepositoryAnalysisResponse(
                repository.getId(),
                analyzedFiles.size(),
                successCount,
                failedCount,
                analyzedFiles
        );


    }
}
