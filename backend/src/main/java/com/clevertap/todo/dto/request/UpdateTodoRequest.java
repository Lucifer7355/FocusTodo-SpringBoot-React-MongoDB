package com.clevertap.todo.dto.request;

import com.clevertap.todo.document.Priority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Partial update DTO. Null fields are left unchanged (PATCH semantics).
 * Sending the same values twice is idempotent for title/description/priority/completed.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Partial update for an existing todo. Null fields are ignored.")
public class UpdateTodoRequest {

    @Size(min = 1, max = 200, message = "Title must be between 1 and 200 characters")
    @Schema(example = "Prepare interview notes (revised)")
    private String title;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    @Schema(example = "Updated description")
    private String description;

    @Schema(example = "true")
    private Boolean completed;

    @Schema(example = "URGENT")
    private Priority priority;

    /**
     * Optional expected version for optimistic concurrency.
     * When provided, update fails with 409 if the document version has changed.
     */
    @Schema(description = "Expected document version for optimistic locking", example = "0")
    private Long version;
}
