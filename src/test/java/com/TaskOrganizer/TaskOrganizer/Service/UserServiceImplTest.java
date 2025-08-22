package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.dto.UserRegistrationDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.repository.RoleRepository;
import com.TaskOrganizer.TaskOrganizer.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;


public class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private RoleService roleService;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private Role userRole;
    private Role adminRole;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        userRole = Role.builder().id(1L).name("ROLE_USER").build();
        adminRole = Role.builder().id(2L).name("ROLE_ADMIN").build();

        user = User.builder()
                .id(1L)
                .username("john")
                .email("john@example.com")
                .password("password")
                .roles(new HashSet<>())
                .build();
    }

    @Test
    void createUser_ShouldEncodePassword_AndAssignUserRole() {
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = userService.createUser(user);

        assertThat(saved.getPassword()).isEqualTo("encoded");
        assertThat(saved.getRoles()).extracting(Role::getName).contains("ROLE_USER");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUser_ShouldAssignAdminRole_WhenUsernameIsAdmin() {
        user.setUsername("admin");

        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(userRole));
        when(roleRepository.findByName("ROLE_ADMIN")).thenReturn(Optional.of(adminRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = userService.createUser(user);

        assertThat(saved.getRoles()).extracting(Role::getName)
                .contains("ROLE_USER", "ROLE_ADMIN");
    }

    @Test
    void register_ShouldSaveNewUser_WhenUsernameAndEmailUnique() {
        UserRegistrationDTO dto = UserRegistrationDTO.builder()
                .username("newuser")
                .email("new@example.com")
                .password("secret")
                .confirmPassword("secret")
                .build();

        when(userRepository.existsByUsername(dto.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(dto.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(userRole));

        userService.register(dto);

        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_ShouldThrow_WhenUsernameExists() {
        UserRegistrationDTO dto = UserRegistrationDTO.builder()
                .username("existing")
                .email("test@example.com")
                .password("secret")
                .confirmPassword("secret")
                .build();

        when(userRepository.existsByUsername(dto.getUsername())).thenReturn(true);

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username already exists");
    }

    @Test
    void register_ShouldThrow_WhenEmailExists() {
        UserRegistrationDTO dto = UserRegistrationDTO.builder()
                .username("newuser")
                .email("existing@example.com")
                .password("secret")
                .confirmPassword("secret")
                .build();

        when(userRepository.existsByUsername(dto.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(dto.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email already exists");
    }

    @Test
    void register_ShouldThrow_WhenSaveFailsDueToConstraint() {
        UserRegistrationDTO dto = UserRegistrationDTO.builder()
                .username("newuser")
                .email("new@example.com")
                .password("secret")
                .confirmPassword("secret")
                .build();

        when(userRepository.existsByUsername(dto.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(dto.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("constraint"));

        assertThatThrownBy(() -> userService.register(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username or email already exists");
    }

    @Test
    void getUserById_ShouldReturnUser_WhenExists() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User found = userService.getUserById(1L);

        assertThat(found.getUsername()).isEqualTo("john");
    }

    @Test
    void getUserById_ShouldThrow_WhenNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");
    }

    @Test
    void getUserByUsername_ShouldReturnUser_WhenExists() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        User found = userService.getUserByUsername("john");

        assertThat(found.getEmail()).isEqualTo("john@example.com");
    }

    @Test
    void getUserByUsername_ShouldThrow_WhenNotFound() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserByUsername("john"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User not found");
    }

    @Test
    void usernameExists_ShouldReturnTrue_WhenRepositorySaysSo() {
        when(userRepository.existsByUsername("john")).thenReturn(true);

        assertThat(userService.usernameExists("john")).isTrue();
    }

    @Test
    void emailExists_ShouldReturnTrue_WhenRepositorySaysSo() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThat(userService.emailExists("john@example.com")).isTrue();
    }

    @Test
    void getAllUsers_ShouldReturnListOfUsers() {
        when(userRepository.findAll()).thenReturn(List.of(user));

        List<User> users = userService.getAllUsers();

        assertThat(users).hasSize(1);
        assertThat(users.get(0).getUsername()).isEqualTo("john");
    }

    @Test
    void deleteUser_ShouldDelete_WhenUserExists() {
        when(userRepository.existsById(1L)).thenReturn(true);
        doNothing().when(userRepository).deleteById(1L);

        userService.deleteUser(1L);

        verify(userRepository).deleteById(1L);
    }
}
