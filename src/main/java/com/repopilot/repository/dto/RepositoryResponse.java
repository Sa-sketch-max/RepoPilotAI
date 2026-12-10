package com.repopilot.repository.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RepositoryResponse (

    Long id,
    String name,

    @JsonProperty("full_name")
    String fullName,

    String description,
    String language,

    @JsonProperty("default_branch")
    String defaultBranch,

    @JsonProperty("html_url")
    String htmlUrl,

    Owner owner
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Owner(String login) {}
}
