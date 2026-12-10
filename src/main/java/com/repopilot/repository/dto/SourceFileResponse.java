package com.repopilot.repository.dto;

public record SourceFileResponse(
        String path,
        String sha,
        Long size,
        String content
) {
}