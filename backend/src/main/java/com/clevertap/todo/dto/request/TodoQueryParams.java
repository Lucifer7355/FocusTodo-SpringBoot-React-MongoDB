package com.clevertap.todo.dto.request;

import com.clevertap.todo.document.Priority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Offset-based list query parameters")
public class TodoQueryParams {

    @Schema(description = "Case-insensitive title search (substring match)", example = "interview")
    private String search;

    @Schema(description = "Filter by completion status", example = "false")
    private Boolean completed;

    @Schema(description = "Filter by priority", example = "HIGH")
    private Priority priority;

    @Schema(
            description = "Collaboration room id. When omitted, returns personal todos only (collaborationId null).",
            example = "6f73ab8e-xxxx-xxxx-xxxx")
    private String collaborationId;

    @Min(value = 0, message = "Offset must be >= 0")
    @Schema(description = "Number of records to skip", example = "0", defaultValue = "0")
    @Builder.Default
    private int offset = 0;

    @Min(value = 1, message = "Limit must be >= 1")
    @Max(value = 100, message = "Limit must be <= 100")
    @Schema(description = "Page size", example = "10", defaultValue = "10")
    @Builder.Default
    private int limit = 10;

    @Schema(description = "Sort field: createdAt or updatedAt", example = "createdAt", defaultValue = "createdAt")
    @Builder.Default
    private String sortBy = "createdAt";

    @Schema(description = "Sort direction: asc or desc", example = "desc", defaultValue = "desc")
    @Builder.Default
    private String sortDir = "desc";
}
