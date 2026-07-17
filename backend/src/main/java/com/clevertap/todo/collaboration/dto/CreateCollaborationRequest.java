package com.clevertap.todo.collaboration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Create a shareable collaboration room")
public class CreateCollaborationRequest {

    @Schema(description = "Copy current personal todos (collaborationId=null) into the new room")
    @Builder.Default
    private boolean seedFromPersonal = true;

    @Size(max = 64)
    @Schema(description = "Optional owner label (no auth)", example = "ankit")
    private String ownerId;

    @Size(max = 256)
    private String metadata;
}
