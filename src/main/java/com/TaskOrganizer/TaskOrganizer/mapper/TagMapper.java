package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.TagRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TagResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.springframework.stereotype.Component;

@Component
public class TagMapper {


    public Tag toEntity(TagRequestDTO dto) {
        if (dto == null) return null;
        return Tag.builder()
                .name(dto.getName())
                .build();
    }

    public Tag toEntity(TagRequestDTO dto, User owner) {
        if (dto == null) return null;
        Tag tag = toEntity(dto);
        tag.setUser(owner);
        return tag;
    }

    public void updateEntity(TagRequestDTO dto, Tag target) {
        if (dto == null || target == null) return;
        target.setName(dto.getName());
    }


    public TagResponseDTO toDto(Tag tag) {
        if (tag == null) return null;
        return TagResponseDTO.builder()
                .id(tag.getId())
                .name(tag.getName())
                .build();
    }
}
