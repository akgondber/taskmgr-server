package com.akgondber.taskmgr.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateOrganizationRequest(
    @NotBlank(message = "Organization name cannot be empty")
    @Size(max = 100, message = "Organization name must not exceed 100 characters")
    String name
) {}
