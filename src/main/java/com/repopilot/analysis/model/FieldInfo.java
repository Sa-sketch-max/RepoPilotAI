package com.repopilot.analysis.model;

import java.util.List;

public record FieldInfo(
        String name,
        String type,
        List<String> modifiers,
        List<String> annotations,
        int lineNumber
) {}