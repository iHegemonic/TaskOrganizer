package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.RoleRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.RoleResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import org.springframework.stereotype.Component;

@Component
public class RoleMapper {

    public Role toEntity(RoleRequestDTO dto) {
        if (dto == null) {
            return null;
        }
        return Role.builder()
                .name(dto.getName())
                .build();
    }

    public RoleResponseDTO toDto(Role role) {
        if (role == null) {
            return null;
        }
        return RoleResponseDTO.builder()
                .id(role.getId())
                .name(role.getName())
                .build();
    }
}
