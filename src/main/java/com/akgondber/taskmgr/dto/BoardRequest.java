package com.akgondber.taskmgr.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BoardRequest(
    @NotBlank(message = "Board name is required")
    @Size(max = 120, message = "Board name must not exceed 120 characters")
    String name,

    @Size(max = 500, message = "Description must not exceed 500 characters")
    String description,

    Long workspaceId
) {}
