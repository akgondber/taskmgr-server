package com.akgondber.taskmgr.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTaskTagsRequest(
    @NotNull
    @Size(max = 15, message = "Maximum 15 tags per task")
    List<String> tagNames
) {}
