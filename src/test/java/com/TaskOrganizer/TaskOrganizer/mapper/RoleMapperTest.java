package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.RoleRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.RoleResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class RoleMapperTest {

    private RoleMapper mapper;

    @BeforeEach
    void init() {
        mapper = new RoleMapper();
    }

    @Test
    void toEntity_shouldReturnNull_whenDtoIsNull() {
        Role result = mapper.toEntity(null);
        assertThat(result).isNull();
    }

    @Test
    void toEntity_shouldMapName() {
        RoleRequestDTO dto = RoleRequestDTO.builder().name("ADMIN").build();

        Role result = mapper.toEntity(dto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("ADMIN");
    }

    @Test
    void toDto_shouldReturnNull_whenRoleIsNull() {
        RoleResponseDTO result = mapper.toDto(null);
        assertThat(result).isNull();
    }

    @Test
    void toDto_shouldMapIdAndName() {
        Role role = Role.builder().id(1L).name("USER").build();

        RoleResponseDTO result = mapper.toDto(role);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("USER");
    }
}
