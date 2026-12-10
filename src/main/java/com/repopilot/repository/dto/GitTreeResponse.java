package com.repopilot.repository.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GitTreeResponse(
    String sha,
    List<GitTreeEntry> tree,
    boolean truncated
){}
