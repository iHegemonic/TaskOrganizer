package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.TagRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TagResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class TagMapperTest {

    private TagMapper mapper;

    @BeforeEach
    void init() {
        mapper = new TagMapper();
    }

    @Test
    void toEntity_shouldReturnNull_whenDtoIsNull() {
        Tag result = mapper.toEntity(null);
        assertThat(result).isNull();
    }

    @Test
    void toEntity_shouldMapName() {
        TagRequestDTO dto = TagRequestDTO.builder().name("urgent").build();

        Tag result = mapper.toEntity(dto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("urgent");
    }

    @Test
    void toEntityWithOwner_shouldAttachUser() {
        User owner = User.builder().id(1L).username("john").build();
        TagRequestDTO dto = TagRequestDTO.builder().name("backend").build();

        Tag result = mapper.toEntity(dto, owner);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("backend");
        assertThat(result.getUser()).isSameAs(owner);
    }

    @Test
    void updateEntity_shouldDoNothing_whenDtoOrTargetIsNull() {
        Tag tag = Tag.builder().name("old").build();

        mapper.updateEntity(null, tag);
        assertThat(tag.getName()).isEqualTo("old");

        mapper.updateEntity(TagRequestDTO.builder().name("new").build(), null);
    }

    @Test
    void updateEntity_shouldOverwriteName() {
        Tag tag = Tag.builder().name("old").build();
        TagRequestDTO dto = TagRequestDTO.builder().name("new").build();

        mapper.updateEntity(dto, tag);

        assertThat(tag.getName()).isEqualTo("new");
    }

    @Test
    void toDto_shouldReturnNull_whenTagIsNull() {
        TagResponseDTO result = mapper.toDto(null);
        assertThat(result).isNull();
    }

    @Test
    void toDto_shouldMapIdAndName() {
        Tag tag = Tag.builder().id(2L).name("api").build();

        TagResponseDTO result = mapper.toDto(tag);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getName()).isEqualTo("api");
    }
}
