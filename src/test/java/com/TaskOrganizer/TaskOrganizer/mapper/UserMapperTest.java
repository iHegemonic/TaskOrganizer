package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.UserRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.UserResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.assertj.core.api.Assertions.assertThat;


public class UserMapperTest {

    private UserMapper mapper;

    @BeforeEach
    void init() {
        mapper = new UserMapper();
    }

    @Test
    void toEntity_shouldReturnNull_whenDtoIsNull() {
        User result = mapper.toEntity(null);
        assertThat(result).isNull();
    }

    @Test
    void toEntity_shouldMapFieldsCorrectly() {
        UserRequestDTO dto = UserRequestDTO.builder()
                .username("john")
                .email("john@example.com")
                .password("secret")
                .build();

        User result = mapper.toEntity(dto);

        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("john");
        assertThat(result.getEmail()).isEqualTo("john@example.com");
        assertThat(result.getPassword()).isEqualTo("secret");
    }

    @Test
    void toEntityWithEncodedPassword_shouldReturnNull_whenDtoIsNull() {
        User result = mapper.toEntityWithEncodedPassword(null, "encoded");
        assertThat(result).isNull();
    }

    @Test
    void toEntityWithEncodedPassword_shouldUseProvidedEncodedPassword() {
        UserRequestDTO dto = UserRequestDTO.builder()
                .username("jane")
                .email("jane@example.com")
                .password("ignored")
                .build();

        User result = mapper.toEntityWithEncodedPassword(dto, "encoded123");

        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("jane");
        assertThat(result.getEmail()).isEqualTo("jane@example.com");
        assertThat(result.getPassword()).isEqualTo("encoded123");
    }

    @Test
    void updateEntity_shouldDoNothing_whenDtoIsNull() {
        User target = User.builder().username("old").email("old@example.com").build();

        mapper.updateEntity(null, target);

        assertThat(target.getUsername()).isEqualTo("old");
        assertThat(target.getEmail()).isEqualTo("old@example.com");
    }

    @Test
    void updateEntity_shouldDoNothing_whenTargetIsNull() {
        UserRequestDTO dto = UserRequestDTO.builder()
                .username("new")
                .email("new@example.com")
                .build();

        mapper.updateEntity(dto, null);
    }

    @Test
    void updateEntity_shouldOverwriteUsernameAndEmail() {
        User target = User.builder()
                .username("old")
                .email("old@example.com")
                .build();

        UserRequestDTO dto = UserRequestDTO.builder()
                .username("newname")
                .email("new@example.com")
                .build();

        mapper.updateEntity(dto, target);

        assertThat(target.getUsername()).isEqualTo("newname");
        assertThat(target.getEmail()).isEqualTo("new@example.com");
    }

    @Test
    void toDto_shouldReturnNull_whenUserIsNull() {
        UserResponseDTO dto = mapper.toDto(null);
        assertThat(dto).isNull();
    }

    @Test
    void toDto_shouldMapBasicFieldsAndEmptyRoles_whenNoRolesPresent() {
        User user = User.builder()
                .id(1L)
                .username("john")
                .email("john@example.com")
                .build();

        UserResponseDTO dto = mapper.toDto(user);

        assertThat(dto).isNotNull();
        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getUsername()).isEqualTo("john");
        assertThat(dto.getEmail()).isEqualTo("john@example.com");
        assertThat(dto.getRoles()).isEmpty();
    }

    @Test
    void toDto_shouldIncludeRoleNames_whenRolesPresent() {
        Role role1 = Role.builder().id(1L).name("ROLE_USER").build();
        Role role2 = Role.builder().id(2L).name("ROLE_ADMIN").build();

        User user = User.builder()
                .id(2L)
                .username("alice")
                .email("alice@example.com")
                .roles(Set.of(role1, role2))
                .build();

        UserResponseDTO dto = mapper.toDto(user);

        assertThat(dto.getRoles()).containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }
}
