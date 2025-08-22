package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Comment;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.mapper.CommentMapper;
import com.TaskOrganizer.TaskOrganizer.repository.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceImplTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private UserService userService;
    @Mock
    private TaskService taskService;
    @Mock
    private CommentMapper commentMapper;

    @InjectMocks
    private CommentServiceImpl commentService;

    private User user;
    private Task task;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).username("john").build();
        task = Task.builder().id(100L).title("Task 1").user(user).build();
    }

    @Test
    void createComment_SetsCreatedAtIfNull_AndSaves() {
        Comment toSave = Comment.builder()
                .text("hello")
                .task(task)
                .user(user)
                .createdAt(null)
                .build();

        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        Comment saved = commentService.createComment(toSave);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt(), "createdAt should be set when null");
        assertEquals("hello", saved.getText());
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    void getCommentById_Found() {
        Comment c = Comment.builder().id(5L).text("hi").task(task).user(user).createdAt(LocalDateTime.now()).build();
        when(commentRepository.findById(5L)).thenReturn(Optional.of(c));

        Comment result = commentService.getCommentById(5L);

        assertEquals(5L, result.getId());
        assertEquals("hi", result.getText());
    }

    @Test
    void getCommentById_NotFound_Throws() {
        when(commentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> commentService.getCommentById(99L));
    }

    @Test
    void getCommentsByTaskId_ReturnsSortedList() {
        Comment c1 = Comment.builder().id(1L).text("a").task(task).user(user).createdAt(LocalDateTime.now().minusMinutes(2)).build();
        Comment c2 = Comment.builder().id(2L).text("b").task(task).user(user).createdAt(LocalDateTime.now()).build();
        when(commentRepository.findAllByTaskIdOrderByCreatedAtAsc(100L)).thenReturn(List.of(c1, c2));

        List<Comment> list = commentService.getCommentsByTaskId(100L);

        assertEquals(2, list.size());
        assertEquals(1L, list.get(0).getId());
        assertEquals(2L, list.get(1).getId());
    }

    @Test
    void updateComment_ChangesText_AndSaves() {
        Comment existing = Comment.builder().id(7L).text("old").task(task).user(user).createdAt(LocalDateTime.now()).build();
        when(commentRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));

        Comment updated = commentService.updateComment(7L, "new text");

        assertEquals("new text", updated.getText());
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    void deleteComment_WhenExists_Deletes() {
        when(commentRepository.existsById(7L)).thenReturn(true);

        commentService.deleteComment(7L);

        verify(commentRepository).deleteById(7L);
    }

    @Test
    void deleteComment_WhenNotExists_Throws() {
        when(commentRepository.existsById(77L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> commentService.deleteComment(77L));
        verify(commentRepository, never()).deleteById(anyLong());
    }
}

