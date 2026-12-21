package com.akgondber.taskmgr.dto;

public record BoardEvent(
    String type,
    Long organizationId,
    Long boardId,
    Long taskId,
    Long actorUserId
) {}
