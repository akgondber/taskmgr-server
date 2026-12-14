package com.akgondber.taskmgr.dto;

import com.akgondber.taskmgr.model.Role;

public record UpdatePermissionsRequest(
    Role role,
    boolean canManageEmployeeTasks
) {}
