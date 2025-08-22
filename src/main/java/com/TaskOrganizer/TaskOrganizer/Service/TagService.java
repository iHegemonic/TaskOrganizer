package com.TaskOrganizer.TaskOrganizer.Service;

import com.TaskOrganizer.TaskOrganizer.entity.Tag;
import com.TaskOrganizer.TaskOrganizer.entity.User;

import java.util.List;
import java.util.Optional;

public interface TagService {
    Tag createTag(Tag tag);
    Tag getTagById(Long id);
    Optional<Tag> getTagByName(String name);
    List<Tag> getAllTags();
    List<Tag>getAllForUser(User user, boolean isAdmin);
    Tag findOrCreateForUser(String name, User owner);
    void deleteTag(Long id);
    void deleteOwnedTag(Long tagId, User requester, boolean isAdmin);
}
