package com.akgondber.taskmgr.service;

import org.springframework.stereotype.Service;

import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Task;

@Service
public class PermissionsService {
    public boolean canViewTask(AppUser user, Task task) {
        if (!user.getOrganization().getId().equals(task.getOrganization().getId())) {
            return false;
        }
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.MANAGER) {
            return true;
        }
        return task.getCreator().getId().equals(user.getId())
            || (task.getAssignee() != null && task.getAssignee().getId().equals(user.getId()))
            || (task.getVisibleToUsers().stream().anyMatch(u -> u.getId().equals(user.getId())));
    }

    public boolean canManageTaskVisibility(AppUser user, Task task) {
        if (!user.getOrganization().getId().equals(task.getOrganization().getId())) {
            return false;
        }

        if (user.getRole() == Role.ADMIN) {
            return true;
        }
        return user.getRole() == Role.MANAGER && user.isCanManageEmployeeTasks();
    }
}
