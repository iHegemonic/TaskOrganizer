package com.TaskOrganizer.TaskOrganizer.mapper;


import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;

import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public Category toEntity(CategoryRequestDTO dto) {
        Category category = new Category();
        category.setName(dto.getName());
        category.setDescription(dto.getDescription());
        return category;
    }

    public Category toEntity(CategoryRequestDTO dto, User owner) {
        Category category = toEntity(dto);
        category.setUser(owner);
        return category;
    }

    public void updateEntity(CategoryRequestDTO dto, Category target) {
        target.setName(dto.getName());
        target.setDescription(dto.getDescription());

    }

    public CategoryResponseDTO toDto(Category category) {
        return CategoryResponseDTO.builder()
                .id(category.getId())
                .name(category.getName())
                .userId(category.getUser() != null ? category.getUser().getId() : null)
                .build();
    }
}
