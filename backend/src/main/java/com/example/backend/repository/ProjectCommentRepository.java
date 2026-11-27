package com.example.backend.repository;

import com.example.backend.entity.ProjectComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

public interface ProjectCommentRepository extends JpaRepository<ProjectComment, Integer> {
    @EntityGraph(attributePaths = {"user", "reply"})
    List<ProjectComment> findByProject_IdProject(Integer projectId);
}
