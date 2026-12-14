package com.akgondber.taskmgr.dto;

import java.time.Instant;

import com.akgondber.taskmgr.model.TaskPriority;

import jakarta.validation.constraints.Size;

public record UpdateTaskRequest(
    @Size(max = 1000, message = "Title must not exceed 1000 characters")
    String title,

    String description,
    Boolean completed,
    Instant dueDate,
    Boolean clearDueDate,
    TaskPriority priority
) {}
