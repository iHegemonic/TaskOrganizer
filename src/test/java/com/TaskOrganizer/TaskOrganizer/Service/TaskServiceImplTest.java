package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.repository.TaskRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceImplTest {
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserService userService;
    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private TaskServiceImpl taskService;

    private User owner;
    private User otherUser;
    private User adminUser;
    private Task existing;
    private Category work;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(1L).username("alice").email("a@x").password("p").build();
        otherUser = User.builder().id(2L).username("bob").email("b@x").password("p").build();
        adminUser = User.builder().id(3L).username("admin").email("ad@x").password("p").build();

        work = Category.builder().id(10L).name("Work").user(owner).build();

        existing = Task.builder()
                .id(100L)
                .title("Old")
                .description("Old desc")
                .deadline(LocalDate.now().plusDays(5))
                .priority("LOW")
                .status("OPEN")
                .user(owner)
                .category(work)
                .tags(new ArrayList<>())
                .build();
    }

    @AfterEach
    void cleanSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createTask_ShouldSaveAndReturn() {
        Task toSave = Task.builder()
                .title("New")
                .deadline(LocalDate.now().plusDays(2))
                .user(owner)
                .build();

        Task saved = Task.builder()
                .id(101L)
                .title("New")
                .deadline(toSave.getDeadline())
                .user(owner)
                .build();

        when(taskRepository.save(toSave)).thenReturn(saved);

        Task result = taskService.createTask(toSave);

        assertNotNull(result);
        assertEquals(101L, result.getId());
        assertEquals("New", result.getTitle());
        verify(taskRepository).save(toSave);
    }

    @Test
    void createTask_ShouldRejectPastDeadline() {
        Task t = Task.builder()
                .title("X")
                .deadline(LocalDate.now().minusDays(1))
                .user(owner)
                .build();

        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> taskService.createTask(t));
        assertTrue(ex.getMessage().toLowerCase().contains("deadline"));
        verifyNoInteractions(userService, categoryService);
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTask_ShouldRejectNullTask() {
        assertThrows(IllegalArgumentException.class, () -> taskService.createTask(null));
        verify(taskRepository, never()).save(any());
    }


    @Test
    void getTaskById_ShouldReturn_WhenExists() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(existing));

        Task result = taskService.getTaskById(100L);

        assertEquals(100L, result.getId());
        verify(taskRepository).findById(100L);
    }

    @Test
    void getTaskById_ShouldThrow_WhenMissing() {
        when(taskRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> taskService.getTaskById(999L));
    }

    @Test
    void getTasksByUser_ShouldRejectNullUser() {
        assertThrows(IllegalArgumentException.class, () -> taskService.getTasksByUser(null));
        verify(taskRepository, never()).findByUser(any());
    }

    @Test
    void getTasksByUser_ShouldReturnList() {
        when(taskRepository.findByUser(owner)).thenReturn(List.of(existing));

        List<Task> out = taskService.getTasksByUser(owner);

        assertEquals(1, out.size());
        assertEquals(100L, out.get(0).getId());
    }

    @Test
    void getTasksByCategory_ShouldRejectNull() {
        assertThrows(IllegalArgumentException.class, () -> taskService.getTasksByCategory(null));
        verify(taskRepository, never()).findByCategory(any());
    }

    @Test
    void getTasksByCategory_ShouldReturnList() {
        when(taskRepository.findByCategory(work)).thenReturn(List.of(existing));

        List<Task> out = taskService.getTasksByCategory(work);

        assertEquals(1, out.size());
        assertEquals("Old", out.get(0).getTitle());
    }

    @Test
    void getAllTasks_ShouldReturnAll() {
        when(taskRepository.findAll()).thenReturn(List.of(existing));

        List<Task> out = taskService.getAllTasks();

        assertEquals(1, out.size());
        verify(taskRepository).findAll();
    }

    @Test
    void updateTask_AsOwner_ShouldUpdateFields_KeepOwner_WhenNotAdmin() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(existing));
        mockAuth("alice", false);
        when(userService.getUserByUsername("alice")).thenReturn(owner);

        Task patch = Task.builder()
                .title("New Title")
                .description("New Desc")
                .deadline(LocalDate.now().plusDays(3))
                .priority("HIGH")
                .status("DONE")
                .category(Category.builder().id(work.getId()).build())
                .build();

        when(categoryService.getCategoryById(work.getId())).thenReturn(work);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task updated = taskService.updateTask(100L, patch);

        assertEquals("New Title", updated.getTitle());
        assertEquals("New Desc", updated.getDescription());
        assertEquals("HIGH", updated.getPriority());
        assertEquals("DONE", updated.getStatus());
        assertEquals(owner.getId(), updated.getUser().getId());
        assertEquals(work.getId(), updated.getCategory().getId());
        verify(taskRepository).save(existing);
    }

    @Test
    void updateTask_AsAdmin_CanReassignUser() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(existing));
        mockAuth("admin", true);
        when(userService.getUserByUsername("admin")).thenReturn(adminUser);
        when(userService.getUserById(otherUser.getId())).thenReturn(otherUser);

        Task patch = Task.builder()
                .title("Admin Edit")
                .deadline(LocalDate.now().plusDays(7))
                .user(User.builder().id(otherUser.getId()).build())
                .category(null)
                .build();

        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        Task updated = taskService.updateTask(100L, patch);

        assertEquals("Admin Edit", updated.getTitle());
        assertNull(updated.getCategory());
        assertEquals(otherUser.getId(), updated.getUser().getId());
    }

    @Test
    void updateTask_ShouldRejectPastDeadline() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(existing));
        mockAuth("alice", false);
        when(userService.getUserByUsername("alice")).thenReturn(owner);

        Task patch = Task.builder()
                .title("X")
                .deadline(LocalDate.now().minusDays(1))
                .build();

        assertThrows(IllegalArgumentException.class, () -> taskService.updateTask(100L, patch));
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTask_ShouldThrow_WhenNotOwnerAndNotAdmin() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(existing));
        mockAuth("bob", false);
        when(userService.getUserByUsername("bob")).thenReturn(otherUser);

        Task patch = Task.builder().title("Nope").deadline(LocalDate.now().plusDays(2)).build();

        assertThrows(AccessDeniedException.class, () -> taskService.updateTask(100L, patch));
        verify(taskRepository, never()).save(any());
    }

    @Test
    void deleteTask_AsOwner_ShouldDelete() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(existing));
        mockAuth("alice", false);
        when(userService.getUserByUsername("alice")).thenReturn(owner);

        taskService.deleteTask(100L);

        verify(taskRepository).deleteById(100L);
    }

    @Test
    void deleteTask_ShouldThrow_WhenNotOwnerAndNotAdmin() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(existing));
        mockAuth("bob", false);
        when(userService.getUserByUsername("bob")).thenReturn(otherUser);

        assertThrows(AccessDeniedException.class, () -> taskService.deleteTask(100L));
        verify(taskRepository, never()).deleteById(anyLong());
    }

    @Test
    void searchTask_EmptyQuery_Admin_ReturnsAll() {
        when(taskRepository.findAll()).thenReturn(List.of(existing));

        List<Task> out = taskService.searchTask("  ", true, owner);

        assertEquals(1, out.size());
        verify(taskRepository).findAll();
        verify(taskRepository, never()).findByUser(any());
        verify(taskRepository, never()).findByTitleContainingIgnoreCase(anyString());
        verify(taskRepository, never()).findByUserAndTitleContainingIgnoreCase(any(), anyString());
    }

    @Test
    void searchTask_EmptyQuery_NonAdmin_ReturnsUserTasks() {
        when(taskRepository.findByUser(owner)).thenReturn(List.of(existing));

        List<Task> out = taskService.searchTask(null, false, owner);

        assertEquals(1, out.size());
        verify(taskRepository).findByUser(owner);
    }

    @Test
    void searchTask_WithQuery_Admin_SearchesAll() {
        when(taskRepository.findByTitleContainingIgnoreCase("meet"))
                .thenReturn(List.of(existing));

        List<Task> out = taskService.searchTask("meet", true, owner);

        assertEquals(1, out.size());
        verify(taskRepository).findByTitleContainingIgnoreCase("meet");
    }

    @Test
    void searchTask_WithQuery_NonAdmin_FiltersByUser() {
        when(taskRepository.findByUserAndTitleContainingIgnoreCase(owner, "doc"))
                .thenReturn(List.of(existing));

        List<Task> out = taskService.searchTask(" doc ", false, owner);

        assertEquals(1, out.size());
        verify(taskRepository).findByUserAndTitleContainingIgnoreCase(owner, "doc");
    }

    private void mockAuth(String username, boolean admin) {
        List<SimpleGrantedAuthority> auths = admin
                ? List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                : List.of(new SimpleGrantedAuthority("ROLE_USER"));
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(username, "pwd", auths);
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(authentication);
        SecurityContextHolder.setContext(ctx);
    }
}
