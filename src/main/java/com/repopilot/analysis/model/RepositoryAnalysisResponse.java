package com.repopilot.analysis.model;

import java.util.List;

public record RepositoryAnalysisResponse(
        Long repositoryId,
        int totalJavaFiles,
        int successfullyParsed,
        int failedToParse,
        List<AnalyzedFileResult> files
) {}