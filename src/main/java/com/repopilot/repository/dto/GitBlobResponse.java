package com.repopilot.repository.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GitBlobResponse(
        String sha,
        Long size,
        String encoding,
        String content
) {
}