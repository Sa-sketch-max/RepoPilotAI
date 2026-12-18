package com.repopilot.repository.dto;

public record StoredFileSummary(
        String path,
        String sha,
        Long size
) {
}