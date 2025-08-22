package com.TaskOrganizer.TaskOrganizer.controller;
import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.mapper.CategoryMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CategoryController.class)
class CategoryControllerTest {

    @TestConfiguration
    @EnableMethodSecurity
    static class TestSecurity {
        @Bean
        SecurityFilterChain testFilterChain(HttpSecurity http) throws Exception {
            http.csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(reg -> reg.anyRequest().permitAll());
            return http.build();
        }
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper om;

    @MockitoBean
    private CategoryService categoryService;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private CategoryMapper categoryMapper;
    @MockitoBean
    private AuthorizationService authorizationService;

    private User john;
    private Category work;
    private CategoryResponseDTO workDto;

    @BeforeEach
    void setupData() {
        john = User.builder().id(1L).username("john").build();
        work = Category.builder().id(10L).name("Work").user(john).build();
        workDto = CategoryResponseDTO.builder().id(10L).name("Work").userId(1L).build();
    }

    @Test
    void createCategory_shouldSaveAndReturnDto() throws Exception {
        CategoryRequestDTO req = CategoryRequestDTO.builder().name("Work").description("Work related").build();

        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryMapper.toEntity(any(CategoryRequestDTO.class), eq(john))).willReturn(work);
        given(categoryService.createCategory(work)).willReturn(work);
        given(categoryMapper.toDto(work)).willReturn(workDto);

        mockMvc.perform(post("/api/categories")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Work"))
                .andExpect(jsonPath("$.userId").value(1));

        verify(categoryService).createCategory(work);
    }

    @Test
    void getAllCategories_shouldReturnDtos() throws Exception {
        Category home = Category.builder().id(11L).name("Home").user(john).build();
        CategoryResponseDTO homeDto = CategoryResponseDTO.builder().id(11L).name("Home").userId(1L).build();

        given(categoryService.getAllCategories()).willReturn(List.of(work, home));
        given(categoryMapper.toDto(work)).willReturn(workDto);
        given(categoryMapper.toDto(home)).willReturn(homeDto);

        mockMvc.perform(get("/api/categories/all")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[1].id").value(11));
    }

    @Test
    void getCategoryById_shouldReturnDto() throws Exception {
        given(categoryService.getCategoryById(10L)).willReturn(work);
        given(categoryMapper.toDto(work)).willReturn(workDto);

        mockMvc.perform(get("/api/categories/10")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Work"));
    }

    @Test
    void getCategoriesByUser_shouldReturnDtos() throws Exception {
        given(userService.getUserById(1L)).willReturn(john);
        given(categoryService.getCategoriesByUser(john)).willReturn(List.of(work));
        given(categoryMapper.toDto(work)).willReturn(workDto);

        mockMvc.perform(get("/api/categories/user/1")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void getCategories_shouldReturnDtosForCurrentUser() throws Exception {
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getAllForUser(eq(john), eq(false))).willReturn(List.of(work));
        given(categoryMapper.toDto(work)).willReturn(workDto);

        mockMvc.perform(get("/api/categories/user")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void updateCategory_shouldReturnUpdatedDto() throws Exception {
        CategoryRequestDTO req = CategoryRequestDTO.builder().name("Personal").build();
        Category updated = Category.builder().id(10L).name("Personal").user(john).build();
        CategoryResponseDTO updatedDto = CategoryResponseDTO.builder().id(10L).name("Personal").userId(1L).build();

        given(categoryService.updateCategory(eq(10L), eq("Personal"))).willReturn(updated);
        given(categoryMapper.toDto(updated)).willReturn(updatedDto);

        mockMvc.perform(put("/api/categories/10")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Personal"));
    }

    @Test
    void deleteCategory_shouldCheckAccessAndDelete() throws Exception {
        given(categoryService.getCategoryById(10L)).willReturn(work);
        doNothing().when(authorizationService).checkAccessToUserResource(eq(john), any());
        doNothing().when(categoryService).deleteCategory(10L);

        mockMvc.perform(delete("/api/categories/10")
                        .with(user("john").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(categoryService).deleteCategory(10L);
    }
}
