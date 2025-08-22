package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.dto.UserRegistrationDTO;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.repository.RoleRepository;
import com.TaskOrganizer.TaskOrganizer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final RoleService roleService;

    @Override
    @Transactional
    public User createUser(User user) {
        log.info("Creating user username={}", user.getUsername());

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        Set<Role> roles = new HashSet<>();

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> {
                    log.error("ROLE_USER not found in DB");
                    return new RuntimeException("ROLE_USER not found");
                });
        roles.add(userRole);

        if ("admin".equalsIgnoreCase(user.getUsername())) {
            Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                    .orElseThrow(() -> {
                        log.error("ROLE_ADMIN not found in DB");
                        return new RuntimeException("ROLE_ADMIN not found");
                    });
            roles.add(adminRole);
            log.info("Admin role assigned to user username={}", user.getUsername());
        }

        user.setRoles(roles);
        User saved = userRepository.save(user);

        log.info("User created id={} username={}", saved.getId(), saved.getUsername());
        return saved;
    }

    @Override
    @Transactional
    public void register(UserRegistrationDTO dto) {
        log.info("Registering new user username={} email={}", dto.getUsername(), dto.getEmail());

        if (userRepository.existsByUsername(dto.getUsername())) {
            log.warn("Username already exists: {}", dto.getUsername());
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            log.warn("Email already exists: {}", dto.getEmail());
            throw new IllegalArgumentException("Email already exists");
        }

        String encoded = passwordEncoder.encode(dto.getPassword());

        User user = User.builder()
                .username(dto.getUsername())
                .email(dto.getEmail())
                .password(encoded)
                .build();

        Role roleUser = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> {
                    log.error("Default role ROLE_USER not configured");
                    return new IllegalArgumentException("Default role ROLE_USER not configured");
                });
        user.getRoles().add(roleUser);

        try {
            User saved = userRepository.save(user);
            log.info("User registered successfully id={} username={}", saved.getId(), saved.getUsername());
        } catch (DataIntegrityViolationException ex) {
            log.error("Data integrity violation while registering user username={} email={}",
                    dto.getUsername(), dto.getEmail(), ex);
            throw new IllegalArgumentException("Username or email already exists");
        }
    }

    @Override
    public boolean usernameExists(String username) {
        log.debug("Checking if username exists: {}", username);
        return userRepository.existsByUsername(username);
    }

    @Override
    public boolean emailExists(String email) {
        log.debug("Checking if email exists: {}", email);
        return userRepository.existsByEmail(email);
    }

    @Override
    public User getUserById(Long id) {
        log.info("Fetching user by id={}", id);

        return userRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("User not found id={}", id);
                    return new NotFoundException("User not found");
                });
    }

    @Override
    public User getUserByUsername(String username) {
        log.info("Fetching user by username={}", username);

        return userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("User not found username={}", username);
                    return new NotFoundException("User not found");
                });
    }

    @Override
    public List<User> getAllUsers() {
        log.info("Fetching all users");
        List<User> users = userRepository.findAll();
        log.debug("Fetched {} users", users.size());
        return users;
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        log.info("Deleting user id={}", id);
        if (!userRepository.existsById(id)) {
            log.warn("Attempted to delete non-existent user id={}", id);
            throw new NotFoundException("User not found");
        }
        userRepository.deleteById(id);
        log.info("User deleted id={}", id);
    }
}
