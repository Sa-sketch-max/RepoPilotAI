package com.repopilot.repository.persistance;

import com.repopilot.repository.entity.RepositoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepositoryJpaRepository
        extends JpaRepository<RepositoryEntity, Long> {

    Optional<RepositoryEntity> findByGithubId(Long gitHubId);

    boolean existsByGithubId(Long gitHubId);
}
