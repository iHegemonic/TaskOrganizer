package com.TaskOrganizer.TaskOrganizer.repository;

import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByUser(User user);
    List<Category> findAllByOrderByNameAsc();
}
