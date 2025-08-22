package com.TaskOrganizer.TaskOrganizer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CommentRequestDTO {

    @NotBlank(message = "Comment text cannot be empty")
    private String text;

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Task ID is required")
    private Long taskId;
}
