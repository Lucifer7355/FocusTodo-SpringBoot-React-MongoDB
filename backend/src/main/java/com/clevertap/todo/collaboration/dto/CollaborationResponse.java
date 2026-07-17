package com.clevertap.todo.collaboration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Collaboration room metadata")
public class CollaborationResponse {

    private String collaborationId;
    private String sharePath;
    private Instant createdAt;
    private Instant lastActiveAt;
    private String ownerId;
    private int seededTodoCount;
    /** Live count of todos currently scoped to this room. */
    private long todoCount;
    private int onlineCount;
    private Set<String> onlineCollaborators;
}
