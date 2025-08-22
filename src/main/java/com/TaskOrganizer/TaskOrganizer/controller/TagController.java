package com.TaskOrganizer.TaskOrganizer.controller;

import com.TaskOrganizer.TaskOrganizer.Security.AuthorizationService;
import com.TaskOrganizer.TaskOrganizer.Service.TagService;
import com.TaskOrganizer.TaskOrganizer.Service.UserService;
import com.TaskOrganizer.TaskOrganizer.dto.TagRequestDTO;
import com.TaskOrganizer.TaskOrganizer.dto.TagResponseDTO;
import com.TaskOrganizer.TaskOrganizer.mapper.TagMapper;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/tags")
public class TagController {

    @Autowired
    private TagService tagService;

    @Autowired
    private UserService userService;

    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private AuthorizationService authorizationService;

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @GetMapping
    public ResponseEntity<List<TagResponseDTO>> getTags(Authentication auth) {
        log.info("Fetching tags for authenticated user: {}", auth.getName());

        String username = auth.getName();
        User user = userService.getUserByUsername(username);
        boolean isAdmin = hasAdminRole(auth);

        List<Tag> entities = tagService.getAllForUser(user, isAdmin);

        List<TagResponseDTO> tags = new ArrayList<>();
        for (Tag t : entities) {
            tags.add(tagMapper.toDto(t));
        }

        log.info("Returning {} tags for user {}", tags.size(), user.getUsername());
        return ResponseEntity.ok(tags);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<TagResponseDTO> createTag(
            @Valid @RequestBody TagRequestDTO dto,
            Authentication auth
    ) {
        log.info("Request to create tag: {}", dto.getName());

        String username = auth.getName();
        User user = userService.getUserByUsername(username);

        Tag tag = tagMapper.toEntity(dto);
        tag.setUser(user);

        Tag created = tagService.createTag(tag);
        log.info("Tag created with ID: {}", created.getId());

        TagResponseDTO response = tagMapper.toDto(created);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTag(
            @PathVariable Long id,
            Authentication auth
    ) {
        log.info("Request to delete tag with ID: {}", id);

        Tag tag = tagService.getTagById(id);
        authorizationService.checkAccessToUserResource(tag.getUser(), auth);

        tagService.deleteTag(id);
        log.info("Tag with ID {} deleted", id);

        return ResponseEntity.noContent().build();
    }

    private boolean hasAdminRole(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        for (GrantedAuthority a : authentication.getAuthorities()) {
            if ("ROLE_ADMIN".equals(a.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
