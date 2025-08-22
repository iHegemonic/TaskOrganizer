package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Role;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RoleServiceImplTest {

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private RoleServiceImpl roleService;

    private Role roleUser;
    private Role roleAdmin;

    @BeforeEach
    void setUp() {
        roleUser = Role.builder().id(1L).name("USER").build();
        roleAdmin = Role.builder().id(2L).name("ADMIN").build();
    }

    @Test
    void createRole_ShouldSaveAndReturnRole() {
        when(roleRepository.save(roleUser)).thenReturn(roleUser);

        Role result = roleService.createRole(roleUser);

        assertThat(result).isEqualTo(roleUser);
        verify(roleRepository, times(1)).save(roleUser);
    }

    @Test
    void getRoleById_ShouldReturnRole_WhenExists() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(roleUser));

        Role result = roleService.getRoleById(1L);

        assertThat(result).isEqualTo(roleUser);
        verify(roleRepository).findById(1L);
    }

    @Test
    void getRoleById_ShouldThrow_WhenNotFound() {
        when(roleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roleService.getRoleById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Role not found");

        verify(roleRepository).findById(99L);
    }

    @Test
    void getRoleByName_ShouldReturnRole_WhenExists() {
        when(roleRepository.findByName("ADMIN")).thenReturn(Optional.of(roleAdmin));

        Optional<Role> result = roleService.getRoleByName("ADMIN");

        assertThat(result).isPresent().contains(roleAdmin);
        verify(roleRepository).findByName("ADMIN");
    }

    @Test
    void getRoleByName_ShouldReturnEmpty_WhenNotFound() {
        when(roleRepository.findByName("MANAGER")).thenReturn(Optional.empty());

        Optional<Role> result = roleService.getRoleByName("MANAGER");

        assertThat(result).isEmpty();
        verify(roleRepository).findByName("MANAGER");
    }

    @Test
    void getAllRoles_ShouldReturnListOfRoles() {
        when(roleRepository.findAll()).thenReturn(Arrays.asList(roleUser, roleAdmin));

        List<Role> result = roleService.getAllRoles();

        assertThat(result).hasSize(2).contains(roleUser, roleAdmin);
        verify(roleRepository).findAll();
    }

    @Test
    void deleteRole_ShouldDelete_WhenExists() {
        when(roleRepository.existsById(1L)).thenReturn(true);

        roleService.deleteRole(1L);

        verify(roleRepository).existsById(1L);
        verify(roleRepository).deleteById(1L);
    }

    @Test
    void deleteRole_ShouldThrow_WhenNotFound() {
        when(roleRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> roleService.deleteRole(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Role not found");

        verify(roleRepository).existsById(99L);
        verify(roleRepository, never()).deleteById(anyLong());
    }
}
