package com.repopilot.repository.util;

import com.repopilot.repository.dto.GitTreeEntry;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

public class RepositoryLimits {
    private static final int MAX_FILES = 200;

    private static final long MAX_TOTAL_SIZE =
            10L * 1024 * 1024;

    public static void validate(List<GitTreeEntry> files){

        if (files.size() > MAX_FILES) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Repository exceeds maximum file count"
            );
        }

        long totalSize = files.stream()
                .mapToLong(GitTreeEntry::size)
                .sum();

        if (totalSize > MAX_TOTAL_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Repository exceeds maximum total source size"
            );
        }
    }
}
