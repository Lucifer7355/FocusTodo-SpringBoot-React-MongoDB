package com.clevertap.todo.collaboration.websocket;

import com.clevertap.todo.collaboration.dto.CollabJoinMessage;
import com.clevertap.todo.collaboration.dto.CollabSyncMessage;
import com.clevertap.todo.collaboration.service.CollaborationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

/**
 * STOMP application destinations under {@code /app}.
 *
 * <ul>
 *   <li>{@code /app/collab.join} — register presence + broadcast USER_JOINED + SYNC_RESPONSE</li>
 *   <li>{@code /app/collab.sync} — explicit SYNC_REQUEST → SYNC_RESPONSE</li>
 * </ul>
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class CollabWebSocketController {

    private final CollaborationService collaborationService;
    private final CollaborationSessionManager sessionManager;
    private final CollabMessagePublisher messagePublisher;

    @MessageMapping("collab.join")
    public void join(@Payload CollabJoinMessage message, SimpMessageHeaderAccessor headers) {
        String wsSessionId = headers.getSessionId();
        collaborationService.requireSession(message.getCollaborationId());
        CollaborationSessionManager.Collaborator collaborator = sessionManager.join(
                message.getCollaborationId(),
                wsSessionId,
                message.getCollaboratorId(),
                message.getDisplayName());
        collaborationService.touch(message.getCollaborationId());
        messagePublisher.publishUserJoined(message.getCollaborationId(), collaborator);
        collaborationService.handleSyncRequest(
                message.getCollaborationId(),
                collaborator.getCollaboratorId(),
                collaborator.getDisplayName());
    }

    @MessageMapping("collab.sync")
    public void sync(@Payload CollabSyncMessage message) {
        collaborationService.handleSyncRequest(
                message.getCollaborationId(), message.getCollaboratorId(), message.getDisplayName());
    }
}
