package com.clevertap.todo.collaboration.websocket;

import com.clevertap.todo.collaboration.event.CollabEvent;
import com.clevertap.todo.collaboration.event.CollabEventType;
import com.clevertap.todo.dto.response.TodoResponse;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Publishes incremental collaboration events to STOMP topic {@code /topic/collab/{id}}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CollabMessagePublisher {

    public static final String TOPIC_PREFIX = "/topic/collab/";

    private final SimpMessagingTemplate messagingTemplate;
    private final CollaborationSessionManager sessionManager;

    public void publishTodoCreated(String collaborationId, TodoResponse todo, String actorId, String actorName) {
        publish(collaborationId, CollabEventType.TODO_CREATED, actorId, actorName, todoPayload(todo));
    }

    public void publishTodoUpdated(String collaborationId, TodoResponse todo, String actorId, String actorName) {
        publish(collaborationId, CollabEventType.TODO_UPDATED, actorId, actorName, todoPayload(todo));
    }

    public void publishTodoCompleted(String collaborationId, TodoResponse todo, String actorId, String actorName) {
        publish(collaborationId, CollabEventType.TODO_COMPLETED, actorId, actorName, todoPayload(todo));
    }

    public void publishTodoDeleted(String collaborationId, String todoId, String actorId, String actorName) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", todoId);
        publish(collaborationId, CollabEventType.TODO_DELETED, actorId, actorName, payload);
    }

    public void publishUserJoined(String collaborationId, CollaborationSessionManager.Collaborator collaborator) {
        Map<String, Object> payload = presencePayload(collaborationId, collaborator);
        publish(
                collaborationId,
                CollabEventType.USER_JOINED,
                collaborator.getCollaboratorId(),
                collaborator.getDisplayName(),
                payload);
    }

    public void publishUserLeft(String collaborationId, CollaborationSessionManager.Collaborator collaborator) {
        Map<String, Object> payload = presencePayload(collaborationId, collaborator);
        publish(
                collaborationId,
                CollabEventType.USER_LEFT,
                collaborator.getCollaboratorId(),
                collaborator.getDisplayName(),
                payload);
    }

    public void publishPresence(String collaborationId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("onlineCount", sessionManager.getOnlineCount(collaborationId));
        payload.put("collaborators", sessionManager.listDisplayNames(collaborationId));
        publish(collaborationId, CollabEventType.PRESENCE, null, null, payload);
    }

    public void publishSyncResponse(
            String collaborationId, List<TodoResponse> todos, String actorId, String actorName) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("todos", todos);
        payload.put("onlineCount", sessionManager.getOnlineCount(collaborationId));
        payload.put("collaborators", sessionManager.listDisplayNames(collaborationId));
        publish(collaborationId, CollabEventType.SYNC_RESPONSE, actorId, actorName, payload);
    }

    private void publish(
            String collaborationId,
            CollabEventType type,
            String actorId,
            String actorName,
            Map<String, Object> payload) {
        if (!StringUtils.hasText(collaborationId)) {
            return;
        }
        CollabEvent event = CollabEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(type)
                .collaborationId(collaborationId)
                .sequence(sessionManager.nextSequence(collaborationId))
                .timestamp(Instant.now())
                .actorId(actorId)
                .actorName(actorName)
                .payload(payload)
                .build();
        String destination = TOPIC_PREFIX + collaborationId;
        messagingTemplate.convertAndSend(destination, event);
        log.debug("Published {} seq={} to {}", type, event.getSequence(), destination);
    }

    private Map<String, Object> todoPayload(TodoResponse todo) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("todo", todo);
        return payload;
    }

    private Map<String, Object> presencePayload(
            String collaborationId, CollaborationSessionManager.Collaborator collaborator) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("collaboratorId", collaborator.getCollaboratorId());
        payload.put("displayName", collaborator.getDisplayName());
        payload.put("onlineCount", sessionManager.getOnlineCount(collaborationId));
        payload.put("collaborators", sessionManager.listDisplayNames(collaborationId));
        return payload;
    }
}
