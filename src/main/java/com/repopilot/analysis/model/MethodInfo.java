package com.repopilot.analysis.model;

import java.util.List;

public record MethodInfo(
        String name,
        String returnType,
        List<ParameterInfo> parameters,
        List<String> modifiers,
        List<String> annotations,
        int startLine,
        int endLine
) {}