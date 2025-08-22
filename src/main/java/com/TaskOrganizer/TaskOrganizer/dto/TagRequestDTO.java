package com.TaskOrganizer.TaskOrganizer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TagRequestDTO {

    @NotBlank(message = "Tag name is required")
    @Size(min = 2, max = 50)
    private String name;


}
