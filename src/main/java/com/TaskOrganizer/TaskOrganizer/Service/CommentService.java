package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Comment;

import java.util.List;

public interface CommentService {
    Comment createComment(Comment comment);
    Comment getCommentById(Long id);
    List<Comment> getCommentsByTaskId(Long taskId);
    Comment updateComment(Long id, String newText);
    void deleteComment(Long id);
}
