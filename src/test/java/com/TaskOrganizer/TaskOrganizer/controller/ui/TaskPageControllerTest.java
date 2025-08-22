package com.TaskOrganizer.TaskOrganizer.controller.ui;

import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.CategoryService;
import com.TaskOrganizer.TaskOrganizer.Service.TagService;
import com.TaskOrganizer.TaskOrganizer.Service.TaskService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.TaskRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TaskResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.mapper.TaskMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doNothing;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = TaskPageController.class,
        properties = {
                "spring.thymeleaf.enabled=false",
                "spring.thymeleaf.check-template-location=false"
        }
)
class TaskPageControllerTest {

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

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private CategoryService categoryService;
    @MockitoBean
    private TagService tagService;
    @MockitoBean
    private TaskMapper taskMapper;
    @MockitoBean
    private AuthorizationService authorizationService;

    private User john;
    private User adminUser;
    private Category work;
    private Tag urgent;
    private Tag home;
    private Task taskEntity;
    private TaskResponseDTO taskDto;

    @BeforeEach
    void setupData() {
        john = User.builder().id(1L).username("john").build();
        adminUser = User.builder().id(99L).username("admin").build();

        work = Category.builder().id(10L).name("Work").build();
        urgent = Tag.builder().id(11L).name("urgent").user(john).build();
        home = Tag.builder().id(12L).name("home").user(john).build();

        taskEntity = Task.builder()
                .id(55L)
                .title("Do report")
                .description("Desc")
                .deadline(LocalDate.now().plusDays(3))
                .priority("HIGH")
                .status("OPEN")
                .user(john)
                .category(work)
                .tags(List.of(urgent, home))
                .build();

        taskDto = TaskResponseDTO.builder()
                .id(55L)
                .title("Do report")
                .description("Desc")
                .deadline(taskEntity.getDeadline())
                .priority("HIGH")
                .status("OPEN")
                .userId(1L)
                .categoryId(10L)
                .categoryName("Work")
                .tags(List.of("urgent", "home"))
                .build();
    }

    @Test
    void list_shouldRenderIndexWithMappedTasksAndFlags() throws Exception {
        Task t2 = Task.builder().id(56L).title("Another").user(john).tags(List.of()).build();
        TaskResponseDTO d2 = TaskResponseDTO.builder().id(56L).title("Another").tags(List.of()).build();

        given(userService.getUserByUsername("john")).willReturn(john);
        given(taskService.searchTask(eq("rep"), eq(false), eq(john))).willReturn(List.of(taskEntity, t2));
        given(taskMapper.toDto(taskEntity)).willReturn(taskDto);
        given(taskMapper.toDto(t2)).willReturn(d2);

        mockMvc.perform(get("/ui/tasks")
                        .param("q", "rep")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/index"))
                .andExpect(model().attributeExists("tasks"))
                .andExpect(model().attribute("tasks", hasSize(2)))
                .andExpect(model().attribute("isFiltered", true));
    }

    @Test
    void createForm_shouldLoadUserCategoriesForUser() throws Exception {
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getCategoriesByUser(john)).willReturn(List.of(work));

        mockMvc.perform(get("/ui/tasks/new")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/form"))
                .andExpect(model().attributeExists("task"))
                .andExpect(model().attributeExists("categories"))
                .andExpect(model().attributeExists("pageTitle"));
    }

    @Test
    void createTask_shouldPersistAndRedirectOnSuccess() throws Exception {
        TaskRequestDTO req = TaskRequestDTO.builder()
                .title("Do report")
                .description("Desc")
                .priority("HIGH")
                .status("OPEN")
                .tagNames(new ArrayList<>(List.of("urgent", "home")))
                .build();

        Task toSave = Task.builder().title("Do report").description("Desc").priority("HIGH").status("OPEN")
                .user(john).category(null).tags(List.of(urgent, home)).build();
        Task saved = Task.builder().id(99L).title("Do report").user(john).tags(List.of(urgent, home)).build();

        given(userService.getUserByUsername("john")).willReturn(john);
        given(tagService.findOrCreateForUser("urgent", john)).willReturn(urgent);
        given(tagService.findOrCreateForUser("home", john)).willReturn(home);
        given(taskMapper.toEntity(any(TaskRequestDTO.class), eq(john), isNull(), eq(List.of(urgent, home))))
                .willReturn(toSave);
        given(taskService.createTask(toSave)).willReturn(saved);

        mockMvc.perform(post("/ui/tasks")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("title", "Do report")
                        .param("description", "Desc")
                        .param("priority", "HIGH")
                        .param("status", "OPEN")
                        .param("tagNames[0]", "urgent")
                        .param("tagNames[1]", "home"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ui/tasks"));
    }

    @Test
    void createTask_shouldReturnFormWhenBindingErrors() throws Exception {
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getCategoriesByUser(john)).willReturn(List.of(work));

        mockMvc.perform(post("/ui/tasks")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("title", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/form"))
                .andExpect(model().attributeExists("categories"))
                .andExpect(model().attribute("pageTitle", "Create Task"));
    }

    @Test
    void show_shouldCheckAccessAndRenderShow() throws Exception {
        given(taskService.getTaskById(55L)).willReturn(taskEntity);
        doNothing().when(authorizationService).checkAccessToTask(eq(taskEntity), any());
        given(taskMapper.toDto(taskEntity)).willReturn(taskDto);

        mockMvc.perform(get("/ui/tasks/55")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/show"))
                .andExpect(model().attributeExists("task"))
                .andExpect(model().attribute("pageTitle", "Task #55"));
    }

    @Test
    void editForm_shouldCheckAccessPrefillAndRender() throws Exception {
        Task existing = taskEntity;
        given(taskService.getTaskById(55L)).willReturn(existing);
        doNothing().when(authorizationService).checkAccessToTask(eq(existing), any());
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getCategoriesByUser(john)).willReturn(List.of(work));

        mockMvc.perform(get("/ui/tasks/55/edit")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/form"))
                .andExpect(model().attributeExists("task"))
                .andExpect(model().attributeExists("taskId"))
                .andExpect(model().attributeExists("categories"))
                .andExpect(model().attribute("pageTitle", "Edit Task"));
    }

    @Test
    void updateTask_shouldPersistAndRedirect() throws Exception {
        Task existing = taskEntity;
        Task patch = Task.builder().title("Updated").status("DONE").user(john).category(work).tags(List.of(home)).build();
        Task updated = Task.builder().id(55L).title("Updated").status("DONE").user(john).category(work).tags(List.of(home)).build();

        given(taskService.getTaskById(55L)).willReturn(existing);
        doNothing().when(authorizationService).checkAccessToTask(eq(existing), any());
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getCategoryById(10L)).willReturn(work);
        given(tagService.findOrCreateForUser("home", john)).willReturn(home);
        given(taskMapper.toEntity(any(TaskRequestDTO.class), eq(john), eq(work), eq(List.of(home))))
                .willReturn(patch);
        given(taskService.updateTask(55L, patch)).willReturn(updated);

        mockMvc.perform(post("/ui/tasks/55")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("title", "Updated")
                        .param("status", "DONE")
                        .param("categoryId", "10")
                        .param("tagNames[0]", "home"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ui/tasks"));
    }

    @Test
    void deleteTask_shouldCheckAccessAndRedirect() throws Exception {
        given(taskService.getTaskById(55L)).willReturn(taskEntity);
        doNothing().when(authorizationService).checkAccessToTask(eq(taskEntity), any());
        doNothing().when(taskService).deleteTask(55L);

        mockMvc.perform(post("/ui/tasks/55/delete")
                        .with(user("john").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ui/tasks"));
    }

    @Test
    void createForm_shouldPopulateAvailableTagsModelAttribute() throws Exception {
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getCategoriesByUser(john)).willReturn(List.of(work));
        given(tagService.getAllForUser(john, false)).willReturn(List.of(urgent, home));

        mockMvc.perform(get("/ui/tasks/new")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("tasks/form"))
                .andExpect(model().attributeExists("availableTags"));
    }
}
