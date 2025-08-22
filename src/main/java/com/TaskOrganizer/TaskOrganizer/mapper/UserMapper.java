package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.UserRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.UserResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Role;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UserMapper {

    public User toEntity(UserRequestDTO dto) {
        if (dto == null) return null;

        return User.builder()
                .username(dto.getUsername())
                .email(dto.getEmail())
                .password(dto.getPassword())
                .build();
    }

    public User toEntityWithEncodedPassword(UserRequestDTO dto, String encodedPassword) {
        if (dto == null) return null;

        return User.builder()
                .username(dto.getUsername())
                .email(dto.getEmail())
                .password(encodedPassword)
                .build();
    }

    public void updateEntity(UserRequestDTO dto, User target) {
        if (dto == null || target == null) return;

        target.setUsername(dto.getUsername());
        target.setEmail(dto.getEmail());

    }

    public UserResponseDTO toDto(User user) {
        if (user == null) return null;

        List<String> roleNames = new ArrayList<>();
        if (user.getRoles() != null) {
            for (Role r : user.getRoles()) {
                if (r != null && r.getName() != null) {
                    roleNames.add(r.getName());
                }
            }
        }

        return UserResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .roles(roleNames)
                .build();
    }
}
