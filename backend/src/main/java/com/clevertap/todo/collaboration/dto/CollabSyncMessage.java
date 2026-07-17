package com.clevertap.todo.collaboration.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollabSyncMessage {

    @NotBlank
    private String collaborationId;

    private String collaboratorId;

    private String displayName;
}
