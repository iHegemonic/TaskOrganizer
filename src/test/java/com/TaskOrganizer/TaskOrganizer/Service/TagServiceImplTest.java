package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.repository.TagRepository;
import com.TaskOrganizer.TaskOrganizer.repository.TaskRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TagServiceImplTest {

    @Mock
    private TagRepository tagRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private TagServiceImpl tagService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).username("john").build();
    }

    @Test
    void createTag_ShouldSaveTag_WhenValid() {
        Tag tag = Tag.builder().name("work").user(user).build();
        when(tagRepository.findByNameAndUserId("work", 1L)).thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenAnswer(inv -> {
            Tag saved = inv.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        Tag result = tagService.createTag(tag);

        assertNotNull(result.getId());
        assertEquals("work", result.getName());
        verify(tagRepository).save(any(Tag.class));
    }

    @Test
    void createTag_ShouldThrow_WhenDuplicate() {
        Tag tag = Tag.builder().name("work").user(user).build();
        when(tagRepository.findByNameAndUserId("work", 1L)).thenReturn(Optional.of(tag));

        assertThrows(IllegalArgumentException.class, () -> tagService.createTag(tag));
    }

    @Test
    void getTagById_ShouldReturn_WhenExists() {
        Tag tag = Tag.builder().id(5L).name("school").user(user).build();
        when(tagRepository.findById(5L)).thenReturn(Optional.of(tag));

        Tag result = tagService.getTagById(5L);

        assertEquals(5L, result.getId());
        assertEquals("school", result.getName());
    }

    @Test
    void getTagById_ShouldThrow_WhenNotFound() {
        when(tagRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> tagService.getTagById(99L));
    }

    @Test
    void getAllForUser_ShouldReturnAll_WhenAdmin() {
        Tag tag = Tag.builder().id(1L).name("work").user(user).build();
        when(tagRepository.findAll()).thenReturn(List.of(tag));

        List<Tag> result = tagService.getAllForUser(user, true);

        assertEquals(1, result.size());
        assertEquals("work", result.get(0).getName());
    }

    @Test
    void getAllForUser_ShouldReturnUserTags_WhenNotAdmin() {
        Tag tag = Tag.builder().id(2L).name("home").user(user).build();
        when(tagRepository.findByUser(user)).thenReturn(List.of(tag));

        List<Tag> result = tagService.getAllForUser(user, false);

        assertEquals(1, result.size());
        assertEquals("home", result.get(0).getName());
    }

    @Test
    void getTagByName_ShouldReturn_WhenExists() {
        Tag tag = Tag.builder().id(1L).name("urgent").user(user).build();
        when(tagRepository.findByName("urgent")).thenReturn(Optional.of(tag));

        Optional<Tag> result = tagService.getTagByName("urgent");

        assertTrue(result.isPresent());
        assertEquals("urgent", result.get().getName());
    }

    @Test
    void getTagByName_ShouldReturnEmpty_WhenNotFound() {
        when(tagRepository.findByName("missing")).thenReturn(Optional.empty());

        Optional<Tag> result = tagService.getTagByName("missing");

        assertTrue(result.isEmpty());
    }

    @Test
    void findOrCreateForUser_ShouldReturnExisting_WhenExists() {
        Tag tag = Tag.builder().id(1L).name("unique").user(user).build();
        when(tagRepository.findByNameAndUserId("unique", 1L)).thenReturn(Optional.of(tag));

        Tag result = tagService.findOrCreateForUser("unique", user);

        assertEquals(1L, result.getId());
        assertEquals("unique", result.getName());
        verify(tagRepository, never()).save(any());
    }

    @Test
    void findOrCreateForUser_ShouldCreate_WhenNotExists() {
        when(tagRepository.findByNameAndUserId("fresh", 1L)).thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenAnswer(inv -> {
            Tag saved = inv.getArgument(0);
            saved.setId(20L);
            return saved;
        });

        Tag result = tagService.findOrCreateForUser("fresh", user);

        assertEquals(20L, result.getId());
        assertEquals("fresh", result.getName());
    }

    @Test
    void deleteOwnedTag_ShouldDelete_WhenAdmin() {
        Tag tag = Tag.builder().id(10L).name("delete").user(user).build();
        when(tagRepository.findById(10L)).thenReturn(Optional.of(tag));
        when(taskRepository.findAllByTags_Id(10L)).thenReturn(new ArrayList<>());

        tagService.deleteOwnedTag(10L, user, true);

        verify(tagRepository).delete(tag);
    }

    @Test
    void deleteOwnedTag_ShouldThrow_WhenNotOwnerAndNotAdmin() {
        User other = User.builder().id(2L).username("mark").build();
        Tag tag = Tag.builder().id(10L).name("delete").user(other).build();
        when(tagRepository.findById(10L)).thenReturn(Optional.of(tag));

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> tagService.deleteOwnedTag(10L, user, false));
    }

    @Test
    void deleteTag_ShouldDelete_WhenExists() {
        when(tagRepository.existsById(10L)).thenReturn(true);

        tagService.deleteTag(10L);

        verify(tagRepository).deleteById(10L);
    }

    @Test
    void deleteTag_ShouldThrow_WhenNotFound() {
        when(tagRepository.existsById(99L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> tagService.deleteTag(99L));
    }
}

