package com.TaskOrganizer.TaskOrganizer.repository;

import com.TaskOrganizer.TaskOrganizer.entity.Comment;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByTaskId(Long taskId);
    List<Comment> findAllByTaskIdOrderByCreatedAtAsc(Long taskId);

}
