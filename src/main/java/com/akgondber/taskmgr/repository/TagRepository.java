package com.akgondber.taskmgr.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Tag;

public interface TagRepository extends JpaRepository<Tag, Long> {
    List<Tag> findAllByOrganizationOrderByNameAsc(Organization organization);
    Optional<Tag> findByOrganizationAndNameIgnoreCase(Organization organization, String name);
    Optional<Tag> findByIdAndOrganization(Long id, Organization organization);
}
