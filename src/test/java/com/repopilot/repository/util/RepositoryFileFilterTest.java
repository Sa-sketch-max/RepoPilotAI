package com.repopilot.repository.util;

import com.repopilot.repository.dto.GitTreeEntry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryFileFilterTest {

    @Test
    void testJavaFile() {
        GitTreeEntry entry = new GitTreeEntry(
                "src/main/java/BookingService.java",
                "100644", "blob", "abc123", 2000L
        );

        assertTrue(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testConfigurationFile() {
        GitTreeEntry entry = new GitTreeEntry(
                "src/main/resources/application.yml",
                "100644", "blob", "abc123", 1000L
        );

        assertTrue(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testBinaryFile() {
        GitTreeEntry entry = new GitTreeEntry(
                "images/logo.png",
                "100644", "blob", "abc123", 5000L
        );

        assertFalse(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testExcludedDirectory() {
        GitTreeEntry entry = new GitTreeEntry(
                "target/generated/Generated.java",
                "100644", "blob", "abc123", 2000L
        );

        assertFalse(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testOversizedFile() {
        GitTreeEntry entry = new GitTreeEntry(
                "LargeFile.java",
                "100644", "blob", "abc123", 500000L
        );

        assertFalse(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testEmptyFile() {
        GitTreeEntry entry = new GitTreeEntry(
                "Empty.java",
                "100644", "blob", "abc123", 0L
        );

        assertFalse(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testDirectory() {
        GitTreeEntry entry = new GitTreeEntry(
                "src/main/java",
                "040000", "tree", "abc123", null
        );

        assertFalse(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testEnvironmentFile() {
        GitTreeEntry entry = new GitTreeEntry(
                ".env",
                "100644", "blob", "abc123", 500L
        );

        assertFalse(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testSymbolicLink() {
        GitTreeEntry entry = new GitTreeEntry(
                "LinkedFile.java",
                "120000", "blob", "abc123", 100L
        );

        assertFalse(RepositoryFileFilter.isEligible(entry));
    }

    @Test
    void testDockerfile() {
        GitTreeEntry entry = new GitTreeEntry(
                "Dockerfile",
                "100644", "blob", "abc123", 500L
        );

        assertTrue(RepositoryFileFilter.isEligible(entry));
    }
}