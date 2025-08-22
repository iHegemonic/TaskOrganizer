package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;

import java.util.List;

public interface TaskService {
    Task createTask(Task task);
    Task getTaskById(Long id);
    List<Task> getTasksByUser(User user);
    List<Task> getTasksByCategory(Category category);
    List<Task> getAllTasks();
    Task updateTask(Long id, Task updateTask);
    void deleteTask(Long id);
    List<Task> searchTask(String q, boolean isAdmin, User currentUser);
}
