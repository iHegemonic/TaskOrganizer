package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.mapper.CommentMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Comment;
import com.TaskOrganizer.TaskOrganizer.repository.CommentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class CommentServiceImpl implements CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private CommentMapper commentMapper;

    @Override
    @Transactional
    public Comment createComment(Comment comment) {
        log.info("Creating comment for taskId={}", comment.getTask().getId());

        if (comment.getCreatedAt() == null) {
            comment.setCreatedAt(LocalDateTime.now());
            log.debug("No createdAt provided, defaulting to now={}", comment.getCreatedAt());
        }

        Comment saved = commentRepository.save(comment);
        log.info("Comment created id={}", saved.getId());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Comment getCommentById(Long id) {
        log.info("Fetching comment id={}", id);

        return commentRepository.findById(id)
                .map(c -> {
                    log.debug("Comment found id={}", id);
                    return c;
                })
                .orElseThrow(() -> {
                    log.warn("Comment not found id={}", id);
                    return new NotFoundException("Comment with ID " + id + " not found");
                });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Comment> getCommentsByTaskId(Long taskId) {
        log.info("Fetching comments for taskId={}", taskId);
        List<Comment> result = commentRepository.findAllByTaskIdOrderByCreatedAtAsc(taskId);
        log.debug("Found {} comments for taskId={}", result.size(), taskId);
        return result;
    }

    @Override
    @Transactional
    public Comment updateComment(Long id, String newText) {
        log.info("Updating comment id={} with new text", id);

        Comment comment = getCommentById(id);
        comment.setText(newText);
        Comment updated = commentRepository.save(comment);

        log.info("Comment updated id={}", updated.getId());
        return updated;
    }

    @Override
    @Transactional
    public void deleteComment(Long id) {
        log.info("Deleting comment id={}", id);

        if (!commentRepository.existsById(id)) {
            log.warn("Attempted to delete non-existent comment id={}", id);
            throw new NotFoundException("Comment with ID: " + id + " not found");
        }

        commentRepository.deleteById(id);
        log.info("Comment deleted id={}", id);
    }
}
