package com.akgondber.taskmgr.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Organization;

public interface UserRepository extends JpaRepository<AppUser, Long> {
        Optional<AppUser> findByUsername(String username);
        boolean existsByUsername(String username);
        List<AppUser> findAllByOrganization(Organization organization);
}
