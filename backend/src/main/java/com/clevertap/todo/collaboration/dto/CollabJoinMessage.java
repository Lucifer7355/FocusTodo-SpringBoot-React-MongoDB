package com.clevertap.todo.collaboration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollabJoinMessage {

    @NotBlank
    private String collaborationId;

    @NotBlank
    @Size(max = 64)
    private String collaboratorId;

    @Size(max = 64)
    private String displayName;
}
