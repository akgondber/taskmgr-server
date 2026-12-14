package com.akgondber.taskmgr.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.akgondber.taskmgr.model.Subtask;

@Repository
public interface SubtaskRepository extends JpaRepository<Subtask, Long> {
    Optional<Subtask> findByIdAndTaskId(Long id, Long taskId);
}
