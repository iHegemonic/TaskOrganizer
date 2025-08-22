package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.CommentRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CommentResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Comment;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.springframework.stereotype.Component;

@Component
public class CommentMapper {

    public Comment toEntity(CommentRequestDTO dto, User user, Task task) {
        return Comment.builder()
                .text(dto.getText())

                .user(user)
                .task(task)
                .build();
    }


    public void updateEntity(CommentRequestDTO dto, Comment target) {
        target.setText(dto.getText());

    }


    public CommentResponseDTO toDto(Comment comment) {
        Long userId = (comment.getUser() != null) ? comment.getUser().getId() : null;
        Long taskId = (comment.getTask() != null) ? comment.getTask().getId() : null;

        return CommentResponseDTO.builder()
                .id(comment.getId())
                .text(comment.getText())
                .createdAt(comment.getCreatedAt())
                .userId(userId)
                .taskId(taskId)
                .build();
    }
}
