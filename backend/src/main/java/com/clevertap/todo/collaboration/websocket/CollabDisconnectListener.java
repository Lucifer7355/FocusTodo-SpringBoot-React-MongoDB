package com.clevertap.todo.collaboration.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class CollabDisconnectListener {

    private final CollaborationSessionManager sessionManager;
    private final CollabMessagePublisher messagePublisher;

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        String wsSessionId = event.getSessionId();
        CollaborationSessionManager.Collaborator left = sessionManager.leaveByWsSession(wsSessionId);
        if (left == null || left.getCollaborationId() == null) {
            return;
        }
        log.debug("WS disconnect room={} collaborator={}", left.getCollaborationId(), left.getDisplayName());
        messagePublisher.publishUserLeft(left.getCollaborationId(), left);
    }
}
