package com.clevertap.todo.mapper;

import com.clevertap.todo.document.Priority;
import com.clevertap.todo.document.Todo;
import com.clevertap.todo.dto.request.CreateTodoRequest;
import com.clevertap.todo.dto.request.UpdateTodoRequest;
import com.clevertap.todo.dto.response.TodoResponse;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Explicit mapper keeps documents free of API concerns (SRP).
 * Prefer projection at repository for heavy list paths; mapper used for full responses.
 */
@Component
public class TodoMapper {

    public Todo toEntity(CreateTodoRequest request) {
        Instant now = Instant.now();
        return Todo.builder()
                .title(request.getTitle().trim())
                .description(normalizeDescription(request.getDescription()))
                .completed(Boolean.TRUE.equals(request.getCompleted()))
                .priority(request.getPriority() != null ? request.getPriority() : Priority.MEDIUM)
                .collaborationId(blankToNull(request.getCollaborationId()))
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public void applyUpdate(Todo todo, UpdateTodoRequest request) {
        boolean changed = false;

        if (request.getTitle() != null) {
            todo.setTitle(request.getTitle().trim());
            changed = true;
        }
        if (request.getDescription() != null) {
            todo.setDescription(normalizeDescription(request.getDescription()));
            changed = true;
        }
        if (request.getCompleted() != null) {
            todo.setCompleted(request.getCompleted());
            changed = true;
        }
        if (request.getPriority() != null) {
            todo.setPriority(request.getPriority());
            changed = true;
        }

        if (changed) {
            todo.setUpdatedAt(Instant.now());
        }
    }

    public TodoResponse toResponse(Todo todo) {
        return TodoResponse.builder()
                .id(todo.getId())
                .title(todo.getTitle())
                .description(todo.getDescription())
                .completed(todo.isCompleted())
                .priority(todo.getPriority())
                .collaborationId(todo.getCollaborationId())
                .createdAt(todo.getCreatedAt())
                .updatedAt(todo.getUpdatedAt())
                .version(todo.getVersion())
                .build();
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return "";
        }
        return description.trim();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
