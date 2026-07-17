package com.clevertap.todo.collaboration.service;

import com.clevertap.todo.collaboration.document.CollaborationSession;
import com.clevertap.todo.collaboration.dto.CollaborationResponse;
import com.clevertap.todo.collaboration.dto.CreateCollaborationRequest;
import com.clevertap.todo.collaboration.repository.CollaborationSessionRepository;
import com.clevertap.todo.collaboration.websocket.CollaborationSessionManager;
import com.clevertap.todo.collaboration.websocket.CollabMessagePublisher;
import com.clevertap.todo.document.Todo;
import com.clevertap.todo.dto.request.TodoQueryParams;
import com.clevertap.todo.dto.response.TodoResponse;
import com.clevertap.todo.exception.BadRequestException;
import com.clevertap.todo.exception.ResourceNotFoundException;
import com.clevertap.todo.repository.TodoRepository;
import com.clevertap.todo.service.TodoService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Collaboration room lifecycle backed by MongoDB ({@link CollaborationSessionRepository}).
 *
 * <p>Presence stays in-memory via {@link CollaborationSessionManager}; room metadata and
 * seeded todos are durable so share links survive restarts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CollaborationService {

    private static final int SEED_BATCH_LIMIT = 100;
    private static final int SYNC_BATCH_LIMIT = 500;

    private final CollaborationSessionRepository sessionRepository;
    private final TodoRepository todoRepository;
    private final TodoService todoService;
    private final CollaborationSessionManager sessionManager;
    private final CollabMessagePublisher messagePublisher;

    public CollaborationResponse create(CreateCollaborationRequest request) {
        String collaborationId = UUID.randomUUID().toString();
        Instant now = Instant.now();

        int seeded = 0;
        if (request == null || request.isSeedFromPersonal()) {
            seeded = seedPersonalTodos(collaborationId, now);
        }

        CollaborationSession session = CollaborationSession.builder()
                .collaborationId(collaborationId)
                .createdAt(now)
                .lastActiveAt(now)
                .ownerId(request != null ? blankToNull(request.getOwnerId()) : null)
                .seededTodoCount(seeded)
                .metadata(request != null ? blankToNull(request.getMetadata()) : null)
                .build();

        CollaborationSession saved = sessionRepository.save(session);
        log.info("Created collaboration room id={} seeded={}", collaborationId, seeded);
        return toResponse(saved, seeded);
    }

    public CollaborationResponse get(String collaborationId) {
        CollaborationSession session = findOrThrow(collaborationId);
        long todoCount = todoRepository.countWithFilters(null, null, null, session.getCollaborationId());
        return toResponse(session, todoCount);
    }

    /**
     * Rooms owned by {@code ownerId}, newest activity first. Empty owner is rejected.
     */
    public List<CollaborationResponse> listByOwner(String ownerId) {
        String normalized = requireText(ownerId, "ownerId");
        return sessionRepository.findByOwnerIdOrderByLastActiveAtDesc(normalized).stream()
                .map(session -> {
                    long todoCount =
                            todoRepository.countWithFilters(null, null, null, session.getCollaborationId());
                    return toResponse(session, todoCount);
                })
                .toList();
    }

    /**
     * Soft activity bump used on WS join / sync so idle rooms stay discoverable.
     */
    public void touch(String collaborationId) {
        sessionRepository.findByCollaborationId(normalizeId(collaborationId)).ifPresent(session -> {
            session.setLastActiveAt(Instant.now());
            sessionRepository.save(session);
        });
    }

    public CollaborationSession requireSession(String collaborationId) {
        return findOrThrow(collaborationId);
    }

    public boolean exists(String collaborationId) {
        if (!StringUtils.hasText(collaborationId)) {
            return false;
        }
        return sessionRepository.existsByCollaborationId(collaborationId.trim());
    }

    /**
     * Deletes the room document and all todos scoped to it. Presence is cleared in-memory.
     */
    public void delete(String collaborationId) {
        CollaborationSession session = findOrThrow(collaborationId);
        String id = session.getCollaborationId();
        long removedTodos = todoRepository.deleteByCollaborationId(id);
        sessionRepository.delete(session);
        log.info("Deleted collaboration room id={} removedTodos={}", id, removedTodos);
    }

    public List<TodoResponse> loadAllTodos(String collaborationId) {
        requireSession(collaborationId);
        return todoService
                .list(TodoQueryParams.builder()
                        .collaborationId(collaborationId.trim())
                        .offset(0)
                        .limit(SYNC_BATCH_LIMIT)
                        .sortBy("createdAt")
                        .sortDir("desc")
                        .build())
                .getItems();
    }

    public void handleSyncRequest(String collaborationId, String actorId, String actorName) {
        requireSession(collaborationId);
        touch(collaborationId);
        List<TodoResponse> todos = loadAllTodos(collaborationId);
        messagePublisher.publishSyncResponse(collaborationId.trim(), todos, actorId, actorName);
    }

    private int seedPersonalTodos(String collaborationId, Instant now) {
        List<Todo> personal = todoRepository.findWithFilters(
                null, null, null, null, "createdAt", "desc", 0, SEED_BATCH_LIMIT);
        int count = 0;
        for (Todo source : personal) {
            if (StringUtils.hasText(source.getCollaborationId())) {
                continue;
            }
            Todo copy = Todo.builder()
                    .title(source.getTitle())
                    .description(source.getDescription())
                    .completed(source.isCompleted())
                    .priority(source.getPriority())
                    .collaborationId(collaborationId)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
            todoRepository.save(copy);
            count++;
        }
        return count;
    }

    private CollaborationSession findOrThrow(String collaborationId) {
        String id = normalizeId(collaborationId);
        return sessionRepository
                .findByCollaborationId(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Collaboration", "collaborationId", id));
    }

    private CollaborationResponse toResponse(CollaborationSession session, long todoCount) {
        return CollaborationResponse.builder()
                .collaborationId(session.getCollaborationId())
                .sharePath("/collab/" + session.getCollaborationId())
                .createdAt(session.getCreatedAt())
                .lastActiveAt(session.getLastActiveAt())
                .ownerId(session.getOwnerId())
                .seededTodoCount(session.getSeededTodoCount())
                .todoCount(todoCount)
                .onlineCount(sessionManager.getOnlineCount(session.getCollaborationId()))
                .onlineCollaborators(sessionManager.listDisplayNames(session.getCollaborationId()))
                .build();
    }

    private static String normalizeId(String collaborationId) {
        return requireText(collaborationId, "collaborationId");
    }

    private static String requireText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new BadRequestException("INVALID_" + field.toUpperCase(), field + " must not be blank");
        }
        return value.trim();
    }

    private static String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
