package com.repopilot.repository.util;

import com.repopilot.repository.dto.GitTreeEntry;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryLimitsTest {

    private List<GitTreeEntry> createFiles(int count, long size) {

        List<GitTreeEntry> files = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            files.add(new GitTreeEntry(
                    "File" + i + ".java",
                    "100644",
                    "blob",
                    "abc123",
                    size
            ));
        }

        return files;
    }

    @Test
    void testValidRepository() {

        List<GitTreeEntry> files = createFiles(10, 1000L);

        assertDoesNotThrow(
                () -> RepositoryLimits.validate(files)
        );
    }

    @Test
    void testMaximumFileCount() {

        List<GitTreeEntry> files = createFiles(200, 1000L);

        assertDoesNotThrow(
                () -> RepositoryLimits.validate(files)
        );
    }

    @Test
    void testExceededFileCount() {

        List<GitTreeEntry> files = createFiles(201, 1000L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> RepositoryLimits.validate(files)
        );

        assertEquals(422, exception.getStatusCode().value());
    }

    @Test
    void testMaximumTotalSize() {

        List<GitTreeEntry> files =
                createFiles(40, 256 * 1024L);

        assertDoesNotThrow(
                () -> RepositoryLimits.validate(files)
        );
    }

    @Test
    void testExceededTotalSize() {

        List<GitTreeEntry> files =
                createFiles(41, 256 * 1024L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> RepositoryLimits.validate(files)
        );

        assertEquals(422, exception.getStatusCode().value());
    }

    @Test
    void testEmptyRepository() {

        assertDoesNotThrow(
                () -> RepositoryLimits.validate(List.of())
        );
    }
}