package com.TaskOrganizer.TaskOrganizer.controller;

import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.mapper.CategoryMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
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
@RequestMapping("/api/categories")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private AuthorizationService authorizationService;

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<CategoryResponseDTO> createCategory(
            @Valid @RequestBody CategoryRequestDTO dto,
            Authentication auth
    ) {
        log.info("Request to create category: {}", dto.getName());

        String username = auth.getName();
        User owner = userService.getUserByUsername(username);

        Category category = categoryMapper.toEntity(dto, owner);

        Category created = categoryService.createCategory(category);
        log.info("Category created with ID: {}", created.getId());

        CategoryResponseDTO response = categoryMapper.toDto(created);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/all")
    public ResponseEntity<List<CategoryResponseDTO>> getAllCategories() {
        log.info("Request to list all categories");

        List<Category> entities = categoryService.getAllCategories();
        List<CategoryResponseDTO> categories = new ArrayList<>();
        for (Category c : entities) {
            categories.add(categoryMapper.toDto(c));
        }

        log.info("Returning {} categories", categories.size());
        return ResponseEntity.ok(categories);
    }

    @GetMapping("/user/{id}")
    public ResponseEntity<List<CategoryResponseDTO>> getCategoriesByUser(@PathVariable Long id) {
        log.info("Request to fetch categories for user ID: {}", id);

        User user = userService.getUserById(id);

        List<Category> entities = categoryService.getCategoriesByUser(user);
        List<CategoryResponseDTO> categories = new ArrayList<>();
        for (Category c : entities) {
            categories.add(categoryMapper.toDto(c));
        }

        log.info("Found {} categories for user ID {}", categories.size(), id);
        return ResponseEntity.ok(categories);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponseDTO> getCategoryById(@PathVariable Long id) {
        log.info("Fetching category with ID: {}", id);

        Category category = categoryService.getCategoryById(id);
        CategoryResponseDTO dto = categoryMapper.toDto(category);

        log.info("Category with ID {} retrieved successfully", id);
        return ResponseEntity.ok(dto);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/user")
    public ResponseEntity<List<CategoryResponseDTO>> getCategories(Authentication auth) {
        log.info("Request to fetch categories for authenticated user: {}", auth.getName());

        String username = auth.getName();
        User currentUser = userService.getUserByUsername(username);
        boolean isAdmin = hasAdminRole(auth);

        List<Category> entities = categoryService.getAllForUser(currentUser, isAdmin);

        List<CategoryResponseDTO> result = new ArrayList<>();
        for (Category c : entities) {
            result.add(categoryMapper.toDto(c));
        }

        log.info("Returning {} categories for user {}", result.size(), username);
        return ResponseEntity.ok(result);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponseDTO> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequestDTO dto
    ) {
        log.info("Request to update category ID: {} with new name: {}", id, dto.getName());

        Category updated = categoryService.updateCategory(id, dto.getName());
        CategoryResponseDTO response = categoryMapper.toDto(updated);

        log.info("Category with ID {} updated successfully", id);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(
            @PathVariable Long id,
            Authentication auth
    ) {
        log.info("Request to delete category with ID: {}", id);

        Category category = categoryService.getCategoryById(id);
        authorizationService.checkAccessToUserResource(category.getUser(), auth);

        categoryService.deleteCategory(id);
        log.info("Category with ID {} deleted successfully", id);

        return ResponseEntity.noContent().build();
    }

    private boolean hasAdminRole(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        if (authorities == null) {
            return false;
        }
        for (GrantedAuthority a : authorities) {
            if ("ROLE_ADMIN".equals(a.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
