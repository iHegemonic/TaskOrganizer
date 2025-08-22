package com.TaskOrganizer.TaskOrganizer.Security;

import com.TaskOrganizer.TaskOrganizer.entity.Comment;
import com.TaskOrganizer.TaskOrganizer.entity.Task;
import com.TaskOrganizer.TaskOrganizer.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthorizationService {

    public void checkAccessToUserResource(User resourceOwner, Authentication auth) {
        if (isAdmin(auth)) return;

        if (!resourceOwner.getUsername().equals(auth.getName())) {
            throw new AccessDeniedException("Forbidden: you can only access your own resources");
        }
    }

    public void checkAccessToTask(Task task, Authentication auth) {
        checkAccessToUserResource(task.getUser(), auth);
    }

    public void checkAccessToComment(Comment comment, Authentication auth) {
        checkAccessToUserResource(comment.getUser(), auth);
    }

    public void checkAccessToTaskOwner(Task task, Authentication auth) {
        checkAccessToUserResource(task.getUser(), auth);
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
