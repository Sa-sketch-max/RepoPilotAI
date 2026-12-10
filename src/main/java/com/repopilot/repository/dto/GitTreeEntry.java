package com.repopilot.repository.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GitTreeEntry(

    String path,
    String mode,
    String type,
    String sha,
    Long size

){}
