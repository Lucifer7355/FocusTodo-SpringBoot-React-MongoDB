package com.clevertap.todo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.clevertap.todo.collaboration.repository.CollaborationSessionRepository;
import com.clevertap.todo.collaboration.websocket.CollabMessagePublisher;
import com.clevertap.todo.document.Priority;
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
import com.clevertap.todo.service.impl.TodoServiceImpl;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

@ExtendWith(MockitoExtension.class)
class TodoServiceImplTest {

    @Mock
    private TodoRepository todoRepository;

    @Mock
    private CollabMessagePublisher collabMessagePublisher;

    @Mock
    private CollaborationSessionRepository collaborationSessionRepository;

    private TodoServiceImpl todoService;

    @BeforeEach
    void setUp() {
        todoService = new TodoServiceImpl(
                todoRepository, new TodoMapper(), collabMessagePublisher, collaborationSessionRepository);
    }

    @Test
    @DisplayName("create persists a new todo and returns response")
    void create_success() {
        CreateTodoRequest request = CreateTodoRequest.builder()
                .title("  Buy milk  ")
                .description("2 litres")
                .priority(Priority.LOW)
                .completed(false)
                .build();

        when(todoRepository.save(any(Todo.class))).thenAnswer(invocation -> {
            Todo t = invocation.getArgument(0);
            t.setId("id-1");
            t.setVersion(0L);
            return t;
        });

        TodoResponse response = todoService.create(request);

        assertThat(response.getId()).isEqualTo("id-1");
        assertThat(response.getTitle()).isEqualTo("Buy milk");
        assertThat(response.getPriority()).isEqualTo(Priority.LOW);
        verify(collabMessagePublisher, never()).publishTodoCreated(any(), any(), any(), any());
    }

    @Test
    @DisplayName("create in collaboration room publishes TODO_CREATED")
    void create_publishesCollabEvent() {
        when(collaborationSessionRepository.existsByCollaborationId("room-1")).thenReturn(true);
        when(todoRepository.save(any(Todo.class))).thenAnswer(invocation -> {
            Todo t = invocation.getArgument(0);
            t.setId("id-1");
            t.setVersion(0L);
            return t;
        });

        todoService.create(CreateTodoRequest.builder()
                .title("Shared")
                .priority(Priority.HIGH)
                .collaborationId("room-1")
                .build());

        verify(collabMessagePublisher).publishTodoCreated(eq("room-1"), any(TodoResponse.class), isNull(), isNull());
    }

    @Test
    @DisplayName("getById throws when missing")
    void getById_notFound() {
        when(todoRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.getById("missing"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("missing");
    }

    @Test
    @DisplayName("list returns page with total count")
    void list_withPagination() {
        Todo todo = sampleTodo("id-1", "Task A", null);
        when(todoRepository.countWithFilters(isNull(), eq(false), isNull(), isNull())).thenReturn(25L);
        when(todoRepository.findWithFilters(
                        isNull(), eq(false), isNull(), isNull(), eq("createdAt"), eq("desc"), eq(10), eq(10)))
                .thenReturn(List.of(todo));

        PageResponse<TodoResponse> page = todoService.list(TodoQueryParams.builder()
                .completed(false)
                .offset(10)
                .limit(10)
                .sortBy("createdAt")
                .sortDir("desc")
                .build());

        assertThat(page.getTotal()).isEqualTo(25L);
        assertThat(page.getItems()).hasSize(1);
        assertThat(page.isHasMore()).isTrue();
    }

    @Test
    @DisplayName("list rejects invalid sortBy")
    void list_invalidSortBy() {
        assertThatThrownBy(() -> todoService.list(TodoQueryParams.builder().sortBy("priority").build()))
                .isInstanceOf(BadRequestException.class)
                .extracting("code")
                .isEqualTo("INVALID_SORT_BY");
    }

    @Test
    @DisplayName("update applies partial fields and bumps updatedAt")
    void update_partial() {
        Todo existing = sampleTodo("id-1", "Old", null);
        existing.setVersion(1L);
        Instant oldUpdated = existing.getUpdatedAt();

        when(todoRepository.findById("id-1")).thenReturn(Optional.of(existing));
        when(todoRepository.save(any(Todo.class))).thenAnswer(inv -> inv.getArgument(0));

        TodoResponse response = todoService.update(
                "id-1", UpdateTodoRequest.builder().title("New").completed(true).build());

        assertThat(response.getTitle()).isEqualTo("New");
        assertThat(response.isCompleted()).isTrue();
        assertThat(response.getUpdatedAt()).isAfterOrEqualTo(oldUpdated);
    }

    @Test
    @DisplayName("update completion in room publishes TODO_COMPLETED")
    void update_publishesCompleted() {
        Todo existing = sampleTodo("id-1", "Old", "room-1");
        existing.setVersion(0L);
        when(todoRepository.findById("id-1")).thenReturn(Optional.of(existing));
        when(todoRepository.save(any(Todo.class))).thenAnswer(inv -> inv.getArgument(0));

        todoService.update("id-1", UpdateTodoRequest.builder().completed(true).build());

        verify(collabMessagePublisher)
                .publishTodoCompleted(eq("room-1"), any(TodoResponse.class), isNull(), isNull());
    }

    @Test
    @DisplayName("update fails on version mismatch")
    void update_versionMismatch() {
        Todo existing = sampleTodo("id-1", "Old", null);
        existing.setVersion(2L);
        when(todoRepository.findById("id-1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> todoService.update(
                        "id-1", UpdateTodoRequest.builder().title("X").version(1L).build()))
                .isInstanceOf(ConcurrentUpdateException.class);

        verify(todoRepository, never()).save(any());
    }

    @Test
    @DisplayName("update maps OptimisticLockingFailureException to ConcurrentUpdateException")
    void update_optimisticLock() {
        Todo existing = sampleTodo("id-1", "Old", null);
        existing.setVersion(0L);
        when(todoRepository.findById("id-1")).thenReturn(Optional.of(existing));
        when(todoRepository.save(any(Todo.class))).thenThrow(new OptimisticLockingFailureException("conflict"));

        assertThatThrownBy(() -> todoService.update(
                        "id-1", UpdateTodoRequest.builder().completed(true).build()))
                .isInstanceOf(ConcurrentUpdateException.class);
    }

    @Test
    @DisplayName("delete throws when todo does not exist")
    void delete_notFound() {
        when(todoRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.delete("missing")).isInstanceOf(ResourceNotFoundException.class);
        verify(todoRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("delete removes existing todo and publishes when collaborative")
    void delete_success() {
        Todo existing = sampleTodo("id-1", "Gone", "room-1");
        when(todoRepository.findById("id-1")).thenReturn(Optional.of(existing));

        todoService.delete("id-1");

        verify(todoRepository).deleteById("id-1");
        verify(collabMessagePublisher).publishTodoDeleted(eq("room-1"), eq("id-1"), isNull(), isNull());
    }

    private Todo sampleTodo(String id, String title, String collaborationId) {
        Instant now = Instant.parse("2026-07-14T10:00:00Z");
        return Todo.builder()
                .id(id)
                .title(title)
                .description("desc")
                .completed(false)
                .priority(Priority.MEDIUM)
                .collaborationId(collaborationId)
                .createdAt(now)
                .updatedAt(now)
                .version(0L)
                .build();
    }
}
