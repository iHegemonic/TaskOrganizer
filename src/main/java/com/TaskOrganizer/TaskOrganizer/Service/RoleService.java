package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Role;

import java.util.List;
import java.util.Optional;

public interface RoleService {
    Role createRole(Role role);
    Role getRoleById(Long id);
    Optional<Role> getRoleByName(String name);
    List<Role> getAllRoles();
    void deleteRole(Long id);
}
