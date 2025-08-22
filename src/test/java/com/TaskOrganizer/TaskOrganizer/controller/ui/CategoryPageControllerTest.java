package com.TaskOrganizer.TaskOrganizer.controller.ui;

import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.mapper.CategoryMapper;
import com.TaskOrganizer.TaskOrganizer.repository.CategoryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.BDDMockito;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.ViewResolver;
import org.springframework.web.servlet.view.AbstractView;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = CategoryPageController.class,
        properties = {
                "spring.thymeleaf.enabled=false",
                "spring.thymeleaf.check-template-location=false"
        }
)
class CategoryPageControllerTest {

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

    @TestConfiguration
    static class NoTemplateViewConfig {
        @Bean
        @Primary
        ViewResolver noOpViewResolver() {
            return new ViewResolver() {
                @Override
                public View resolveViewName(String viewName, Locale locale) {
                    return new AbstractView() {
                        @Override
                        protected void renderMergedOutputModel(
                                Map<String, Object> model,
                                HttpServletRequest request,
                                HttpServletResponse response) throws Exception {
                            response.setContentType("text/html");
                            response.getWriter().write("");
                        }
                    };
                }
            };
        }
    }

    @MockitoBean
    private CategoryService categoryService;
    @MockitoBean
    private CategoryMapper categoryMapper;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private CategoryRepository categoryRepository;

    private final ObjectMapper om = new ObjectMapper();

    @org.springframework.beans.factory.annotation.Autowired
    private MockMvc mockMvc;

    private User john;
    private Category work;
    private Category travel;
    private CategoryResponseDTO workDto;
    private CategoryResponseDTO travelDto;

    @BeforeEach
    void setupData() {
        john = User.builder().id(1L).username("john").build();
        work = Category.builder().id(10L).name("Work").user(john).build();
        travel = Category.builder().id(11L).name("Travel").user(john).build();
        workDto = CategoryResponseDTO.builder().id(10L).name("Work").userId(1L).build();
        travelDto = CategoryResponseDTO.builder().id(11L).name("Travel").userId(1L).build();
    }

    @Test
    void list_shouldRenderIndexViewWithCategories() throws Exception {
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getAllForUser(eq(john), eq(false)))
                .willReturn(List.of(work, travel));

        mockMvc.perform(get("/ui/categories")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/index"))
                .andExpect(model().attributeExists("categories"))
                .andExpect(model().attribute("categories", hasSize(2)));
    }

    @Test
    void create_shouldReturnFormViewOnBindingErrors() throws Exception {
        String body = "name=";

        mockMvc.perform(post("/ui/categories")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(view().name("categories/form"))
                .andExpect(model().attributeExists("category"));
    }

    @Test
    void create_shouldPersistAndRedirectOnSuccess() throws Exception {
        CategoryRequestDTO form = CategoryRequestDTO.builder()
                .name("Work")
                .description("desc")
                .build();

        Category toSave = Category.builder().name("Work").description("desc").user(john).build();
        Category saved = Category.builder().id(10L).name("Work").description("desc").user(john).build();

        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryMapper.toEntity(any(CategoryRequestDTO.class))).willReturn(toSave);
        given(categoryService.createCategory(toSave)).willReturn(saved);

        mockMvc.perform(post("/ui/categories")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("name", "Work")
                        .param("description", "desc"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ui/categories"));
    }

    @Test
    void delete_shouldRemoveAndRedirectWhenOwner() throws Exception {
        Category existing = Category.builder().id(10L).name("Work").user(john).build();

        BDDMockito.given(categoryRepository.findById(10L)).willReturn(java.util.Optional.of(existing));
        BDDMockito.given(userService.getUserByUsername("john")).willReturn(john);
        BDDMockito.willDoNothing().given(categoryRepository).delete(existing);

        mockMvc.perform(post("/ui/categories/10/delete")
                        .with(user("john").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ui/categories"));
    }
}
