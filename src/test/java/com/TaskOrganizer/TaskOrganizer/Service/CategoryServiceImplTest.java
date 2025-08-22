package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.dto.CategoryRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.CategoryResponseDTO;
import com.TaskOrganizer.TaskOrganizer.entity.Category;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.mapper.CategoryMapper;
import com.TaskOrganizer.TaskOrganizer.repository.CategoryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private UserService userService;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).username("john").build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createCategory_WithEntity_SavesAndReturns() {
        Category toSave = Category.builder().name("Work").description("desc").user(user).build();
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        Category saved = categoryService.createCategory(toSave);

        assertNotNull(saved.getId());
        assertEquals("Work", saved.getName());
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void createCategory_WithDTO_SetsCurrentUserAndMapsBack() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("john");
        SecurityContext sc = mock(SecurityContext.class);
        when(sc.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(sc);

        CategoryRequestDTO dto = CategoryRequestDTO.builder()
                .name("Home")
                .description("stuff")
                .build();

        Category mappedEntity = Category.builder()
                .name("Home")
                .description("stuff")
                .build();

        Category savedEntity = Category.builder()
                .id(42L)
                .name("Home")
                .description("stuff")
                .user(user)
                .build();

        CategoryResponseDTO mappedDto = CategoryResponseDTO.builder()
                .id(42L)
                .name("Home")
                .userId(1L)
                .build();

        when(categoryMapper.toEntity(dto)).thenReturn(mappedEntity);
        when(userService.getUserByUsername("john")).thenReturn(user);
        when(categoryRepository.save(any(Category.class))).thenReturn(savedEntity);
        when(categoryMapper.toDto(savedEntity)).thenReturn(mappedDto);

        CategoryResponseDTO result = categoryService.createCategory(dto);

        assertNotNull(result);
        assertEquals(42L, result.getId());
        assertEquals("Home", result.getName());
        assertEquals(1L, result.getUserId());
        verify(categoryRepository).save(any(Category.class));
        verify(userService).getUserByUsername("john");
        verify(categoryMapper).toEntity(dto);
        verify(categoryMapper).toDto(savedEntity);
    }

    @Test
    void getCategoryById_Found() {
        Category cat = Category.builder().id(7L).name("X").user(user).build();
        when(categoryRepository.findById(7L)).thenReturn(Optional.of(cat));

        Category result = categoryService.getCategoryById(7L);

        assertEquals(7L, result.getId());
        assertEquals("X", result.getName());
    }

    @Test
    void getCategoryById_NotFound_Throws() {
        when(categoryRepository.findById(123L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> categoryService.getCategoryById(123L));
    }

    @Test
    void getAllForUser_AdminTrue_ReturnsAll() {
        Category c = Category.builder().id(1L).name("A").user(user).build();
        when(categoryRepository.findAll()).thenReturn(List.of(c));

        List<Category> list = categoryService.getAllForUser(user, true);

        assertEquals(1, list.size());
        assertEquals("A", list.get(0).getName());
    }

    @Test
    void getAllForUser_AdminFalse_ReturnsOwners() {
        Category c = Category.builder().id(2L).name("B").user(user).build();
        when(categoryRepository.findByUser(user)).thenReturn(List.of(c));

        List<Category> list = categoryService.getAllForUser(user, false);

        assertEquals(1, list.size());
        assertEquals("B", list.get(0).getName());
    }
}

