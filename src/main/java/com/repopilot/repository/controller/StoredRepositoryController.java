package com.repopilot.repository.controller;

import com.repopilot.repository.dto.*;
import com.repopilot.repository.service.RepositoryQueryService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/repositories/stored")
public class StoredRepositoryController {

    private final RepositoryQueryService queryService;

    public StoredRepositoryController(
            RepositoryQueryService queryService
    ) {
        this.queryService = queryService;
    }

    @GetMapping
    public List<StoredRepositoryResponse> getAllRepositories() {

        return queryService.getAllRepositories();
    }

    @GetMapping("/{id}")
    public StoredRepositoryResponse getRepository(
            @PathVariable Long id
    ) {

        return queryService.getRepository(id);
    }

    @GetMapping("/{id}/files")
    public List<StoredFileSummary> getFiles(
            @PathVariable Long id
    ) {

        return queryService.getFiles(id);
    }

    @GetMapping("/{id}/source")
    public SourceFileResponse getSourceFile(
            @PathVariable Long id,
            @RequestParam String path
    ) {

        return queryService.getSourceFile(id, path);
    }
}
