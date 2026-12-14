package com.akgondber.taskmgr.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Task;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {
    Optional<Task> findByIdAndOrganization(Long id, Organization organization);

    List<Task> findTop20ByOrganizationAndBoardWorkspace_IdAndCompletedFalse(Organization org, Long workspaceId);
    List<Task> findTop20ByOrganizationAndBoardWorkspace_IdAndBoardIdAndCompletedFalse(Organization org, Long workspaceId, Long boardId);
    List<Task> findTop20ByOrganizationAndCompletedFalse(Organization org);
    List<Task> findTop20ByOrganizationAndBoardIdAndCompletedFalse(Organization org, Long boardId);

    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN t.visibleToUsers v " +
            "WHERE t.organization = :org AND t.completed = false AND (t.creator = :user OR t.assignee = :user OR v = :user)")
    List<Task> findActivePoolForEmployee(@Param("org") Organization org, @Param("user") AppUser user, Pageable pageable);

    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN t.visibleToUsers v " +
            "WHERE t.organization = :org AND t.board.workspace.id = :workspaceId AND t.completed = false " +
            "AND (t.creator = :user OR t.assignee = :user OR v = :user)"
    )
    List<Task> findActivePoolForEmployeeByWorkspace(
        @Param("org") Organization org,
        @Param("workspaceId") Long workspaceId,
        @Param("user") AppUser user,
        Pageable pageable
    );
    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN t.visibleToUsers v " +
            "WHERE t.organization = :org AND t.board.id = :boardId AND t.completed = false "+
            "AND (t.creator = :user OR t.assignee = :user OR v = :user)")
    List<Task> findActivePoolForEmployeeByBoard(
        @Param("org") Organization org,
        @Param("boardId") Long boardId,
        @Param("user") AppUser user,
        Pageable pageable);
    
    
    @Query("SELECT DISTINCT t FROM Task t LEFT JOIN t.visibleToUsers v " +
            "WHERE t.organization = :org AND t.board.workspace.id = :workspaceId AND t.board.id = :boardId AND t.completed = false " +
            "AND (t.creator = :user OR t.assignee = :user OR v = :user)")
    List<Task> findActivePoolForEmployeeByWorkspaceAndBoard(
        @Param("org") Organization org,
        @Param("workspaceId") Long workspaceId,
        @Param("boardId") Long boardId,
        @Param("user") AppUser user,
        Pageable pageable
    );

    List<Task> findAllByBoard_IdOrderByPositionAscIdDesc(Long boardId);
}
