package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.dto.UserRegistrationDTO;
import com.TaskOrganizer.TaskOrganizer.entity.User;

import java.util.List;

public interface UserService {
    User createUser(User user);
    User getUserById(Long id);
    User getUserByUsername(String username);
    List<User> getAllUsers();
    void register(UserRegistrationDTO dto);
    boolean usernameExists(String username);
    boolean emailExists(String email);
    void deleteUser(Long id);
}
