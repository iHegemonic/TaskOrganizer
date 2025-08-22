package com.TaskOrganizer.TaskOrganizer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommentResponseDTO {

    private Long id;
    private String text;
    private LocalDateTime createdAt;
    private Long userId;
    private Long taskId;
}
