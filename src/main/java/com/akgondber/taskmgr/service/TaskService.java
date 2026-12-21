package com.akgondber.taskmgr.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.akgondber.taskmgr.dto.BoardEvent;
import com.akgondber.taskmgr.dto.CreateTaskRequest;
import com.akgondber.taskmgr.dto.TaskResponse;
import com.akgondber.taskmgr.dto.UpdateTaskRequest;
import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Board;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Subtask;
import com.akgondber.taskmgr.model.Tag;
import com.akgondber.taskmgr.model.Task;
import com.akgondber.taskmgr.model.TaskComment;
import com.akgondber.taskmgr.model.TaskPriority;
import com.akgondber.taskmgr.repository.BoardRepository;
import com.akgondber.taskmgr.repository.SubtaskRepository;
import com.akgondber.taskmgr.repository.TaskRepository;
import com.akgondber.taskmgr.repository.TaskSpecifications;
import com.akgondber.taskmgr.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskService {
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final BoardRepository boardRepository;
    private final SubtaskRepository subtaskRepository;
    private final PermissionsService permissionsService;
    private final TagService tagService;
    private final ApplicationEventPublisher eventPublisher;

    private AppUser getUser(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public Page<TaskResponse> getTasks(String username, Long boardId, String search, String status, String assignment, String priority, Long tagId, Pageable pageable) {
        AppUser user = getUser(username);
        var spec = TaskSpecifications.withFilters(user, boardId, search, status, assignment, priority, tagId);
        return taskRepository.findAll(spec, pageable).map(TaskResponse::from);
    }

    public List<TaskResponse> getActiveTasksPool(String username, Long workspaceId, Long boardId) {
        AppUser user = getUser(username);
        List<Task> tasks;
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.MANAGER) {
            tasks = (boardId != null)
                ? taskRepository.findTop20ByOrganizationAndBoardWorkspace_IdAndBoardIdAndCompletedFalse(user.getOrganization(), workspaceId, boardId)
                : taskRepository.findTop20ByOrganizationAndBoardWorkspace_IdAndCompletedFalse(user.getOrganization(), workspaceId);
        } else {
            tasks = (boardId != null)
                ? taskRepository.findActivePoolForEmployeeByWorkspaceAndBoard(user.getOrganization(), workspaceId, boardId, user, PageRequest.of(0, 20))
                : taskRepository.findActivePoolForEmployeeByWorkspace(user.getOrganization(), workspaceId, user, PageRequest.of(0, 20));
        }
        return tasks.stream().map(TaskResponse::from).toList();
    }

    @Transactional
    public Task moveTaskToBoard(Long taskId, Long targetBoardId, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(taskId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        if (!permissionsService.canViewTask(user, task)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this task");
        }

        Board targetBoard = boardRepository.findByIdAndWorkspace_Organization(targetBoardId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Target board not found"));

        if (!task.getBoard().getWorkspaceId().equals(targetBoard.getWorkspaceId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cannot move task to a board in a different workspace"
            );
        }
        task.setBoard(targetBoard);
        return saveAndPublish(task, "TASK_MOVED", user);
    }

    @Transactional
    public Task createTask(CreateTaskRequest request, String username) {
        AppUser user = getUser(username);
        Board board = boardRepository.findByIdAndWorkspace_Organization(request.boardId(), user.getOrganization())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));
        
        List<Task> existingTasks = taskRepository.findAllByBoard_IdOrderByPositionAscIdDesc(board.getId());
        for (int i = 0; i < existingTasks.size(); i++) {
            existingTasks.get(i).setPosition(i + 1);
        }
        taskRepository.saveAll(existingTasks);
        Task task = new Task(request.title(), false, user.getOrganization(), board, user);
        if (Boolean.TRUE.equals(request.assignToMe())) {
            task.setAssignee(user);
        }
        if (request.dueDate() != null) {
            task.setDueDate(request.dueDate());
        }
        task.setPriority(request.priority() != null ? request.priority() : TaskPriority.MEDIUM);
        task.setPosition(0);
        return saveAndPublish(task, "TASK_CREATED", user);
    }

    @Transactional
    public Task updateTask(Long id, UpdateTaskRequest updatedData, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(id, user.getOrganization())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
        
        if (!permissionsService.canViewTask(user, task)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this task");
        }

        if (updatedData.title() != null && !updatedData.title().isBlank()) {
            task.setTitle(updatedData.title().trim());
        }
        if (updatedData.description() != null) {
            task.setDescription(updatedData.description());
        }
        if (Boolean.TRUE.equals(updatedData.clearDueDate())) {
            task.setDueDate(null);
        } else if (updatedData.dueDate() != null) {
            task.setDueDate(updatedData.dueDate());
        }
        if (updatedData.completed() != null) {
            task.setCompleted(updatedData.completed());
        }
        if (updatedData.priority() != null) {
            task.setPriority(updatedData.priority());
        }
        return saveAndPublish(task, "TASK_UPDATED", user);
    }

    @Transactional
    public void reorderBoardTasks(Long targetBoardId, List<Long> orderedTaskIds, String username) {
        AppUser user = getUser(username);
        Board targetBoard = boardRepository.findByIdAndWorkspace_Organization(targetBoardId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board not found"));

        List<Task> orgTasks = taskRepository.findAllById(orderedTaskIds);
        
        for (int i = 0; i < orderedTaskIds.size(); i++) {
            Long taskId = orderedTaskIds.get(i);
            int newPos = i;
            orgTasks.stream()
                    .filter(t -> t.getId().equals(taskId) && t.getOrganization().getId().equals(user.getOrganization().getId()))
                    .findFirst()
                    .ifPresent(task -> {
                        task.setBoard(targetBoard);
                        task.setPosition(newPos);
                    });
        }

        taskRepository.saveAll(orgTasks);
        publishTaskEvent("TASKS_REORDERED", user, targetBoard.getId(), null);
    }

    @Transactional
    public Task assignMe(Long id, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(id, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
        
        if (!permissionsService.canViewTask(user, task)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission to claim this task");
        }

        task.setAssignee(user);
        return saveAndPublish(task, "TASK_UPDATED", user);
    }

    @Transactional
    public Task updateVisibility(Long id, List<Long> userIds, String username) {
        AppUser currentUser = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(id, currentUser.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
        
        if (!permissionsService.canManageTaskVisibility(currentUser, task)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Insufficient permissions to manage task visibility");
        }

        Set<AppUser> allowedUsers = userRepository.findAllById(userIds).stream()
                    .filter(u -> u.getOrganization().getId().equals(currentUser.getOrganization().getId()))
                    .collect(Collectors.toSet());

        task.setVisibleToUsers(new HashSet<>(allowedUsers));
        return saveAndPublish(task, "TASK_UPDATED", currentUser);
    }

    @Transactional
    public void deleteTask(Long id, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(id, user.getOrganization())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        if (!permissionsService.canViewTask(user, task)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have permission to delete this task");
        }
        Long boardId = task.getBoardId();
        Long taskid = task.getId();
        taskRepository.delete(task);
        publishTaskEvent("TASK_DELETED", user, boardId, taskid);
    }

    @Transactional
    public Task unassignTask(Long id, String username) {
        AppUser currentUser = getUser(username);

        if (currentUser.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only administrators can unassign tasks");
        }

        Task task = taskRepository.findByIdAndOrganization(id, currentUser.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        task.setAssignee(null);
        return saveAndPublish(task, "TASK_UPDATED", currentUser);
    }

    @Transactional
    public Task addSubtask(Long taskId, String title, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(taskId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        if (!permissionsService.canViewTask(user, task)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        Subtask subtask = new Subtask(title.trim(), task);
        task.getSubtasks().add(subtask);
        return saveAndPublish(task, "TASK_UPDATED", user);
    }

    @Transactional
    public Task toggleSubtask(Long taskId, Long subtaskId, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(taskId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        Subtask subtask = subtaskRepository.findByIdAndTaskId(subtaskId, taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subtask not found"));

        subtask.setCompleted(!subtask.isCompleted());
        return saveAndPublish(task, "TASK_UPDATED", user);
    }

    @Transactional
    public Task deleteSubtask(Long taskId, Long subtaskId, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(taskId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        task.getSubtasks().removeIf(s -> s.getId().equals(subtaskId));
        return taskRepository.save(task);
    }

    @Transactional
    public Task assignUser(Long taskId, Long targetUserId, String username) {
        AppUser currentUser = getUser(username);
        if (currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.MANAGER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins and managers can assign tasks to other users");
        }

        Task task = taskRepository.findByIdAndOrganization(taskId, currentUser.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        if (targetUserId == null) {
            task.setAssignee(null);
            return taskRepository.save(task);
        }

        AppUser targetUser = userRepository.findById(targetUserId)
                .filter(u -> u.getOrganization().getId().equals(currentUser.getOrganization().getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found in organization"));

        task.setAssignee(targetUser);
        return saveAndPublish(task, "TASK_UPDATED", currentUser);
    }

    public Task addComment(Long taskId, String text, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(taskId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        if (!permissionsService.canViewTask(user, task)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        TaskComment comment = new TaskComment(text.trim(), user, task);
        task.getComments().add(comment);
        return saveAndPublish(task, "TASK_UPDATED", user);
    }

    @Transactional
    public Task deleteComment(Long taskId, Long commentId, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(taskId, user.getOrganization())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        TaskComment comment = task.getComments().stream()
                .filter(c -> c.getId().equals(commentId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));

        if (user.getRole() != Role.ADMIN && !comment.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can delete only your own comments");
        }

        task.getComments().remove(comment);
        return saveAndPublish(task, "TASK_UPDATED", user);
    }

    @Transactional
    public Task updateTaskTags(Long taskId, List<String> tagNames, String username) {
        AppUser user = getUser(username);
        Task task = taskRepository.findByIdAndOrganization(taskId, user.getOrganization())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        boolean canEdit = user.getRole() == Role.ADMIN
            || user.getRole() == Role.MANAGER
            || task.getCreator().getId().equals(user.getId())
            || (task.getAssignee() != null && task.getAssignee().getId().equals(user.getId()));

        if (!canEdit) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to edit tags on this task");
        }

        Set<Tag> resolvedTags = tagService.resolveOrCreateTags(user.getOrganization(), tagNames);
        task.setTags(resolvedTags);
        return saveAndPublish(task, "TASK_UPDATED", user);
    }

    private void publishTaskEvent(String type, AppUser actor, Long boardId, Long taskId) {
        if (actor.getOrganization() == null) return;
        eventPublisher.publishEvent(new BoardEvent(
            type,
            actor.getOrganization().getId(),
            boardId,
            taskId,
            actor.getId()
        ));
    }

    private Task saveAndPublish(Task task, String eventType, AppUser actor) {
        Task saved = taskRepository.save(task);
        publishTaskEvent(eventType, actor, saved.getBoardId(), saved.getId());
        return saved;
    }
}
