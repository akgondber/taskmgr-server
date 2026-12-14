package com.akgondber.taskmgr.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.akgondber.taskmgr.model.Organization;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Optional<Organization> findByInviteCode(String inviteCode);
}
