package com.repopilot.repository.dto;

import io.micrometer.core.instrument.distribution.StepBucketHistogram;
import jakarta.validation.constraints.NotBlank;

public record SourceFileRequest(
        @NotBlank String url,
        @NotBlank String path
) {
}