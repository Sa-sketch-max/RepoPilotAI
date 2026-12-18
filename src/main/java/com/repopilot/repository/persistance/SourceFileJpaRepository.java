package com.repopilot.repository.persistance;

import com.repopilot.repository.entity.SourceFileEntity;
import org.aspectj.apache.bcel.classfile.SourceFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SourceFileJpaRepository
extends JpaRepository<SourceFileEntity, Long>{

    List<SourceFileEntity> findAllByRepository_Id(Long repositoryId);
    List<SourceFileEntity> findByRepositoryId(Long repositoryId);

    Optional<SourceFileEntity> findByRepository_IdAndPath(Long repositoryId, String path);

    long countByRepository_Id(Long repositoryId);
}

