package com.clevertap.todo.dto.response;

import com.clevertap.todo.document.Priority;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Todo resource representation")
public class TodoResponse {

    @Schema(example = "664f1a2b3c4d5e6f7a8b9c0d")
    private String id;

    @Schema(example = "Prepare interview notes")
    private String title;

    @Schema(example = "Cover MongoDB indexes and pagination")
    private String description;

    @Schema(example = "false")
    private boolean completed;

    @Schema(example = "HIGH")
    private Priority priority;

    @Schema(description = "Collaboration room id when todo belongs to a shared list")
    private String collaborationId;

    @Schema(example = "2026-07-14T10:00:00Z")
    private Instant createdAt;

    @Schema(example = "2026-07-14T11:00:00Z")
    private Instant updatedAt;

    @Schema(description = "Optimistic lock version", example = "1")
    private Long version;
}
