package com.akgondber.taskmgr.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.akgondber.taskmgr.dto.CreateWorkspaceRequest;
import com.akgondber.taskmgr.dto.UpdateWorkspaceRequest;
import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Workspace;
import com.akgondber.taskmgr.repository.UserRepository;
import com.akgondber.taskmgr.repository.WorkspaceRepository;

@Service
public class WorkspaceService {
    private final WorkspaceRepository workspaceRepository;
    private final UserRepository userRepository;

    public WorkspaceService(WorkspaceRepository workspaceRepository, UserRepository userRepository) {
        this.workspaceRepository = workspaceRepository;
        this.userRepository = userRepository;
    }

    private AppUser getUser(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private void checkManagerOrAdmin(AppUser user) {
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.MANAGER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins and managers can manage workspaces");
        }
    }

    public List<Workspace> getWorkspaces(String username) {
        AppUser user = getUser(username);
        return workspaceRepository.findAllByOrganizationOrderByIdAsc(user.getOrganization());
    }

    public Workspace createWorkspace(CreateWorkspaceRequest request, String username) {
        AppUser user = getUser(username);
        checkManagerOrAdmin(user);

        Workspace workspace = new Workspace(
            request.name().trim(),
            request.description() != null ? request.description().trim() : null,
            user.getOrganization()
        );
        return workspaceRepository.save(workspace);
    }

    public Workspace updateWorkspace(Long id, UpdateWorkspaceRequest request, String username) {
        AppUser user = getUser(username);
        checkManagerOrAdmin(user);

        Workspace workspace = workspaceRepository.findByIdAndOrganization(id, user.getOrganization())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found"));

        if (request.name() != null && !request.name().isBlank()) {
            workspace.setName(request.name().trim());
        }
        if (request.description() != null) {
            workspace.setDescription(request.description().trim());
        }
        return workspaceRepository.save(workspace);
    }

    public void deleteWorkspace(Long id, String username) {
        AppUser user = getUser(username);
        checkManagerOrAdmin(user);

        Workspace workspace = workspaceRepository.findByIdAndOrganization(id, user.getOrganization())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found"));

        workspaceRepository.delete(workspace);
    }
}
