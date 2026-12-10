package com.repopilot.repository.service;

import com.repopilot.repository.dto.*;
import com.repopilot.repository.util.RepositoryFileFilter;
import com.repopilot.repository.util.RepositoryUrlParser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.List;
import com.repopilot.repository.util.RepositoryLimits;
import java.util.ArrayList;

@Service
public class GitHubService {
    private final RestClient restClient;

    public GitHubService() {
        this.restClient = RestClient.builder()
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("User-Agent", "RepoPilot-AI")
                .build();
    }

    public RepositoryResponse getRepository(String url) {
        String[] parts = RepositoryUrlParser.parse(url);

        String owner = parts[0];
        String repository = parts[1];

        return restClient.get()
                .uri("/repos/{owner}/{repo}", owner, repository)
                .retrieve()
                .body(RepositoryResponse.class);
    }

    public GitTreeResponse getRepositoryTree(String url) {
        RepositoryResponse metadata = getRepository(url);

        String owner = metadata.owner().login();
        String repository = metadata.name();
        String branch = metadata.defaultBranch();

        return restClient.get()
                .uri(
                        "/repos/{owner}/{repo}/git/trees/{branch}?recursive=1",
                        owner,
                        repository,
                        branch
                )
                .retrieve()
                .body(GitTreeResponse.class);
    }

    public List<GitTreeEntry> getEligibleFiles(String url) {

        GitTreeResponse response = getRepositoryTree(url);

        if (response == null || response.tree() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid GitHub tree response"
            );
        }

        if (response.truncated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Repository tree is incomplete"
            );
        }

        return response.tree()
                .stream()
                .filter(RepositoryFileFilter::isEligible)
                .toList();
    }

    public SourceFileResponse getSourceFile(String url, String path) {

        List<GitTreeEntry> files = getEligibleFiles(url);

        GitTreeEntry file = files.stream()
                .filter(entry -> entry.path().equals(path))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Eligible source file not found"
                ));

        String[] parts = RepositoryUrlParser.parse(url);

        return downloadSourceFile(
                parts[0],
                parts[1],
                file
        );
    }



        public List<SourceFileResponse> getAllSourceFiles(String url) {

        List<GitTreeEntry> files = getEligibleFiles(url);

        RepositoryLimits.validate(files);

        String[] parts = RepositoryUrlParser.parse(url);
        String owner = parts[0];
        String repository = parts[1];

        List<SourceFileResponse> sourceFiles = new ArrayList<>();

        for(GitTreeEntry file : files) {
            SourceFileResponse sourceFile = downloadSourceFile(
                    owner,
                    repository,
                    file
            );

            sourceFiles.add(sourceFile);
        }
        return sourceFiles;
        }


    private SourceFileResponse downloadSourceFile(
            String owner,
            String repository,
            GitTreeEntry file) {

        GitBlobResponse blob = restClient.get()
                .uri(
                        "/repos/{owner}/{repo}/git/blobs/{sha}",
                        owner,
                        repository,
                        file.sha()
                )
                .retrieve()
                .body(GitBlobResponse.class);

        if (blob == null
                || blob.content() == null
                || !"base64".equalsIgnoreCase(blob.encoding())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid GitHub blob response"
            );
        }

        byte[] decodedBytes;

        try {
            decodedBytes = Base64.getDecoder().decode(
                    blob.content()
                            .replace("\n", "")
                            .replace("\r", "")
            );

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid Base64 content"
            );
        }

        if (decodedBytes.length != file.size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unexpected file size"
            );
        }

        String sourceCode = new String(
                decodedBytes,
                StandardCharsets.UTF_8
        );

        return new SourceFileResponse(
                file.path(),
                file.sha(),
                file.size(),
                sourceCode
        );
    }



    }

