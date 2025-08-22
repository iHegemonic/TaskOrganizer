package com.TaskOrganizer.TaskOrganizer.controller;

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
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(TaskController.class)
class TaskControllerTest {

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
    void create_shouldCreateForCurrentUserWhenNonAdmin() throws Exception {
        TaskRequestDTO req = TaskRequestDTO.builder()
                .title("Do report")
                .description("Desc")
                .priority("HIGH")
                .status("OPEN")
                .tagNames(List.of("urgent", "home"))
                .build();

        given(userService.getUserByUsername("john")).willReturn(john);
        given(tagService.findOrCreateForUser("urgent", john)).willReturn(urgent);
        given(tagService.findOrCreateForUser("home", john)).willReturn(home);
        given(taskMapper.toEntity(any(TaskRequestDTO.class), eq(john), isNull(), eq(List.of(urgent, home))))
                .willReturn(taskEntity);
        given(taskService.createTask(taskEntity)).willReturn(taskEntity);
        given(taskMapper.toDto(taskEntity)).willReturn(taskDto);

        mockMvc.perform(post("/api/tasks")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(55))
                .andExpect(jsonPath("$.title").value("Do report"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("urgent", "home")));

        verify(taskService).createTask(taskEntity);
    }

    @Test
    void create_shouldAllowAdminToCreateForAnotherUser() throws Exception {
        TaskRequestDTO req = TaskRequestDTO.builder()
                .title("Admin creates")
                .description("X")
                .priority("LOW")
                .status("OPEN")
                .userId(1L)
                .categoryId(10L)
                .tagNames(List.of("urgent"))
                .build();

        Task adminCreated = taskEntity.builder().title("Admin creates").build();
        TaskResponseDTO adminDto = taskDto.builder().title("Admin creates").build();

        given(userService.getUserByUsername("admin")).willReturn(adminUser);
        given(userService.getUserById(1L)).willReturn(john);
        given(categoryService.getCategoryById(10L)).willReturn(work);
        given(tagService.findOrCreateForUser("urgent", john)).willReturn(urgent);
        given(taskMapper.toEntity(any(TaskRequestDTO.class), eq(john), eq(work), eq(List.of(urgent))))
                .willReturn(adminCreated);
        given(taskService.createTask(adminCreated)).willReturn(adminCreated);
        given(taskMapper.toDto(adminCreated)).willReturn(adminDto);

        mockMvc.perform(post("/api/tasks")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Admin creates"));
    }

    @Test
    void listAll_shouldReturnDtos() throws Exception {
        Task task2 = taskEntity.builder().id(56L).title("Another").tags(List.of()).build();
        TaskResponseDTO dto2 = TaskResponseDTO.builder().id(56L).title("Another").tags(List.of()).build();

        given(taskService.getAllTasks()).willReturn(List.of(taskEntity, task2));
        given(taskMapper.toDto(taskEntity)).willReturn(taskDto);
        given(taskMapper.toDto(task2)).willReturn(dto2);

        mockMvc.perform(get("/api/tasks")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(55))
                .andExpect(jsonPath("$[1].id").value(56));
    }

    @Test
    void getById_shouldCheckAccessAndReturnDto() throws Exception {
        given(taskService.getTaskById(55L)).willReturn(taskEntity);
        doNothing().when(authorizationService)
                .checkAccessToTask(eq(taskEntity), any(Authentication.class));
        given(taskMapper.toDto(taskEntity)).willReturn(taskDto);

        mockMvc.perform(get("/api/tasks/55")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(55));

        verify(authorizationService).checkAccessToTask(eq(taskEntity), any(Authentication.class));
    }

    @Test
    void listByUser_shouldReturnDtos() throws Exception {
        TaskResponseDTO dto2 = TaskResponseDTO.builder().id(56L).title("Another").tags(List.of()).build();
        Task task2 = taskEntity.builder().id(56L).title("Another").build();

        given(userService.getUserById(1L)).willReturn(john);
        given(taskService.getTasksByUser(john)).willReturn(List.of(taskEntity, task2));
        given(taskMapper.toDto(taskEntity)).willReturn(taskDto);
        given(taskMapper.toDto(task2)).willReturn(dto2);

        mockMvc.perform(get("/api/tasks/user/1")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(55))
                .andExpect(jsonPath("$[1].id").value(56));
    }

    @Test
    void listByCategory_shouldReturnDtos() throws Exception {
        TaskResponseDTO dto2 = TaskResponseDTO.builder().id(56L).title("Another").tags(List.of()).build();
        Task task2 = taskEntity.builder().id(56L).title("Another").build();

        given(categoryService.getCategoryById(10L)).willReturn(work);
        given(taskService.getTasksByCategory(work)).willReturn(List.of(taskEntity, task2));
        given(taskMapper.toDto(taskEntity)).willReturn(taskDto);
        given(taskMapper.toDto(task2)).willReturn(dto2);

        mockMvc.perform(get("/api/tasks/category/10")
                        .with(user("john").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(55))
                .andExpect(jsonPath("$[1].id").value(56));
    }

    @Test
    void update_shouldCheckAccessAndReturnUpdatedDto() throws Exception {
        TaskRequestDTO patchReq = TaskRequestDTO.builder()
                .title("Updated")
                .description("New")
                .priority("LOW")
                .status("DONE")
                .categoryId(10L)
                .tagNames(List.of("home"))
                .build();

        Task updated = taskEntity.builder().title("Updated").status("DONE").tags(List.of(home)).build();
        TaskResponseDTO updatedDto = taskDto.builder().title("Updated").status("DONE").tags(List.of("home")).build();

        given(taskService.getTaskById(55L)).willReturn(taskEntity);
        doNothing().when(authorizationService).checkAccessToTask(eq(taskEntity), any(Authentication.class));
        given(userService.getUserByUsername("john")).willReturn(john);
        given(categoryService.getCategoryById(10L)).willReturn(work);
        given(tagService.findOrCreateForUser("home", john)).willReturn(home);
        given(taskMapper.toEntity(any(TaskRequestDTO.class), eq(john), eq(work), eq(List.of(home))))
                .willReturn(updated);
        given(taskService.updateTask(55L, updated)).willReturn(updated);
        given(taskMapper.toDto(updated)).willReturn(updatedDto);

        mockMvc.perform(put("/api/tasks/55")
                        .with(user("john").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(patchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated"))
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.tags[0]").value("home"));
    }

    @Test
    void delete_shouldCheckAccessThenDelete() throws Exception {
        given(taskService.getTaskById(55L)).willReturn(taskEntity);
        doNothing().when(authorizationService).checkAccessToTask(eq(taskEntity), any(Authentication.class));
        doNothing().when(taskService).deleteTask(55L);

        mockMvc.perform(delete("/api/tasks/55")
                        .with(user("john").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(taskService).deleteTask(55L);
    }

    @Test
    void create_shouldIgnoreBlankAndNullTags() throws Exception {
        User john = User.builder().id(1L).username("john").build();
        TaskRequestDTO dto = TaskRequestDTO.builder()
                .title("Some Task")
                .tagNames(Arrays.asList(null, "   ", "work"))
                .build();

        Task entity = Task.builder().id(1L).title("Some Task").user(john).tags(new ArrayList<>()).build();
        Task saved = Task.builder().id(1L).title("Some Task").user(john).tags(List.of(Tag.builder().id(99L).name("work").user(john).build())).build();
        TaskResponseDTO response = TaskResponseDTO.builder().id(1L).title("Some Task").tags(List.of("work")).build();

        when(userService.getUserByUsername("john")).thenReturn(john);
        when(taskMapper.toEntity(any(TaskRequestDTO.class), any(User.class), any(), anyList())).thenReturn(entity);
        when(taskService.createTask(any(Task.class))).thenReturn(saved);
        when(taskMapper.toDto(saved)).thenReturn(response);

        when(tagService.findOrCreateForUser(anyString(), any(User.class)))
                .thenAnswer(inv -> Tag.builder()
                        .id(99L)
                        .name(inv.getArgument(0))
                        .user(inv.getArgument(1))
                        .build());

        mockMvc.perform(post("/api/tasks")
                        .with(user("john").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new ObjectMapper().writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[0]").value("work"));
    }
}
