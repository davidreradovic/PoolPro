package com.example.backend.repository;

import com.example.backend.entity.Photo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Integer> {

    List<Photo> findByTask_IdTask(Integer taskId);

    List<Photo> findByTask_Project_IdProject(Integer idProject);

    @EntityGraph(attributePaths = {"task", "task.project"})
    List<Photo> findByTask_Project_IdProjectIn(Collection<Integer> projectIds);
}