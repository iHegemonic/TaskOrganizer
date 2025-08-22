package com.TaskOrganizer.TaskOrganizer.controller;

import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.TagService;
import com.TaskOrganizer.TaskOrganizer.Service.TaskService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.TaskRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TaskResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.mapper.TaskMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    @Autowired
    private TaskService taskService;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private TagService tagService;

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private AuthorizationService authorizationService;


    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<TaskResponseDTO> createTask(
            @Valid @RequestBody TaskRequestDTO dto,
            Authentication auth
    ) {
        log.info("Request to create task: {}", dto.getTitle());

        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);
        User owner;
        if (isAdmin && dto.getUserId() != null) {
            owner = userService.getUserById(dto.getUserId());
        } else {
            owner = currentUser;
        }

        Category category = null;
        if (dto.getCategoryId() != null) {
            category = categoryService.getCategoryById(dto.getCategoryId());
        }

        List<Tag> tags = resolveTagsForOwner(dto.getTagNames(), owner);

        Task entity = taskMapper.toEntity(dto, owner, category, tags);

        Task created = taskService.createTask(entity);
        log.info("Task created with ID: {}", created.getId());

        TaskResponseDTO response = taskMapper.toDto(created);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<TaskResponseDTO>> getAllTasks() {
        log.info("Request to list all tasks");

        List<Task> entities = taskService.getAllTasks();
        List<TaskResponseDTO> tasks = new ArrayList<>();
        for (Task t : entities) {
            tasks.add(taskMapper.toDto(t));
        }

        log.info("Returning {} tasks", tasks.size());
        return ResponseEntity.ok(tasks);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<TaskResponseDTO> getTaskById(
            @PathVariable Long id,
            Authentication auth
    ) {
        log.info("Request to get task by ID: {}", id);

        Task task = taskService.getTaskById(id);
        authorizationService.checkAccessToTask(task, auth);

        return ResponseEntity.ok(taskMapper.toDto(task));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<TaskResponseDTO>> getTasksByUser(@PathVariable Long userId) {
        log.info("Fetching tasks for user ID: {}", userId);

        User user = userService.getUserById(userId);
        List<Task> entities = taskService.getTasksByUser(user);

        List<TaskResponseDTO> tasks = new ArrayList<>();
        for (Task t : entities) {
            tasks.add(taskMapper.toDto(t));
        }

        log.info("Found {} tasks for user ID: {}", tasks.size(), userId);
        return ResponseEntity.ok(tasks);
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<TaskResponseDTO>> getTasksByCategory(@PathVariable Long categoryId) {
        log.info("Fetching tasks for category ID: {}", categoryId);

        Category category = categoryService.getCategoryById(categoryId);
        List<Task> entities = taskService.getTasksByCategory(category);

        List<TaskResponseDTO> tasks = new ArrayList<>();
        for (Task t : entities) {
            tasks.add(taskMapper.toDto(t));
        }

        log.info("Found {} tasks for category ID: {}", tasks.size(), categoryId);
        return ResponseEntity.ok(tasks);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<TaskResponseDTO> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody TaskRequestDTO dto,
            Authentication auth
    ) {
        log.info("Request to update task ID: {}", id);

        Task existing = taskService.getTaskById(id);
        authorizationService.checkAccessToTask(existing, auth);

        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);
        User owner;
        if (isAdmin && dto.getUserId() != null) {
            owner = userService.getUserById(dto.getUserId());
        } else {
            owner = existing.getUser() != null ? existing.getUser() : currentUser;
        }

        Category category = null;
        if (dto.getCategoryId() != null) {
            category = categoryService.getCategoryById(dto.getCategoryId());
        }

        List<Tag> tags = resolveTagsForOwner(dto.getTagNames(), owner);

        Task patch = taskMapper.toEntity(dto, owner, category, tags);

        Task updated = taskService.updateTask(id, patch);
        log.info("Task updated ID: {}", id);

        TaskResponseDTO response = taskMapper.toDto(updated);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            Authentication auth
    ) {
        log.info("Request to delete task ID: {}", id);

        Task task = taskService.getTaskById(id);
        authorizationService.checkAccessToTask(task, auth);

        taskService.deleteTask(id);
        log.info("Task ID {} deleted", id);

        return ResponseEntity.noContent().build();
    }

    private boolean hasAdminRole(Authentication authentication) {
        if (authentication == null) return false;
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        if (authorities == null) return false;
        for (GrantedAuthority a : authorities) {
            if ("ROLE_ADMIN".equals(a.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    private List<Tag> resolveTagsForOwner(List<String> names, User owner) {
        List<Tag> tags = new ArrayList<>();
        if (names == null) return tags;

        for (String n : names) {
            if (n == null) continue;
            String trimmed = n.trim();
            if (trimmed.isEmpty()) continue;

            Tag tag = tagService.findOrCreateForUser(trimmed, owner);
            tags.add(tag);
        }
        return tags;
    }
}
