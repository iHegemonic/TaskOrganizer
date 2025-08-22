package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.TagService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.TaskRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TaskResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TaskMapper {

    public Task toEntity(TaskRequestDTO dto, User user, Category category, List<Tag> tags) {
        if (dto == null) return null;

        List<Tag> safeTags = (tags != null) ? tags : new ArrayList<>();

        return Task.builder()
                .id(null)
                .title(dto.getTitle())
                .description(dto.getDescription())
                .deadline(dto.getDeadline())
                .priority(dto.getPriority())
                .status(dto.getStatus())
                .user(user)
                .category(category)
                .tags(safeTags)
                .build();
    }

    public void merge(Task target, TaskRequestDTO dto, Category category, List<Tag> tags) {
        if (target == null || dto == null) return;

        target.setTitle(dto.getTitle());
        target.setDescription(dto.getDescription());
        target.setDeadline(dto.getDeadline());
        target.setPriority(dto.getPriority());
        target.setStatus(dto.getStatus());
        target.setCategory(category);
        target.setTags((tags != null) ? tags : new ArrayList<>());
    }

    public TaskResponseDTO toDto(Task task) {
        if (task == null) return null;

        List<String> tagNames = new ArrayList<>();
        if (task.getTags() != null) {
            for (Tag t : task.getTags()) {
                if (t != null && t.getName() != null) {
                    tagNames.add(t.getName());
                }
            }
        }

        Long userId = (task.getUser() != null) ? task.getUser().getId() : null;
        Long categoryId = (task.getCategory() != null) ? task.getCategory().getId() : null;
        String categoryName = (task.getCategory() != null) ? task.getCategory().getName() : null;

        return TaskResponseDTO.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .deadline(task.getDeadline())
                .priority(task.getPriority())
                .status(task.getStatus())
                .userId(userId)
                .categoryId(categoryId)
                .categoryName(categoryName)
                .tags(tagNames)
                .build();
    }
}
