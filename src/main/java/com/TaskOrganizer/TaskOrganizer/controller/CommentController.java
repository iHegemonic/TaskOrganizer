package com.TaskOrganizer.TaskOrganizer.controller;

import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.CommentService;
import com.TaskOrganizer.TaskOrganizer.Service.TaskService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.CommentRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CommentResponseDTO;
import com.TaskOrganizer.TaskOrganizer.mapper.CommentMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Comment;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/comments")
public class CommentController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private TaskService taskService;

    @Autowired
    private UserService userService;

    @Autowired
    private AuthorizationService authorizationService;

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<CommentResponseDTO> createComment(
            @Valid @RequestBody CommentRequestDTO dto,
            Authentication auth
    ) {
        log.info("Request to create comment for task ID: {}", dto.getTaskId());

        String username = auth.getName();
        User user = userService.getUserByUsername(username);

        Task task = taskService.getTaskById(dto.getTaskId());
        authorizationService.checkAccessToTaskOwner(task, auth);

        Comment comment = commentMapper.toEntity(dto, user, task);

        Comment created = commentService.createComment(comment);
        log.info("Comment created with ID: {}", created.getId());

        CommentResponseDTO response = commentMapper.toDto(created);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/task/{taskId}")
    public ResponseEntity<List<CommentResponseDTO>> getCommentsByTask(@PathVariable Long taskId) {
        log.info("Fetching comments for task ID: {}", taskId);

        List<Comment> comments = commentService.getCommentsByTaskId(taskId);

        List<CommentResponseDTO> result = new ArrayList<>();
        for (Comment c : comments) {
            result.add(commentMapper.toDto(c));
        }

        log.info("Found {} comments for task ID {}", result.size(), taskId);
        return ResponseEntity.ok(result);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<CommentResponseDTO> getCommentById(
            @PathVariable Long id,
            Authentication auth
    ) {
        log.info("Fetching comment by ID: {}", id);

        Comment comment = commentService.getCommentById(id);
        authorizationService.checkAccessToComment(comment, auth);

        log.info("Comment with ID {} retrieved successfully", id);
        CommentResponseDTO dto = commentMapper.toDto(comment);
        return ResponseEntity.ok(dto);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<CommentResponseDTO> updateComment(
            @PathVariable Long id,
            @Valid @RequestBody CommentRequestDTO dto,
            Authentication auth
    ) {
        log.info("Request to update comment ID {}", id);

        Comment existing = commentService.getCommentById(id);
        authorizationService.checkAccessToComment(existing, auth);

        Comment updated = commentService.updateComment(id, dto.getText());
        log.info("Comment with ID {} updated successfully", id);

        CommentResponseDTO response = commentMapper.toDto(updated);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long id,
            Authentication auth
    ) {
        log.info("Request to delete comment ID {}", id);

        Comment comment = commentService.getCommentById(id);
        authorizationService.checkAccessToComment(comment, auth);

        commentService.deleteComment(id);
        log.info("Comment with ID {} deleted successfully", id);

        return ResponseEntity.noContent().build();
    }
}

