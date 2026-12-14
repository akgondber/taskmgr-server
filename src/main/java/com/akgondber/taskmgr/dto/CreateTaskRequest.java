package com.akgondber.taskmgr.dto;

import java.time.Instant;

import com.akgondber.taskmgr.model.TaskPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(
    @NotBlank(message = "Title cannot be empty")
    @Size(max = 1000, message = "Title must not exceed 1000 characters")
    String title,
    
    @NotNull(message = "Board Id is required")
    Long boardId,

    Boolean assignToMe,
    Instant dueDate,
    TaskPriority priority
) {}
