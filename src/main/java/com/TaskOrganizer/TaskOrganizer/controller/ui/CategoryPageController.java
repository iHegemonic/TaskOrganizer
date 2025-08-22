package com.TaskOrganizer.TaskOrganizer.controller.ui;

import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.mapper.CategoryMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.repository.CategoryRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/ui/categories")
public class CategoryPageController {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryRepository categoryRepository;

    @GetMapping
    public String list(Authentication authentication, Model model) {

        String username = authentication.getName();
        User currentUser = userService.getUserByUsername(username);

        boolean isAdmin = hasAdminRole(authentication);

        model.addAttribute("categories", categoryService.getAllForUser(currentUser, isAdmin));
        return "categories/index";
    }

    @GetMapping("/new")
    public String form(Model model) {

        model.addAttribute("category", new CategoryRequestDTO());
        return "categories/form";
    }

    @PostMapping
    public String create(
            @Valid @ModelAttribute("category") CategoryRequestDTO form,
            BindingResult binding,
            RedirectAttributes redirectAttributes,
            Authentication authentication,
            Model model
    ) {

        if (binding.hasErrors()) {
            model.addAttribute("pageTitle", "New Category");
            return "categories/form";
        }

        User currentUser = userService.getUserByUsername(authentication.getName());

        Category category = categoryMapper.toEntity(form);
        category.setUser(currentUser);

        categoryService.createCategory(category);

        redirectAttributes.addFlashAttribute("successMessage", "Category created");
        return "redirect:/ui/categories";
    }

    @PostMapping("/{id}/delete")
    @Transactional
    public String delete(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {

        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found: " + id));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        User currentUser = userService.getUserByUsername(username);


        boolean isAdmin = hasAdminRole(authentication);

        if (!isAdmin) {
            Long ownerId = (category.getUser() != null) ? category.getUser().getId() : null;
            if (ownerId == null || !ownerId.equals(currentUser.getId())) {
                throw new AccessDeniedException("You cannot delete this category");
            }
        }


        categoryRepository.delete(category);
        redirectAttributes.addFlashAttribute("successMessage", "Category deleted");
        return "redirect:/ui/categories";
    }

    private boolean hasAdminRole(Authentication authentication) {
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if ("ROLE_ADMIN".equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
