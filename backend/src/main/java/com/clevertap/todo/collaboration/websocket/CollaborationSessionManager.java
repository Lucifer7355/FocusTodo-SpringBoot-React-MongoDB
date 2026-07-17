package com.clevertap.todo.collaboration.websocket;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * In-memory presence + per-room sequence generator.
 *
 * <p>Single-node only. For horizontal scale, replace with Redis (presence SET + INCR sequence)
 * and a broker relay (see README scalability notes).
 */
@Slf4j
@Component
public class CollaborationSessionManager {

    private final ConcurrentHashMap<String, RoomState> rooms = new ConcurrentHashMap<>();

    public Collaborator join(String collaborationId, String wsSessionId, String collaboratorId, String displayName) {
        RoomState room = rooms.computeIfAbsent(collaborationId, id -> new RoomState());
        Collaborator collaborator = Collaborator.builder()
                .collaboratorId(collaboratorId)
                .wsSessionId(wsSessionId)
                .displayName(displayName == null || displayName.isBlank() ? "Guest" : displayName.trim())
                .build();
        room.collaborators.put(wsSessionId, collaborator);
        log.debug(
                "Collaborator joined room={} wsSession={} name={} count={}",
                collaborationId,
                wsSessionId,
                collaborator.getDisplayName(),
                room.collaborators.size());
        return collaborator;
    }

    public Collaborator leaveByWsSession(String wsSessionId) {
        for (Map.Entry<String, RoomState> entry : rooms.entrySet()) {
            Collaborator removed = entry.getValue().collaborators.remove(wsSessionId);
            if (removed != null) {
                if (entry.getValue().collaborators.isEmpty()) {
                    rooms.remove(entry.getKey(), entry.getValue());
                }
                log.debug(
                        "Collaborator left room={} wsSession={} remaining={}",
                        entry.getKey(),
                        wsSessionId,
                        entry.getValue().collaborators.size());
                removed.setCollaborationId(entry.getKey());
                return removed;
            }
        }
        return null;
    }

    public long nextSequence(String collaborationId) {
        return rooms.computeIfAbsent(collaborationId, id -> new RoomState()).sequence.incrementAndGet();
    }

    public int getOnlineCount(String collaborationId) {
        RoomState room = rooms.get(collaborationId);
        return room == null ? 0 : room.collaborators.size();
    }

    public Collection<Collaborator> listCollaborators(String collaborationId) {
        RoomState room = rooms.get(collaborationId);
        return room == null ? Set.of() : Set.copyOf(room.collaborators.values());
    }

    public Set<String> listDisplayNames(String collaborationId) {
        return listCollaborators(collaborationId).stream()
                .map(Collaborator::getDisplayName)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static final class RoomState {
        private final ConcurrentHashMap<String, Collaborator> collaborators = new ConcurrentHashMap<>();
        private final AtomicLong sequence = new AtomicLong(0);
    }

    @Data
    @Builder
    public static class Collaborator {
        private String collaboratorId;
        private String wsSessionId;
        private String displayName;
        /** Set transiently on leave for routing USER_LEFT. */
        private String collaborationId;
    }
}
