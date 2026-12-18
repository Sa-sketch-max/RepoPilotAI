package com.repopilot.repository.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AccessLevel;

import java.time.Instant;
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "source_files",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_repository_file_path",
                        columnNames = {"repository_id", "path"}
                )
        }
)

public class SourceFileEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repository_id", nullable = false)
    private RepositoryEntity repository;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String path;

    @Column(nullable = false)
    private String sha;

    @Column(nullable = false)
    private Long size;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;



public SourceFileEntity(
        RepositoryEntity repository,
        String path,
        String sha,
        Long size,
        String content
){
    this.repository = repository;
    this.path = path;
    this.sha = sha;
    this.size = size;
    this.content = content;

    Instant now = Instant.now();

    this.createdAt = now;
    this.updatedAt = now;
}

public void updateContent(String sha,
                          Long size,
                          String content){
    this.sha = sha;
    this.size = size;
    this.content = content;
    this.updatedAt = Instant.now();
}

public boolean hasContentChanged(String newSha){
    return !this.sha.equals(newSha);
}
}
