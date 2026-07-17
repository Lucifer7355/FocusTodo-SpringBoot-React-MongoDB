package com.clevertap.todo.collaboration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.clevertap.todo.collaboration.document.CollaborationSession;
import com.clevertap.todo.collaboration.dto.CreateCollaborationRequest;
import com.clevertap.todo.collaboration.repository.CollaborationSessionRepository;
import com.clevertap.todo.collaboration.service.CollaborationService;
import com.clevertap.todo.collaboration.websocket.CollaborationSessionManager;
import com.clevertap.todo.collaboration.websocket.CollabMessagePublisher;
import com.clevertap.todo.document.Priority;
import com.clevertap.todo.document.Todo;
import com.clevertap.todo.exception.BadRequestException;
import com.clevertap.todo.exception.ResourceNotFoundException;
import com.clevertap.todo.repository.TodoRepository;
import com.clevertap.todo.service.TodoService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CollaborationServiceTest {

    @Mock
    private CollaborationSessionRepository sessionRepository;

    @Mock
    private TodoRepository todoRepository;

    @Mock
    private TodoService todoService;

    @Mock
    private CollaborationSessionManager sessionManager;

    @Mock
    private CollabMessagePublisher messagePublisher;

    @InjectMocks
    private CollaborationService collaborationService;

    @Test
    @DisplayName("create seeds personal todos into the new room and persists via Mongo")
    void create_seedsPersonalTodos() {
        when(todoRepository.findWithFilters(
                        isNull(), isNull(), isNull(), isNull(), eq("createdAt"), eq("desc"), eq(0), eq(100)))
                .thenReturn(List.of(Todo.builder()
                        .title("Mine")
                        .description("")
                        .completed(false)
                        .priority(Priority.MEDIUM)
                        .createdAt(Instant.now())
                        .updatedAt(Instant.now())
                        .build()));
        when(sessionRepository.save(any(CollaborationSession.class))).thenAnswer(inv -> inv.getArgument(0));
        when(sessionManager.getOnlineCount(any())).thenReturn(0);
        when(sessionManager.listDisplayNames(any())).thenReturn(java.util.Set.of());

        var response = collaborationService.create(CreateCollaborationRequest.builder()
                .seedFromPersonal(true)
                .ownerId("ankit")
                .build());

        assertThat(response.getCollaborationId()).isNotBlank();
        assertThat(response.getSharePath()).startsWith("/collab/");
        assertThat(response.getSeededTodoCount()).isEqualTo(1);
        assertThat(response.getTodoCount()).isEqualTo(1);

        ArgumentCaptor<CollaborationSession> sessionCaptor = ArgumentCaptor.forClass(CollaborationSession.class);
        verify(sessionRepository).save(sessionCaptor.capture());
        assertThat(sessionCaptor.getValue().getOwnerId()).isEqualTo("ankit");
        assertThat(sessionCaptor.getValue().getCollaborationId()).isEqualTo(response.getCollaborationId());

        ArgumentCaptor<Todo> todoCaptor = ArgumentCaptor.forClass(Todo.class);
        verify(todoRepository).save(todoCaptor.capture());
        assertThat(todoCaptor.getValue().getCollaborationId()).isEqualTo(response.getCollaborationId());
        assertThat(todoCaptor.getValue().getTitle()).isEqualTo("Mine");
    }

    @Test
    @DisplayName("get loads room from Mongo and includes live todo count")
    void get_includesTodoCount() {
        CollaborationSession session = CollaborationSession.builder()
                .collaborationId("room-1")
                .createdAt(Instant.parse("2026-07-14T10:00:00Z"))
                .lastActiveAt(Instant.parse("2026-07-14T11:00:00Z"))
                .ownerId("ankit")
                .seededTodoCount(2)
                .build();
        when(sessionRepository.findByCollaborationId("room-1")).thenReturn(Optional.of(session));
        when(todoRepository.countWithFilters(null, null, null, "room-1")).thenReturn(5L);
        when(sessionManager.getOnlineCount("room-1")).thenReturn(1);
        when(sessionManager.listDisplayNames("room-1")).thenReturn(java.util.Set.of("Alice"));

        var response = collaborationService.get("room-1");

        assertThat(response.getTodoCount()).isEqualTo(5);
        assertThat(response.getOnlineCount()).isEqualTo(1);
        assertThat(response.getOnlineCollaborators()).containsExactly("Alice");
    }

    @Test
    @DisplayName("touch updates lastActiveAt in Mongo")
    void touch_persistsLastActiveAt() {
        CollaborationSession session = CollaborationSession.builder()
                .collaborationId("room-1")
                .lastActiveAt(Instant.parse("2026-07-14T10:00:00Z"))
                .build();
        when(sessionRepository.findByCollaborationId("room-1")).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(CollaborationSession.class))).thenAnswer(inv -> inv.getArgument(0));

        collaborationService.touch("room-1");

        ArgumentCaptor<CollaborationSession> captor = ArgumentCaptor.forClass(CollaborationSession.class);
        verify(sessionRepository).save(captor.capture());
        assertThat(captor.getValue().getLastActiveAt()).isAfter(Instant.parse("2026-07-14T10:00:00Z"));
    }

    @Test
    @DisplayName("touch is a no-op when room is missing")
    void touch_missingRoom_isNoOp() {
        when(sessionRepository.findByCollaborationId("missing")).thenReturn(Optional.empty());

        collaborationService.touch("missing");

        verify(sessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("delete removes room document and scoped todos")
    void delete_cascadesTodos() {
        CollaborationSession session = CollaborationSession.builder().collaborationId("room-1").build();
        when(sessionRepository.findByCollaborationId("room-1")).thenReturn(Optional.of(session));
        when(todoRepository.deleteByCollaborationId("room-1")).thenReturn(3L);

        collaborationService.delete("room-1");

        verify(todoRepository).deleteByCollaborationId("room-1");
        verify(sessionRepository).delete(session);
    }

    @Test
    @DisplayName("blank collaborationId is rejected")
    void get_blankId_throwsBadRequest() {
        assertThatThrownBy(() -> collaborationService.get("  "))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("missing room throws ResourceNotFoundException")
    void get_missing_throwsNotFound() {
        when(sessionRepository.findByCollaborationId("gone")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> collaborationService.get("gone"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("session manager tracks join/leave and sequence")
    void sessionManager_presenceAndSequence() {
        CollaborationSessionManager manager = new CollaborationSessionManager();
        manager.join("room", "ws-1", "c1", "Alice");
        manager.join("room", "ws-2", "c2", "Bob");

        assertThat(manager.getOnlineCount("room")).isEqualTo(2);
        assertThat(manager.nextSequence("room")).isEqualTo(1);
        assertThat(manager.nextSequence("room")).isEqualTo(2);

        var left = manager.leaveByWsSession("ws-1");
        assertThat(left.getDisplayName()).isEqualTo("Alice");
        assertThat(manager.getOnlineCount("room")).isEqualTo(1);
    }
}
