package com.akgondber.taskmgr.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.akgondber.taskmgr.model.Board;
import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Workspace;

public interface BoardRepository extends JpaRepository<Board, Long> {
    List<Board> findAllByWorkspaceOrderByPositionAscIdAsc(Workspace workspace);
    Optional<Board> findByIdAndWorkspace_Organization(Long id, Organization organization);
}
