package com.TaskOrganizer.TaskOrganizer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskResponseDTO {

    private Long id;

    private String title;

    private String description;

    private LocalDate deadline;

    private String priority;

    private String status;

    private Long userId;

    private Long categoryId;

    private String categoryName;

    private List<String> tags;
}

