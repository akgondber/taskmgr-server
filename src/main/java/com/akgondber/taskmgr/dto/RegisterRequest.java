package com.akgondber.taskmgr.dto;

public record RegisterRequest(
    String username,
    String password,
    String organizationName,
    String inviteCode
) {}
