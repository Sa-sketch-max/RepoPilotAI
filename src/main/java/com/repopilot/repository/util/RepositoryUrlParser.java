package com.repopilot.repository.util;

import java.net.URI;

public class RepositoryUrlParser {

    public static String[] parse(String url) {

        URI uri = URI.create(url.trim());

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || !"github.com".equalsIgnoreCase(uri.getHost())) {
            throw new IllegalArgumentException(
                    "Invalid GitHub repository URL"
            );
        }

        String path = uri.getPath();

        String[] parts = path.split("/");

        if (parts.length != 3
                || parts[1].isBlank()
                || parts[2].isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid repository path"
            );
        }

        String owner = parts[1];
        String repository = parts[2];

        if (repository.endsWith(".git")) {
            repository = repository.substring(
                    0, repository.length() - 4
            );
        }

        if (!owner.matches("[a-zA-Z0-9-]+")
                || !repository.matches("[a-zA-Z0-9_.-]+")
                || repository.equals(".")
                || repository.equals("..")) {
            throw new IllegalArgumentException(
                    "Invalid repository name or owner"
            );
        }

        return new String[]{owner, repository};
    }
}