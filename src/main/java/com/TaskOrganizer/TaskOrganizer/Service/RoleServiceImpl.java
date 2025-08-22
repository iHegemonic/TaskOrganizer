package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import com.TaskOrganizer.TaskOrganizer.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public Role createRole(Role role) {
        log.info("Creating new role name={}", role.getName());
        Role saved = roleRepository.save(role);
        log.info("Role created id={}", saved.getId());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Role getRoleById(Long id) {
        log.info("Fetching role id={}", id);
        return roleRepository.findById(id)
                .map(r -> {
                    log.debug("Role found id={} name={}", r.getId(), r.getName());
                    return r;
                })
                .orElseThrow(() -> {
                    log.warn("Role not found id={}", id);
                    return new NotFoundException("Role not found");
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Role> getRoleByName(String name) {
        log.info("Fetching role by name={}", name);
        Optional<Role> result = roleRepository.findByName(name);
        if (result.isPresent()) {
            log.debug("Role found name={} id={}", name, result.get().getId());
        } else {
            log.warn("Role not found name={}", name);
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Role> getAllRoles() {
        log.info("Fetching all roles");
        List<Role> roles = roleRepository.findAll();
        log.debug("Fetched roles count={}", roles.size());
        return roles;
    }

    @Override
    @Transactional
    public void deleteRole(Long id) {
        log.info("Deleting role id={}", id);
        if (!roleRepository.existsById(id)) {
            log.warn("Attempted to delete non-existent role id={}", id);
            throw new NotFoundException("Role not found with ID: " + id);
        }
        roleRepository.deleteById(id);
        log.info("Role deleted id={}", id);
    }
}

