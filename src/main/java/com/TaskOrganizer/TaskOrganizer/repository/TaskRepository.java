package com.TaskOrganizer.TaskOrganizer.repository;

import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    @Override
    @EntityGraph(attributePaths = {"tags", "category"})
    List<Task> findAll();

    @EntityGraph(attributePaths = {"tags", "category"})
    List<Task> findByUser(User user);

    List<Task> findAllByTags_Id(Long tagId);

    @EntityGraph(attributePaths = {"tags", "category"})
    List<Task> findByTitleContainingIgnoreCase(String titlePart);

    @EntityGraph(attributePaths = {"tags", "category"})
    List<Task> findByUserAndTitleContainingIgnoreCase(User user, String titlePart);

    @EntityGraph(attributePaths = {"tags", "category"})
    List<Task> findByCategory(Category category);

}
