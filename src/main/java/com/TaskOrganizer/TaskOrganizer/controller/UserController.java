package com.TaskOrganizer.TaskOrganizer.controller;

import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.UserRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.UserResponseDTO;
import com.TaskOrganizer.TaskOrganizer.mapper.UserMapper;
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
@RequestMapping("api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AuthorizationService authorizationService;

    @PostMapping
    public ResponseEntity<UserResponseDTO> createUser(
            @Valid @RequestBody UserRequestDTO requestDTO
    ) {
        log.info("Creating user with username: {}", requestDTO.getUsername());

        User entity = userMapper.toEntity(requestDTO);
        User created = userService.createUser(entity);

        log.info("User created with ID: {}", created.getId());

        UserResponseDTO response = userMapper.toDto(created);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        log.info("Request to fetch all users");

        List<User> users = userService.getAllUsers();

        List<UserResponseDTO> dtos = new ArrayList<>();
        for (User u : users) {
            dtos.add(userMapper.toDto(u));
        }

        log.info("Returning {} users", dtos.size());
        return ResponseEntity.ok(dtos);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(
            @PathVariable Long id,
            Authentication auth
    ) {
        log.info("Request to fetch user with ID: {}", id);

        User user = userService.getUserById(id);
        authorizationService.checkAccessToUserResource(user, auth);

        log.info("User with ID: {} found", id);

        UserResponseDTO dto = userMapper.toDto(user);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/by-username")
    public ResponseEntity<UserResponseDTO> getUserByUsername(@RequestBody String username) {
        log.info("Fetching user by username: {}", username);

        User user = userService.getUserByUsername(username);

        UserResponseDTO dto = userMapper.toDto(user);
        return ResponseEntity.ok(dto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        log.info("Request to delete user with ID: {}", id);

        userService.deleteUser(id);

        log.info("User with ID {} deleted", id);
        return ResponseEntity.noContent().build();
    }
}
