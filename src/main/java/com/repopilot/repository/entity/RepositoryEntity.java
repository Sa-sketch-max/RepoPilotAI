package com.repopilot.repository.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "repositories",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_repository_github_id",
                        columnNames = "github_id"
                )
        }
)
public class RepositoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "github_id", nullable = false)
    private Long githubId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String owner;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String language;

    @Column(name = "default_branch", nullable = false)
    private String defaultBranch;

    @Column(name = "html_url", nullable = false)
    private String htmlUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_ingested_at")
    private Instant lastIngestedAt;

    public RepositoryEntity(
            Long githubId,
            String name,
            String owner,
            String fullName,
            String description,
            String language,
            String defaultBranch,
            String htmlUrl
    ) {
        this.githubId = githubId;
        this.name = name;
        this.owner = owner;
        this.fullName = fullName;
        this.description = description;
        this.language = language;
        this.defaultBranch = defaultBranch;
        this.htmlUrl = htmlUrl;
        this.createdAt = Instant.now();
    }

    public void updateMetadata(
            String name,
            String owner,
            String fullName,
            String description,
            String language,
            String defaultBranch,
            String htmlUrl
    ) {
        this.name = name;
        this.owner = owner;
        this.fullName = fullName;
        this.description = description;
        this.language = language;
        this.defaultBranch = defaultBranch;
        this.htmlUrl = htmlUrl;
    }

    public void markIngested() {
        this.lastIngestedAt = Instant.now();
    }
}