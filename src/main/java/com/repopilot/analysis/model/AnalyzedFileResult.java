package com.repopilot.analysis.model;

public record AnalyzedFileResult(
        String filePath,
        ParsedJavaFile parsedFile
) {}