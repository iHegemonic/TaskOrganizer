package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;

import java.util.List;

public interface CategoryService {
    CategoryResponseDTO createCategory(CategoryRequestDTO dto);
    Category createCategory(Category category);
    Category getCategoryById(Long id);
    List<Category> getCategoriesByUser(User user);
    List<Category> getAllCategories();
    Category updateCategory(Long id, String newName);
    List<Category> getAllForUser(User user, boolean isAdmin);
    void deleteCategory(Long id);
}
