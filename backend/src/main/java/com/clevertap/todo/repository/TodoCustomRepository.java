package com.clevertap.todo.repository;

import com.clevertap.todo.document.Priority;
import com.clevertap.todo.document.Todo;
import java.util.List;

/**
 * Custom query port for dynamic filter + offset pagination + projection.
 * Keeps complex Criteria away from the service (Repository Pattern).
 */
public interface TodoCustomRepository {

    List<Todo> findWithFilters(
            String search,
            Boolean completed,
            Priority priority,
            String collaborationId,
            String sortBy,
            String sortDir,
            int offset,
            int limit);

    long countWithFilters(String search, Boolean completed, Priority priority, String collaborationId);
}
