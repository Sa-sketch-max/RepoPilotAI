package com.repopilot.analysis.model;

import java.util.List;

public record TypeInfo(
        String name,
        String kind, // CLASS, INTERFACE, RECORD, ENUM, ANNOTATION
        List<String> modifiers,
        List<String> annotations,
        List<String> extendedTypes,
        List<String> implementedTypes,
        List<FieldInfo> fields,
        List<ConstructorInfo> constructors,
        List<MethodInfo> methods,
        int startLine,
        int endLine
) {}