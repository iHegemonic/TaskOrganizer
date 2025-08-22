package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.exception.NotFoundException;
import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import com.TaskOrganizer.TaskOrganizer.repository.TagRepository;
import com.TaskOrganizer.TaskOrganizer.repository.TaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class TagServiceImpl implements TagService {

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private TaskRepository taskRepository;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        return userService.getUserByUsername(username);
    }

    @Override
    @Transactional
    public Tag createTag(Tag tag) {
        if (tag == null || tag.getName() == null || tag.getName().isBlank()) {
            throw new IllegalArgumentException("Tag name is required");
        }

        if (tag.getUser() == null) {
            tag.setUser(currentUser());
        }
        Long ownerId = tag.getUser() != null ? tag.getUser().getId() : null;
        if (ownerId == null) {
            throw new IllegalArgumentException("Tag owner is required");
        }

        String normalized = normalizeName(tag.getName());
        tag.setName(normalized);

        Optional<Tag> existing = tagRepository.findByNameAndUserId(normalized, ownerId);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("A tag with this name already exists for the user");
        }

        return tagRepository.save(tag);
    }

    @Override
    @Transactional(readOnly = true)
    public Tag getTagById(Long id) {
        return tagRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Tag with ID: " + id + ", not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Tag> getAllForUser(User user, boolean isAdmin) {
        if (user == null) throw new IllegalArgumentException("User is required");
        return isAdmin ? tagRepository.findAll()
                : tagRepository.findByUser(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Tag> getTagByName(String name) {
        if (name == null) return Optional.empty();
        return tagRepository.findByName(normalizeName(name));
    }

    @Override
    @Transactional
    public Tag findOrCreateForUser(String name, User owner) {
        if (owner == null) throw new IllegalArgumentException("Owner user is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tag name is required");

        String clean = normalizeName(name);

        return tagRepository.findByNameAndUserId(clean, owner.getId())
                .orElseGet(() -> tagRepository.save(Tag.builder()
                        .name(clean)
                        .user(owner)
                        .build()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Tag> getAllTags() {
        return tagRepository.findAll();
    }

    @Override
    @Transactional
    public void deleteOwnedTag(Long tagId, User requester, boolean isAdmin) {
        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new NotFoundException("Tag not found: " + tagId));

        if (!isAdmin && (tag.getUser() == null || !Objects.equals(tag.getUser().getId(), requester.getId()))) {
            throw new org.springframework.security.access.AccessDeniedException("Not your tag");
        }

        List<Task> tasksWithTag = taskRepository.findAllByTags_Id(tagId);
        for (Task t : tasksWithTag) {
            if (t.getTags() != null) {
                t.getTags().removeIf(tt -> Objects.equals(tt.getId(), tagId));
            }
        }
        taskRepository.saveAll(tasksWithTag);

        tagRepository.delete(tag);
    }

    @Override
    @Transactional
    public void deleteTag(Long id) {
        if (!tagRepository.existsById(id)) {
            throw new NotFoundException("Tag with ID: " + id + ", not found");
        }
        tagRepository.deleteById(id);
    }

    private String normalizeName(String raw) {
        if (raw == null) return null;
        return raw.trim().replaceAll("\\s+", " ");
    }
}

