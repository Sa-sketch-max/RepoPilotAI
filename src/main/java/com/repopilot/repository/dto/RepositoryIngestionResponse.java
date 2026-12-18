package com.repopilot.repository.dto;

public record RepositoryIngestionResponse(
        Long repositoryId,
        String fullName,
        int totalFiles,
        long totalBytes,
        String status
) {
}