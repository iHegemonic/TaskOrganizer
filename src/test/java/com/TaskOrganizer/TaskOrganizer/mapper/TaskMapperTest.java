package com.TaskOrganizer.TaskOrganizer.mapper;

import com.TaskOrganizer.TaskOrganizer.dto.TaskRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TaskResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TaskMapperTest {

    private TaskMapper mapper;

    @BeforeEach
    void init() {
        mapper = new TaskMapper();
    }

    @Test
    void toEntity_shouldReturnNull_whenDtoIsNull() {
        Task result = mapper.toEntity(null, null, null, null);
        assertThat(result).isNull();
    }

    @Test
    void toEntity_shouldMapAllFields_andUseProvidedAssociations() {
        User user = User.builder().id(10L).username("john").build();
        Category category = Category.builder().id(5L).name("Work").build();
        List<Tag> tags = List.of(
                Tag.builder().id(1L).name("urgent").build(),
                Tag.builder().id(2L).name("backend").build()
        );

        TaskRequestDTO dto = TaskRequestDTO.builder()
                .title("Implement feature")
                .description("Add new endpoints")
                .deadline(LocalDate.now().plusDays(3))
                .priority("HIGH")
                .status("OPEN")
                .build();

        Task result = mapper.toEntity(dto, user, category, tags);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isNull();
        assertThat(result.getTitle()).isEqualTo("Implement feature");
        assertThat(result.getDescription()).isEqualTo("Add new endpoints");
        assertThat(result.getDeadline()).isEqualTo(dto.getDeadline());
        assertThat(result.getPriority()).isEqualTo("HIGH");
        assertThat(result.getStatus()).isEqualTo("OPEN");
        assertThat(result.getUser()).isSameAs(user);
        assertThat(result.getCategory()).isSameAs(category);
        assertThat(result.getTags()).containsExactlyElementsOf(tags);
    }

    @Test
    void toEntity_shouldHandleNullTags_asEmptyList() {
        User user = User.builder().id(1L).username("u").build();
        Category category = Category.builder().id(2L).name("Cat").build();

        TaskRequestDTO dto = TaskRequestDTO.builder()
                .title("T")
                .deadline(LocalDate.now().plusDays(1))
                .build();

        Task result = mapper.toEntity(dto, user, category, null);

        assertThat(result).isNotNull();
        assertThat(result.getTags()).isNotNull();
        assertThat(result.getTags()).isEmpty();
    }

    @Test
    void toEntity_shouldAllowNullCategory() {
        User user = User.builder().id(1L).username("u").build();
        TaskRequestDTO dto = TaskRequestDTO.builder()
                .title("No category")
                .build();

        Task result = mapper.toEntity(dto, user, null, new ArrayList<>());

        assertThat(result.getCategory()).isNull();
    }

    @Test
    void merge_shouldDoNothing_whenTargetOrDtoIsNull() {
        Task target = Task.builder().title("old").build();
        mapper.merge(null, TaskRequestDTO.builder().title("new").build(), null, null);
        mapper.merge(target, null, null, null);
        assertThat(target.getTitle()).isEqualTo("old");
    }

    @Test
    void merge_shouldOverwriteScalarFields_andReplaceAssociations() {
        Task target = Task.builder()
                .title("old title")
                .description("old desc")
                .deadline(LocalDate.now().plusDays(10))
                .priority("LOW")
                .status("OLD")
                .category(Category.builder().id(1L).name("OldCat").build())
                .tags(new ArrayList<>(List.of(Tag.builder().id(1L).name("oldTag").build())))
                .build();

        TaskRequestDTO patch = TaskRequestDTO.builder()
                .title("new title")
                .description("new desc")
                .deadline(LocalDate.now().plusDays(2))
                .priority("HIGH")
                .status("OPEN")
                .build();

        Category newCategory = Category.builder().id(2L).name("NewCat").build();
        List<Tag> newTags = List.of(Tag.builder().id(2L).name("t1").build(), Tag.builder().id(3L).name("t2").build());

        mapper.merge(target, patch, newCategory, newTags);

        assertThat(target.getTitle()).isEqualTo("new title");
        assertThat(target.getDescription()).isEqualTo("new desc");
        assertThat(target.getDeadline()).isEqualTo(patch.getDeadline());
        assertThat(target.getPriority()).isEqualTo("HIGH");
        assertThat(target.getStatus()).isEqualTo("OPEN");
        assertThat(target.getCategory()).isSameAs(newCategory);
        assertThat(target.getTags()).containsExactlyElementsOf(newTags);
    }

    @Test
    void merge_shouldClearCategory_whenProvidedCategoryIsNull() {
        Task target = Task.builder()
                .title("t")
                .category(Category.builder().id(1L).name("Keep?").build())
                .build();

        TaskRequestDTO patch = TaskRequestDTO.builder().title("t2").build();

        mapper.merge(target, patch, null, new ArrayList<>());

        assertThat(target.getCategory()).isNull();
    }

    @Test
    void merge_shouldReplaceTagsWithEmptyList_whenProvidedTagsIsNull() {
        Task target = Task.builder()
                .title("t")
                .tags(new ArrayList<>(List.of(Tag.builder().id(9L).name("old").build())))
                .build();

        TaskRequestDTO patch = TaskRequestDTO.builder().title("t2").build();

        mapper.merge(target, patch, null, null);

        assertThat(target.getTags()).isNotNull();
        assertThat(target.getTags()).isEmpty();
    }

    @Test
    void toDto_shouldReturnNull_whenTaskIsNull() {
        TaskResponseDTO dto = mapper.toDto(null);
        assertThat(dto).isNull();
    }

    @Test
    void toDto_shouldMapBasicFields_andDerivedIds_andCategoryName() {
        User user = User.builder().id(7L).username("u").build();
        Category category = Category.builder().id(8L).name("Work").build();
        List<Tag> tags = List.of(Tag.builder().id(1L).name("urgent").build(), Tag.builder().id(2L).name("api").build());

        Task task = Task.builder()
                .id(100L)
                .title("Ship feature")
                .description("Finish implementation")
                .deadline(LocalDate.now().plusDays(1))
                .priority("HIGH")
                .status("OPEN")
                .user(user)
                .category(category)
                .tags(tags)
                .build();

        TaskResponseDTO dto = mapper.toDto(task);

        assertThat(dto.getId()).isEqualTo(100L);
        assertThat(dto.getTitle()).isEqualTo("Ship feature");
        assertThat(dto.getDescription()).isEqualTo("Finish implementation");
        assertThat(dto.getDeadline()).isEqualTo(task.getDeadline());
        assertThat(dto.getPriority()).isEqualTo("HIGH");
        assertThat(dto.getStatus()).isEqualTo("OPEN");
        assertThat(dto.getUserId()).isEqualTo(7L);
        assertThat(dto.getCategoryId()).isEqualTo(8L);
        assertThat(dto.getCategoryName()).isEqualTo("Work");
        assertThat(dto.getTags()).containsExactlyInAnyOrder("urgent", "api");
    }

    @Test
    void toDto_shouldHandleNullUserAndCategory_andSkipNullTagNames() {
        List<Tag> tags = new ArrayList<>();
        tags.add(Tag.builder().id(1L).name(null).build());
        tags.add(null);
        tags.add(Tag.builder().id(2L).name("keep").build());

        Task task = Task.builder()
                .id(11L)
                .title("T")
                .tags(tags)
                .build();

        TaskResponseDTO dto = mapper.toDto(task);

        assertThat(dto.getUserId()).isNull();
        assertThat(dto.getCategoryId()).isNull();
        assertThat(dto.getCategoryName()).isNull();
        assertThat(dto.getTags()).containsExactly("keep");
    }
}
