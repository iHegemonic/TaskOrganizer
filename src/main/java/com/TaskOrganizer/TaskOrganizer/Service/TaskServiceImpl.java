package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.repository.TaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class TaskServiceImpl implements TaskService {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Override
    @Transactional
    public Task createTask(Task task) {
        log.info("Creating task title={} userId={}",
                task != null ? task.getTitle() : null,
                task != null && task.getUser() != null ? task.getUser().getId() : null);

        if (task == null) {
            log.warn("Rejecting task creation: task is null");
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (task.getDeadline() != null && task.getDeadline().isBefore(LocalDate.now())) {
            log.warn("Rejecting task creation: past deadline={}", task.getDeadline());
            throw new IllegalArgumentException("Deadline cannot be in the past");
        }

        Task saved = taskRepository.save(task);
        log.info("Task created id={}", saved.getId());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Task getTaskById(Long id) {
        log.info("Fetching task id={}", id);
        return taskRepository.findById(id)
                .map(t -> {
                    log.debug("Task found id={} title={}", t.getId(), t.getTitle());
                    return t;
                })
                .orElseThrow(() -> {
                    log.warn("Task not found id={}", id);
                    return new NotFoundException("Task with ID: " + id + ", not found");
                });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> getTasksByUser(User user) {
        if (user == null) {
            log.warn("getTasksByUser called with null user");
            throw new IllegalArgumentException("User is required");
        }
        log.info("Fetching tasks for userId={}", user.getId());
        List<Task> list = taskRepository.findByUser(user);
        log.debug("Fetched {} tasks for userId={}", list.size(), user.getId());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> getTasksByCategory(Category category) {
        if (category == null) {
            log.warn("getTasksByCategory called with null category");
            throw new IllegalArgumentException("Category is required");
        }
        log.info("Fetching tasks for categoryId={}", category.getId());
        List<Task> list = taskRepository.findByCategory(category);
        log.debug("Fetched {} tasks for categoryId={}", list.size(), category.getId());
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> getAllTasks() {
        log.info("Fetching all tasks");
        List<Task> list = taskRepository.findAll();
        log.debug("Fetched all tasks count={}", list.size());
        return list;
    }

    @Override
    @Transactional
    public Task updateTask(Long id, Task patch) {
        log.info("Updating task id={}", id);
        Task existing = getTaskById(id);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        log.debug("Update requester userId={} isAdmin={}", currentUser.getId(), isAdmin);

        if (!isAdmin && (existing.getUser() == null || !existing.getUser().getId().equals(currentUser.getId()))) {
            log.warn("Access denied updating task id={} requesterId={} ownerId={}",
                    id, currentUser.getId(), existing.getUser() != null ? existing.getUser().getId() : null);
            throw new org.springframework.security.access.AccessDeniedException("You cannot update someone else’s task");
        }

        if (patch.getDeadline() != null && patch.getDeadline().isBefore(LocalDate.now())) {
            log.warn("Rejecting task update id={} with past deadline={}", id, patch.getDeadline());
            throw new IllegalArgumentException("Deadline cannot be in the past");
        }

        existing.setTitle(patch.getTitle());
        existing.setDescription(patch.getDescription());
        existing.setDeadline(patch.getDeadline());
        existing.setPriority(patch.getPriority());
        existing.setStatus(patch.getStatus());

        if (isAdmin && patch.getUser() != null && patch.getUser().getId() != null) {
            User newOwner = userService.getUserById(patch.getUser().getId());
            existing.setUser(newOwner);
            log.debug("Admin reassigned task id={} to userId={}", id, newOwner.getId());
        } else {
            existing.setUser(currentUser);
        }

        if (patch.getCategory() == null) {
            existing.setCategory(null);
        } else if (patch.getCategory().getId() != null) {
            existing.setCategory(categoryService.getCategoryById(patch.getCategory().getId()));
        }

        if (patch.getTags() != null) {
            existing.setTags(new ArrayList<>(patch.getTags()));
            log.debug("Updated tags for task id={} tagCount={}", id, existing.getTags().size());
        }

        Task saved = taskRepository.save(existing);
        log.info("Task updated id={}", id);
        return saved;
    }

    @Override
    @Transactional
    public void deleteTask(Long id) {
        log.info("Deleting task id={}", id);
        Task existing = getTaskById(id);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        log.debug("Delete requester userId={} isAdmin={}", currentUser.getId(), isAdmin);

        if (!isAdmin && (existing.getUser() == null || !existing.getUser().getId().equals(currentUser.getId()))) {
            log.warn("Access denied deleting task id={} requesterId={} ownerId={}",
                    id, currentUser.getId(), existing.getUser() != null ? existing.getUser().getId() : null);
            throw new org.springframework.security.access.AccessDeniedException("You cannot delete someone else’s task");
        }

        taskRepository.deleteById(id);
        log.info("Task deleted id={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Task> searchTask(String q, boolean isAdmin, User currentUser) {
        String query = (q == null) ? "" : q.trim();
        log.info("Searching tasks query='{}' isAdmin={} currentUserId={}",
                query, isAdmin, currentUser != null ? currentUser.getId() : null);

        List<Task> result;
        if (query.isEmpty()) {
            result = isAdmin ? getAllTasks() : getTasksByUser(currentUser);
        } else if (isAdmin) {
            result = taskRepository.findByTitleContainingIgnoreCase(query);
        } else {
            result = taskRepository.findByUserAndTitleContainingIgnoreCase(currentUser, query);
        }

        log.debug("Search result count={} for query='{}'", result.size(), query);
        return result;
    }
}
