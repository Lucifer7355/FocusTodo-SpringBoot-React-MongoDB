package com.clevertap.todo.service.impl;

import com.clevertap.todo.collaboration.repository.CollaborationSessionRepository;
import com.clevertap.todo.collaboration.websocket.CollabMessagePublisher;
import com.clevertap.todo.document.Todo;
import com.clevertap.todo.dto.request.CreateTodoRequest;
import com.clevertap.todo.dto.request.TodoQueryParams;
import com.clevertap.todo.dto.request.UpdateTodoRequest;
import com.clevertap.todo.dto.response.PageResponse;
import com.clevertap.todo.dto.response.TodoResponse;
import com.clevertap.todo.exception.BadRequestException;
import com.clevertap.todo.exception.ConcurrentUpdateException;
import com.clevertap.todo.exception.ResourceNotFoundException;
import com.clevertap.todo.mapper.TodoMapper;
import com.clevertap.todo.repository.TodoRepository;
import com.clevertap.todo.service.TodoService;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class TodoServiceImpl implements TodoService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "updatedAt");
    private static final Set<String> ALLOWED_SORT_DIRS = Set.of("asc", "desc");

    private final TodoRepository todoRepository;
    private final TodoMapper todoMapper;
    private final CollabMessagePublisher collabMessagePublisher;
    private final CollaborationSessionRepository collaborationSessionRepository;

    @Override
    public TodoResponse create(CreateTodoRequest request) {
        log.debug(
                "Creating todo title='{}' collaborationId={}",
                request.getTitle(),
                request.getCollaborationId());
        validateCollaborationIdIfPresent(request.getCollaborationId());
        Todo saved = todoRepository.save(todoMapper.toEntity(request));
        TodoResponse response = todoMapper.toResponse(saved);
        publishCreated(response);
        log.info("Created todo id={}", saved.getId());
        return response;
    }

    @Override
    public TodoResponse getById(String id) {
        return todoMapper.toResponse(findOrThrow(id));
    }

    @Override
    public PageResponse<TodoResponse> list(TodoQueryParams params) {
        validateQueryParams(params);
        if (StringUtils.hasText(params.getCollaborationId())) {
            validateCollaborationIdIfPresent(params.getCollaborationId());
        }

        log.debug(
                "Listing todos search='{}' completed={} priority={} collaborationId={} offset={} limit={}",
                params.getSearch(),
                params.getCompleted(),
                params.getPriority(),
                params.getCollaborationId(),
                params.getOffset(),
                params.getLimit());

        long total = todoRepository.countWithFilters(
                params.getSearch(),
                params.getCompleted(),
                params.getPriority(),
                params.getCollaborationId());

        List<TodoResponse> items = todoRepository
                .findWithFilters(
                        params.getSearch(),
                        params.getCompleted(),
                        params.getPriority(),
                        params.getCollaborationId(),
                        params.getSortBy(),
                        params.getSortDir(),
                        params.getOffset(),
                        params.getLimit())
                .stream()
                .map(todoMapper::toResponse)
                .toList();

        return PageResponse.of(items, total, params.getOffset(), params.getLimit());
    }

    @Override
    public TodoResponse update(String id, UpdateTodoRequest request) {
        Todo existing = findOrThrow(id);
        boolean completedBefore = existing.isCompleted();
        boolean completedRequested =
                request.getCompleted() != null && request.getCompleted() != completedBefore;

        if (request.getVersion() != null
                && existing.getVersion() != null
                && !existing.getVersion().equals(request.getVersion())) {
            throw new ConcurrentUpdateException(
                    "Version mismatch for todo id=" + id + "; expected " + request.getVersion()
                            + " but was " + existing.getVersion());
        }

        todoMapper.applyUpdate(existing, request);

        try {
            Todo saved = todoRepository.save(existing);
            TodoResponse response = todoMapper.toResponse(saved);
            publishUpdated(response, completedRequested);
            log.info("Updated todo id={}", saved.getId());
            return response;
        } catch (OptimisticLockingFailureException ex) {
            log.warn("Optimistic lock failure updating todo id={}", id);
            throw new ConcurrentUpdateException("Concurrent modification detected for todo id=" + id);
        }
    }

    @Override
    public void delete(String id) {
        Todo existing = findOrThrow(id);
        String collaborationId = existing.getCollaborationId();
        todoRepository.deleteById(id);
        if (StringUtils.hasText(collaborationId)) {
            collabMessagePublisher.publishTodoDeleted(collaborationId, id, null, null);
        }
        log.info("Deleted todo id={}", id);
    }

    private void publishCreated(TodoResponse response) {
        if (StringUtils.hasText(response.getCollaborationId())) {
            collabMessagePublisher.publishTodoCreated(
                    response.getCollaborationId(), response, null, null);
        }
    }

    private void publishUpdated(TodoResponse response, boolean completedChanged) {
        if (!StringUtils.hasText(response.getCollaborationId())) {
            return;
        }
        if (completedChanged) {
            collabMessagePublisher.publishTodoCompleted(
                    response.getCollaborationId(), response, null, null);
        } else {
            collabMessagePublisher.publishTodoUpdated(
                    response.getCollaborationId(), response, null, null);
        }
    }

    private void validateCollaborationIdIfPresent(String collaborationId) {
        if (!StringUtils.hasText(collaborationId)) {
            return;
        }
        if (!collaborationSessionRepository.existsByCollaborationId(collaborationId.trim())) {
            throw new ResourceNotFoundException("Collaboration", "collaborationId", collaborationId);
        }
    }

    private Todo findOrThrow(String id) {
        return todoRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Todo", "id", id));
    }

    private void validateQueryParams(TodoQueryParams params) {
        if (params.getSortBy() != null && !ALLOWED_SORT_FIELDS.contains(params.getSortBy())) {
            throw new BadRequestException(
                    "INVALID_SORT_BY",
                    "sortBy must be one of: createdAt, updatedAt");
        }
        if (params.getSortDir() != null && !ALLOWED_SORT_DIRS.contains(params.getSortDir().toLowerCase())) {
            throw new BadRequestException(
                    "INVALID_SORT_DIR",
                    "sortDir must be one of: asc, desc");
        }
        if (params.getSortDir() != null) {
            params.setSortDir(params.getSortDir().toLowerCase());
        }
    }
}
