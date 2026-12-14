package com.akgondber.taskmgr.dto;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import com.akgondber.taskmgr.model.Task;
import com.akgondber.taskmgr.model.TaskPriority;

public record TaskResponse(
    Long id,
    Long boardId,
    String title,
    String description,
    boolean completed,
    Instant dueDate,
    TaskPriority priority,
    UserShortDto creator,
    UserShortDto assignee,
    List<UserShortDto> visibleToUsers,
    List<SubtaskDto> subtasks,
    List<CommentDto> comments,
    List<TagResponse> tags
) {
    public record UserShortDto(Long id, String username) {}
    public record SubtaskDto(Long id, String title, boolean completed) {}
    public record CommentDto(Long id, String text, UserShortDto author, Instant createdAt) {}

    public static TaskResponse from(Task task) {
        return new TaskResponse(
            task.getId(),
            task.getBoardId(),
            task.getTitle(),
            task.getDescription(),
            task.isCompleted(),
            task.getDueDate(),
            task.getPriority(),
            new UserShortDto(task.getCreator().getId(), task.getCreator().getUsername()),
            task.getAssignee() != null
                ? new UserShortDto(task.getAssignee().getId(), task.getAssignee().getUsername())
                : null,
            task.getVisibleToUsers().stream()
                .map(u -> new UserShortDto(u.getId(), u.getUsername()))
                .toList(),
            task.getSubtasks() != null
                ? task.getSubtasks().stream()
                        .map(s -> new SubtaskDto(s.getId(), s.getTitle(), s.isCompleted()))
                        .toList()
                : List.of(),
            task.getComments() != null
                ? task.getComments().stream()
                    .map(c -> new CommentDto(
                        c.getId(),
                        c.getText(),
                        new UserShortDto(c.getAuthor().getId(), c.getAuthor().getUsername()),
                        c.getCreatedAt()
                    ))
                    .toList()
                : List.of(),
            task.getTags() != null
                ? task.getTags().stream()
                    .map(TagResponse::from)
                    .sorted(Comparator.comparing(TagResponse::name))
                    .toList()
                : List.of()
        );
    }
}
