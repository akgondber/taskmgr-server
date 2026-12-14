package com.akgondber.taskmgr.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Tag;
import com.akgondber.taskmgr.model.Task;
import com.akgondber.taskmgr.model.TaskPriority;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

public class TaskSpecifications {
    public static Specification<Task> withFilters(
        AppUser currentUser,
        Long boardId,
        String search,
        String status,
        String assignment,
        String priority,
        Long tagId
    ) {
        return (root, query, cb) -> {
            if (query != null) {
                query.distinct(true);
            }

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("organization"), currentUser.getOrganization()));

            if (boardId != null) {
                predicates.add(cb.equal(root.get("board").get("id"), boardId));
            }

            if (currentUser.getRole() == Role.EMPLOYEE) {
                var visibleJoin = root.join("visibleToUsers", JoinType.LEFT);
                Predicate isCreator = cb.equal(root.get("creator"), currentUser);
                Predicate isAssignee = cb.equal(root.get("assignee"), currentUser);
                Predicate isVisible = cb.equal(visibleJoin, currentUser);
                predicates.add(cb.or(isCreator, isAssignee, isVisible));
            }

            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + search.trim().toLowerCase() + "%"));
            }
            
            if (priority != null && !priority.isBlank() && !"ALL".equalsIgnoreCase(priority)) {
                predicates.add(cb.equal(root.get("priority"), TaskPriority.valueOf(priority.toUpperCase())));
            }

            if ("ACTIVE".equalsIgnoreCase(status)) {
                predicates.add(cb.isFalse(root.get("completed")));
            } else if ("COMPLETED".equalsIgnoreCase(status)) {
                predicates.add(cb.isTrue(root.get("completed")));
            }

            if ("MINE".equalsIgnoreCase(assignment)) {
                predicates.add(cb.equal(root.get("assignee"), currentUser));
            } else if ("UNASSIGNED".equalsIgnoreCase(assignment)) {
                predicates.add(cb.isNull(root.get("assignee")));
            }

            if (tagId != null) {
                Join<Task, Tag> tagJoin = root.join("tags", JoinType.INNER);
                predicates.add(cb.equal(tagJoin.get("id"), tagId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
