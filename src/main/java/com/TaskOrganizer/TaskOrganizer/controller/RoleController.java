package com.TaskOrganizer.TaskOrganizer.controller;

import com.TaskOrganizer.TaskOrganizer.Service.RoleService;
import com.TaskOrganizer.TaskOrganizer.dto.RoleRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.RoleResponseDTO;
import com.TaskOrganizer.TaskOrganizer.mapper.RoleMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    @Autowired
    private RoleService roleService;

    @Autowired
    private RoleMapper roleMapper;

    @PostMapping
    public ResponseEntity<RoleResponseDTO> createRole(
            @Valid @RequestBody RoleRequestDTO dto
    ) {
        log.info("Request to create role: {}", dto.getName());

        Role entity = roleMapper.toEntity(dto);
        Role saved = roleService.createRole(entity);

        log.info("Role created with ID: {}", saved.getId());

        RoleResponseDTO response = roleMapper.toDto(saved);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<RoleResponseDTO>> getAllRoles() {
        log.info("Request to list all roles");

        List<Role> roles = roleService.getAllRoles();

        List<RoleResponseDTO> result = new ArrayList<>();
        for (Role r : roles) {
            result.add(roleMapper.toDto(r));
        }

        log.info("Returning {} roles", result.size());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleResponseDTO> getRoleById(@PathVariable Long id) {
        log.info("Request to fetch role by ID: {}", id);

        Role role = roleService.getRoleById(id);
        RoleResponseDTO dto = roleMapper.toDto(role);

        log.info("Role with ID {} retrieved", id);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/by-name")
    public ResponseEntity<RoleResponseDTO> getRoleByName(@RequestParam String name) {
        log.info("Request to fetch role by name: {}", name);

        Optional<Role> maybeRole = roleService.getRoleByName(name);
        if (maybeRole.isPresent()) {
            RoleResponseDTO dto = roleMapper.toDto(maybeRole.get());
            log.info("Role '{}' found with ID {}", name, maybeRole.get().getId());
            return ResponseEntity.ok(dto);
        } else {
            log.warn("Role '{}' not found", name);
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRole(@PathVariable Long id) {
        log.info("Request to delete role with ID: {}", id);

        roleService.deleteRole(id);

        log.info("Role with ID {} deleted", id);
        return ResponseEntity.noContent().build();
    }
}
