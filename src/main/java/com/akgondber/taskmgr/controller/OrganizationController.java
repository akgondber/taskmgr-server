package com.akgondber.taskmgr.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.akgondber.taskmgr.dto.UpdateOrganizationRequest;
import com.akgondber.taskmgr.dto.UpdatePermissionsRequest;
import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.repository.UserRepository;
import com.akgondber.taskmgr.service.OrganizationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/org")
public class OrganizationController {
    private final UserRepository userRepository;
    private final OrganizationService organizationService;

    public OrganizationController(UserRepository userRepository, OrganizationService organizationService) {
        this.userRepository = userRepository;
        this.organizationService = organizationService;
    }

    @GetMapping("/users")
    public List<AppUser> getOrganizationUsers(Principal principal) {
        AppUser currentUser = userRepository.findByUsername(principal.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return userRepository.findAllByOrganization(currentUser.getOrganization());
    }

    @PatchMapping("/users/{userId}/permissions")
    public AppUser updateUserPermissions(@PathVariable Long userId,
                                         @RequestBody UpdatePermissionsRequest request,
                                         Principal principal) {
        AppUser currentUser = userRepository.findByUsername(principal.getName())
                                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        
        if (currentUser.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only administrators can modify user roles and permissions");
        }

        AppUser targetUser = userRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        
        if (!targetUser.getOrganization().getId().equals(currentUser.getOrganization().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User belongs to a different organization");
        }

        targetUser.setRole(request.role());
        targetUser.setCanManageEmployeeTasks(
            request.role() == Role.ADMIN || (request.role() == Role.MANAGER && request.canManageEmployeeTasks())
        );

        return userRepository.save(targetUser);
    }

    @PatchMapping
    public Organization updateOrganization(
        @Valid @RequestBody UpdateOrganizationRequest request,
        Authentication authentication
    ) {
        return organizationService.updateOrganizationName(authentication.getName(), request.name());
    }
}
