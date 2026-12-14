package com.akgondber.taskmgr.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.repository.OrganizationRepository;
import com.akgondber.taskmgr.repository.UserRepository;

@Service
public class OrganizationService {
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;

    public OrganizationService(UserRepository userRepository, OrganizationRepository organizationRepository) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
    }

    public Organization updateOrganizationName(String username, String newName) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        
        if (user.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins can rename the organization");
        }

        Organization org = user.getOrganization();
        org.setName(newName.trim());
        return organizationRepository.save(org);
    }
}
