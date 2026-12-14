package com.akgondber.taskmgr.dto;

import com.akgondber.taskmgr.model.Tag;

public record TagResponse(
    Long id,
    String name,
    String color
) {
    public static TagResponse from(Tag tag) {
        return new TagResponse(tag.getId(), tag.getName(), tag.getColor());
    }
}
