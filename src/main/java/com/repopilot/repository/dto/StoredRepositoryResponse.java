package com.repopilot.repository.dto;

import java.time.Instant;

public record StoredRepositoryResponse(
        Long id,
        Long githubId,
        String fullName,
        String description,
        String language,
        String defaultBranch,
        String htmlUrl,
        Instant createdAt,
        Instant lastIngestedAt
) {
}