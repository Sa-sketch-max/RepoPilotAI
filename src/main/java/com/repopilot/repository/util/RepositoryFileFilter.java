package com.repopilot.repository.util;

import com.repopilot.repository.dto.GitTreeEntry;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

public class RepositoryFileFilter {

    private static final long MAX_FILE_SIZE = 256 * 1024;

    private static final Set<String> EXCLUDED_DIRECTORIES = Set.of(
            ".git", ".idea", ".vscode",
            "node_modules", "target",
            "build", "dist", ".gradle"
    );

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".java", ".xml", ".properties",
            ".yml", ".yaml", ".json",
            ".sql", ".md", ".gradle", ".kts"
    );

    public static boolean isEligible(GitTreeEntry entry) {

        if (!"blob".equals(entry.type())) {
            return false;
        }

        if (!"100644".equals(entry.mode())
                && !"100755".equals(entry.mode())) {
            return false;
        }

        if (entry.size() == null
                || entry.size() <= 0
                || entry.size() > MAX_FILE_SIZE) {
            return false;
        }

        String path = entry.path().toLowerCase(Locale.ROOT);

        boolean excludedDirectory = Arrays.stream(path.split("/"))
                .anyMatch(EXCLUDED_DIRECTORIES::contains);

        if (excludedDirectory) {
            return false;
        }

        String fileName = path.substring(path.lastIndexOf('/') + 1);

        if (fileName.equals(".env")
                || fileName.startsWith(".env.")) {
            return false;
        }

        if (fileName.equals("dockerfile")) {
            return true;
        }

        return ALLOWED_EXTENSIONS.stream()
                .anyMatch(path::endsWith);
    }
}