package com.TaskOrganizer.TaskOrganizer.controller.ui;



import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.TagService;
import com.TaskOrganizer.TaskOrganizer.Service.TaskService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.TaskRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TaskResponseDTO;
import com.TaskOrganizer.TaskOrganizer.mapper.TaskMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
@RequestMapping("/ui/tasks")
public class TaskPageController {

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

    @GetMapping
    public String list(@RequestParam(name = "q", required = false) String q, Model model, Authentication auth) {

        var user = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);

        var tasksEntities = taskService.searchTask(q, isAdmin, user);

        var tasks = new ArrayList<TaskResponseDTO>();
        for (Task t : tasksEntities) {
            tasks.add(taskMapper.toDto(t));
        }

        model.addAttribute("tasks", tasks);
        model.addAttribute("q", q == null ? "" : q.trim());
        model.addAttribute("isFiltered", q != null && !q.trim().isEmpty());
        model.addAttribute("pageTitle", "Tasks");
        return "tasks/index";
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/new")
    public String createForm(Model model, Authentication auth) {
        if (!model.containsAttribute("task")) {
            model.addAttribute("task", new TaskRequestDTO());
        }

        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);
        List<Category> categories = isAdmin
                ? categoryService.getAllCategories()
                : categoryService.getCategoriesByUser(currentUser);
        model.addAttribute("categories", categories);
        model.addAttribute("pageTitle", "Create Task");
        return "tasks/form";
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping
    public String createTask(
            @Valid @ModelAttribute("task") TaskRequestDTO dto,
            BindingResult binding,
            Authentication auth,
            Model model,
            RedirectAttributes ra
    ) {

        mergeCsvIntoDto(dto.getNewTagNames(), dto);

        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);
        User owner = (isAdmin && dto.getUserId() != null)
                ? userService.getUserById(dto.getUserId())
                : currentUser;

        Category category = (dto.getCategoryId() != null)
                ? categoryService.getCategoryById(dto.getCategoryId())
                : null;

        List<Tag> tags = resolveTagsForOwner(dto.getTagNames(), owner);

        if (binding.hasErrors()) {
            List<Category> categories = isAdmin
                    ? categoryService.getAllCategories()
                    : categoryService.getCategoriesByUser(currentUser);
            model.addAttribute("categories", categories);
            model.addAttribute("pageTitle", "Create Task");
            return "tasks/form";
        }

        Task entity = taskMapper.toEntity(dto, owner, category, tags);
        Task created = taskService.createTask(entity);

        ra.addFlashAttribute("successMessage", "Task #" + created.getId() + " created");
        return "redirect:/ui/tasks";
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/{id}")
    public String show(@PathVariable Long id, Authentication auth, Model model) {
        Task task = taskService.getTaskById(id);
        authorizationService.checkAccessToTask(task, auth);

        model.addAttribute("task", taskMapper.toDto(task));
        model.addAttribute("pageTitle", "Task #" + task.getId());
        return "tasks/show";
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Authentication auth, Model model) {
        Task existing = taskService.getTaskById(id);
        authorizationService.checkAccessToTask(existing, auth);

        TaskRequestDTO dto = TaskRequestDTO.builder()
                .title(existing.getTitle())
                .description(existing.getDescription())
                .deadline(existing.getDeadline())
                .priority(existing.getPriority())
                .status(existing.getStatus())
                .categoryId(existing.getCategory() != null ? existing.getCategory().getId() : null)
                .tagNames(extractTagNames(existing.getTags()))
                .build();

        model.addAttribute("task", dto);
        model.addAttribute("taskId", id);

        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);
        List<Category> categories = isAdmin
                ? categoryService.getAllCategories()
                : categoryService.getCategoriesByUser(currentUser);
        model.addAttribute("categories", categories);

        model.addAttribute("pageTitle", "Edit Task");
        return "tasks/form";
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping("/{id}")
    public String updateTask(
            @PathVariable Long id,
            @Valid @ModelAttribute("task") TaskRequestDTO dto,
            BindingResult binding,
            Authentication auth,
            Model model,
            RedirectAttributes ra
    ) {

        mergeCsvIntoDto(dto.getNewTagNames(), dto);
        Task existing = taskService.getTaskById(id);
        authorizationService.checkAccessToTask(existing, auth);

        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);
        User owner = (isAdmin && dto.getUserId() != null)
                ? userService.getUserById(dto.getUserId())
                : (existing.getUser() != null ? existing.getUser() : currentUser);

        Category category = (dto.getCategoryId() != null)
                ? categoryService.getCategoryById(dto.getCategoryId())
                : null;

        List<Tag> tags = resolveTagsForOwner(dto.getTagNames(), owner);

        if (binding.hasErrors()) {
            List<Category> categories = isAdmin
                    ? categoryService.getAllCategories()
                    : categoryService.getCategoriesByUser(currentUser);
            model.addAttribute("categories", categories);
            model.addAttribute("taskId", id);
            model.addAttribute("pageTitle", "Edit Task");
            return "tasks/form";
        }

        Task patch = taskMapper.toEntity(dto, owner, category, tags);
        Task updated = taskService.updateTask(id, patch);

        ra.addFlashAttribute("successMessage", "Task #" + updated.getId() + " updated");
        return "redirect:/ui/tasks";
    }

    private void mergeCsvIntoDto(String csv, TaskRequestDTO dto) {
        if (csv == null || csv.isBlank()) return;
        List<String> extra = java.util.Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        if (dto.getTagNames() == null) {
            dto.setTagNames(new java.util.ArrayList<>(extra));
        } else {
            dto.getTagNames().addAll(extra);
            dto.setTagNames(dto.getTagNames().stream().distinct().toList());
        }
    }

    @ModelAttribute("availableTags")
    public List<Tag> availableTags(Authentication auth) {
        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);
        return tagService.getAllForUser(currentUser, isAdmin);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping("/{id}/delete")
    public String deleteTask(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Task task = taskService.getTaskById(id);
        authorizationService.checkAccessToTask(task, auth);
        taskService.deleteTask(id);
        ra.addFlashAttribute("successMessage", "Task deleted");
        return "redirect:/ui/tasks";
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

    private List<String> extractTagNames(List<Tag> tagEntities) {
        List<String> names = new ArrayList<>();
        if (tagEntities == null) return names;
        for (Tag t : tagEntities) {
            if (t != null && t.getName() != null) {
                names.add(t.getName());
            }
        }
        return names;
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    @PostMapping("/tags/delete/{tagId}")
    public String deleteTag(
            @PathVariable Long tagId,
            @RequestParam(value = "taskId", required = false) Long taskId,
            Authentication auth,
            RedirectAttributes ra
    ) {
        User currentUser = userService.getUserByUsername(auth.getName());
        boolean isAdmin = hasAdminRole(auth);

        try {
            tagService.deleteOwnedTag(tagId, currentUser, isAdmin);
            ra.addFlashAttribute("successMessage", "Tag deleted");
        } catch (org.springframework.security.access.AccessDeniedException ex) {
            ra.addFlashAttribute("errorMessage", "You are not allowed to delete this tag.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", "Could not delete tag: " + ex.getMessage());
        }

        if (taskId != null) {
            return "redirect:/ui/tasks/" + taskId + "/edit";
        }


        return "redirect:/ui/tasks/new";
    }


    @PostMapping("/ui/tasks/tags/delete/{tagId}")
    public String deleteTagFromTask(@PathVariable Long tagId,
                                    @RequestParam Long taskId,
                                    Authentication auth,
                                    RedirectAttributes ra) {
        Task task = taskService.getTaskById(taskId);
        authorizationService.checkAccessToTask(task, auth);

        tagService.deleteOwnedTag(tagId, userService.getUserByUsername(auth.getName()), hasAdminRole(auth));
        ra.addFlashAttribute("successMessage", "Tag deleted successfully");
        return "redirect:/ui/tasks/" + taskId + "/edit";
    }

}

