package com.akgondber.taskmgr.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Workspace;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {
    List<Workspace> findAllByOrganizationOrderByIdAsc(Organization organization);
    Optional<Workspace> findByIdAndOrganization(Long id, Organization organization);
}
