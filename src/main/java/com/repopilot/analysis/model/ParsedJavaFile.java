package com.repopilot.analysis.model;

import java.util.List;

public record ParsedJavaFile(
        String packageName,
        List<String> imports,
        List<TypeInfo> types,
        boolean parseSuccess,
        List<String> parseErrors
) {
    public static ParsedJavaFile failed(List<String> errors) {
        return new ParsedJavaFile("", List.of(), List.of(), false, List.copyOf(errors));
    }
}