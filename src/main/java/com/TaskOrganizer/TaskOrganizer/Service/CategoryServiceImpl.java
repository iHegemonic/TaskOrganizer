package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.mapper.CategoryMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.repository.CategoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service

public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private UserService userService;

    @Override
    public Category createCategory(Category category) {
        log.info("Creating category name={} for userId={}",
                category.getName(),
                category.getUser() != null ? category.getUser().getId() : "unknown");
        Category saved = categoryRepository.save(category);
        log.debug("Category persisted id={}", saved.getId());
        return saved;
    }

    @Override
    public CategoryResponseDTO createCategory(CategoryRequestDTO dto) {
        log.info("Creating category from DTO name={}", dto.getName());

        Category category = categoryMapper.toEntity(dto);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User currentUser = userService.getUserByUsername(username);
        category.setUser(currentUser);

        Category saved = categoryRepository.save(category);
        log.info("Category created id={} for userId={}", saved.getId(), currentUser.getId());
        return categoryMapper.toDto(saved);
    }

    @Override
    public Category getCategoryById(Long id) {
        log.info("Fetching category id={}", id);
        return categoryRepository.findById(id).map(c -> {
            log.debug("Category found id={}", id);
            return c;
        }).orElseThrow(() -> {
            log.warn("Category not found id={}", id);
            return new NotFoundException("Category not found with ID: " + id);
        });
    }

    @Override
    public List<Category> getAllForUser(User user, boolean isAdmin) {
        log.info("Fetching categories for user={} (admin={})", user.getUsername(), isAdmin);
        List<Category> result = isAdmin ? categoryRepository.findAll()
                : categoryRepository.findByUser(user);
        log.debug("Found {} categories for user={} (admin={})", result.size(), user.getUsername(), isAdmin);
        return result;
    }

    @Override
    public List<Category> getCategoriesByUser(User user) {
        log.info("Fetching categories for user={}", user.getUsername());
        List<Category> result = categoryRepository.findByUser(user);
        log.debug("Found {} categories for user={}", result.size(), user.getUsername());
        return result;
    }

    @Override
    public List<Category> getAllCategories() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User currentUser = userService.getUserByUsername(username);

        log.info("Fetching all categories for current user username={}", username);
        List<Category> result = categoryRepository.findByUser(currentUser);
        log.debug("Found {} categories for current user username={}", result.size(), username);
        return result;
    }

    @Override
    public Category updateCategory(Long id, String newName) {
        log.info("Updating category id={} newName={}", id, newName);
        Category category = getCategoryById(id);
        category.setName(newName);
        Category saved = categoryRepository.save(category);
        log.info("Category updated id={}", id);
        return saved;
    }

    @Override
    public void deleteCategory(Long id) {
        log.info("Deleting category id={}", id);
        if (!categoryRepository.existsById(id)) {
            log.warn("Category not found for delete id={}", id);
            throw new NotFoundException("Category not found with ID " + id);
        }
        categoryRepository.deleteById(id);
        log.info("Category deleted id={}", id);
    }
}
