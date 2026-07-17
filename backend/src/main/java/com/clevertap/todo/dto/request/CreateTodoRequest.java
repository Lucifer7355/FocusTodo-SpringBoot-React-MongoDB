package com.clevertap.todo.dto.request;

import com.clevertap.todo.document.Priority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload to create a new todo")
public class CreateTodoRequest {

    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 200, message = "Title must be between 1 and 200 characters")
    @Schema(example = "Prepare interview notes", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    @Schema(example = "Cover MongoDB indexes and pagination trade-offs")
    private String description;

    @NotNull(message = "Priority is required")
    @Schema(example = "HIGH", requiredMode = Schema.RequiredMode.REQUIRED)
    private Priority priority;

    @Schema(example = "false", description = "Defaults to false if omitted")
    private Boolean completed;

    @Schema(
            description = "Optional collaboration room. When set, todo is visible to that room's collaborators.",
            example = "6f73ab8e-xxxx-xxxx-xxxx")
    private String collaborationId;
}
