package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class CategoryMapperTest {
    private CategoryMapper mapper;

    @BeforeEach
    void init() {
        mapper = new CategoryMapper();
    }

    @Test
    void toEntity_mapsNameAndDescription() {
        CategoryRequestDTO dto = CategoryRequestDTO.builder()
                .name("Work")
                .description("Work related")
                .build();

        Category entity = mapper.toEntity(dto);

        assertThat(entity).isNotNull();
        assertThat(entity.getName()).isEqualTo("Work");
        assertThat(entity.getDescription()).isEqualTo("Work related");
        assertThat(entity.getUser()).isNull();
    }

    @Test
    void toEntity_withOwner_setsUser() {
        User owner = User.builder().id(10L).username("alice").build();
        CategoryRequestDTO dto = CategoryRequestDTO.builder()
                .name("Personal")
                .description("Home stuff")
                .build();

        Category entity = mapper.toEntity(dto, owner);

        assertThat(entity.getUser()).isNotNull();
        assertThat(entity.getUser().getId()).isEqualTo(10L);
        assertThat(entity.getName()).isEqualTo("Personal");
        assertThat(entity.getDescription()).isEqualTo("Home stuff");
    }

    @Test
    void updateEntity_overwritesFieldsInTarget() {
        Category target = Category.builder()
                .id(5L)
                .name("Old")
                .description("Old desc")
                .user(User.builder().id(1L).build())
                .build();

        CategoryRequestDTO dto = CategoryRequestDTO.builder()
                .name("New Name")
                .description("New Desc")
                .build();

        mapper.updateEntity(dto, target);

        assertThat(target.getId()).isEqualTo(5L);
        assertThat(target.getUser()).isNotNull();
        assertThat(target.getName()).isEqualTo("New Name");
        assertThat(target.getDescription()).isEqualTo("New Desc");
    }

    @Test
    void toDto_includesUserIdWhenUserPresent() {
        User owner = User.builder().id(7L).build();
        Category category = Category.builder()
                .id(3L)
                .name("Health")
                .user(owner)
                .description("Wellness")
                .build();

        CategoryResponseDTO dto = mapper.toDto(category);

        assertThat(dto.getId()).isEqualTo(3L);
        assertThat(dto.getName()).isEqualTo("Health");
        assertThat(dto.getUserId()).isEqualTo(7L);
    }

    @Test
    void toDto_setsNullUserIdWhenNoUser() {
        Category category = Category.builder()
                .id(11L)
                .name("Misc")
                .description("Various")
                .build();

        CategoryResponseDTO dto = mapper.toDto(category);

        assertThat(dto.getId()).isEqualTo(11L);
        assertThat(dto.getName()).isEqualTo("Misc");
        assertThat(dto.getUserId()).isNull();
    }
}
