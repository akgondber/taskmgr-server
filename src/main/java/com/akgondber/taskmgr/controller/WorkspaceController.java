package com.akgondber.taskmgr.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.akgondber.taskmgr.dto.CreateWorkspaceRequest;
import com.akgondber.taskmgr.dto.UpdateWorkspaceRequest;
import com.akgondber.taskmgr.model.Workspace;
import com.akgondber.taskmgr.service.WorkspaceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping
    public List<Workspace> getAll(Authentication auth) {
        return workspaceService.getWorkspaces(auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Workspace create(@Valid @RequestBody CreateWorkspaceRequest request, Authentication auth) {
        return workspaceService.createWorkspace(request, auth.getName());
    }

    @PatchMapping("/{id}")
    public Workspace update(@PathVariable Long id, @Valid @RequestBody UpdateWorkspaceRequest request, Authentication auth) {
        return workspaceService.updateWorkspace(id, request, auth.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) {
        workspaceService.deleteWorkspace(id, auth.getName());
    }
}
