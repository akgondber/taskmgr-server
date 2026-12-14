package com.akgondber.taskmgr.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.akgondber.taskmgr.dto.CreateTaskRequest;
import com.akgondber.taskmgr.dto.TaskResponse;
import com.akgondber.taskmgr.dto.UpdateTaskRequest;
import com.akgondber.taskmgr.dto.UpdateTaskTagsRequest;
import com.akgondber.taskmgr.service.TaskService;

import jakarta.validation.Valid;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final TaskService taskService;

    @Autowired
    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public Page<TaskResponse> getTasks(
        Principal principal,
        @RequestParam(required = false) Long boardId,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "ALL") String status,
        @RequestParam(defaultValue = "ALL") String assignment,
        @RequestParam(defaultValue = "ALL") String priority,
        @RequestParam(required = false) Long tagId,
        @PageableDefault(size = 200, sort = "position", direction = Sort.Direction.DESC) Pageable pageable) {
        return taskService.getTasks(principal.getName(), boardId, search, status, assignment, priority, tagId, pageable)
                    .map(TaskResponse::from);
    }

    @PostMapping
    public TaskResponse addTask(@RequestBody CreateTaskRequest request, Principal principal) {
        return TaskResponse.from(taskService.createTask(request, principal.getName()));
    }

    @GetMapping("/active-pool")
    public List<TaskResponse> getActivePool(
        Principal principal,
        @RequestParam Long workspaceId,
        @RequestParam(required = false) Long boardId) {
        return taskService.getActiveTasksPool(principal.getName(), workspaceId, boardId).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @PatchMapping("/{id}")
    public TaskResponse patchTask(@PathVariable Long id, @RequestBody UpdateTaskRequest request, Principal principal) {
        return TaskResponse.from(taskService.updateTask(id, request, principal.getName()));
    }

    @PostMapping("/{id}/assign-me")
    public TaskResponse assignMe(@PathVariable Long id, Principal principal) {
        return TaskResponse.from(taskService.assignMe(id, principal.getName()));
    }

    @PutMapping("/{id}/visibility")
    public TaskResponse updateVisibility(@PathVariable Long id, @RequestBody List<Long> userIds, Principal principal) {
        return TaskResponse.from(taskService.updateVisibility(id, userIds, principal.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long id, Principal principal) {
        taskService.deleteTask(id, principal.getName());
    }

    @PutMapping("/{id}/assignee")
    public TaskResponse assignUser(
            @PathVariable Long id,
            @RequestBody Map<String, Long> payload,
            Principal principal) {
        Long userId = payload.get("userId");
        return TaskResponse.from(taskService.assignUser(id, userId, principal.getName()));
    }

    @DeleteMapping("/{id}/assignee")
    public TaskResponse unassignTask(@PathVariable Long id, Principal principal) {
        return TaskResponse.from(taskService.unassignTask(id, principal.getName()));
    }

    @PatchMapping("/{id}/move")
    public TaskResponse moveTask(@PathVariable Long id, @RequestBody Map<String, Long> payload, Authentication authentication) {
        Long targetBoardId = payload.get("boardId");
        if (targetBoardId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "boardId is required");
        }
        return TaskResponse.from(taskService.moveTaskToBoard(id, targetBoardId, authentication.getName()));
    }

    @PutMapping("/board/{boardId}/reorder")
    public ResponseEntity<Void> reorderTasks(
        @PathVariable Long boardId,
        @RequestBody List<Long> orderedTaskIds,
        Authentication authentication
    ) {
        taskService.reorderBoardTasks(boardId, orderedTaskIds, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/subtasks")
    public TaskResponse addSubtask(@PathVariable Long id, @RequestBody Map<String, String> payload, Principal principal) {
        String title = payload.get("title");
        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subtask title is required");
        }
        return TaskResponse.from(taskService.addSubtask(id, title, principal.getName()));
    }

    @PatchMapping("/{id}/subtasks/{subtaskId}/toggle")
    public TaskResponse toggleSubtask(@PathVariable Long id, @PathVariable Long subtaskId, Principal principal) {
        return TaskResponse.from(taskService.toggleSubtask(id, subtaskId, principal.getName()));
    }

    @DeleteMapping("/{id}/subtasks/{subtaskId}")
    public TaskResponse deleteSubtask(@PathVariable Long id, @PathVariable Long subtaskId, Principal principal) {
        return TaskResponse.from(taskService.deleteSubtask(id, subtaskId, principal.getName()));
    }

    @PostMapping("/{id}/comments")
    public TaskResponse addComment(@PathVariable Long id, @RequestBody Map<String, String> payload, Principal principal) {
        String text = payload.get("text");
        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment text is required");
        }
        return TaskResponse.from(taskService.addComment(id, text, principal.getName()));
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    public TaskResponse deleteComment(@PathVariable Long id, @PathVariable Long commentId, Principal principal) {
        return TaskResponse.from(taskService.deleteComment(id, commentId, principal.getName()));
    }

    @PutMapping("/{id}/tags")
    public TaskResponse updateTags(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskTagsRequest request,
            Authentication auth
    ) {
        return TaskResponse.from(taskService.updateTaskTags(id, request.tagNames(), auth.getName()));
}
}
