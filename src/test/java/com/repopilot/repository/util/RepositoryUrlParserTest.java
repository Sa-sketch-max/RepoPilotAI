package com.repopilot.repository.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryUrlParserTest {

    @Test
    void testValidUrl() {
        String[] result = RepositoryUrlParser.parse(
                "https://github.com/user/project"
        );

        assertEquals("user", result[0]);
        assertEquals("project", result[1]);
    }

    @Test
    void testGitExtension() {
        String[] result = RepositoryUrlParser.parse(
                "https://github.com/user/project.git"
        );

        assertEquals("project", result[1]);
    }

    @Test
    void testInvalidDomain() {
        assertThrows(IllegalArgumentException.class, () ->
                RepositoryUrlParser.parse(
                        "https://google.com/user/project"
                )
        );
    }

    @Test
    void testMissingRepository() {
        assertThrows(IllegalArgumentException.class, () ->
                RepositoryUrlParser.parse(
                        "https://github.com/user"
                )
        );
    }

    @Test
    void testInvalidPath() {
        assertThrows(IllegalArgumentException.class, () ->
                RepositoryUrlParser.parse(
                        "https://github.com/user/project/issues"
                )
        );
    }
}