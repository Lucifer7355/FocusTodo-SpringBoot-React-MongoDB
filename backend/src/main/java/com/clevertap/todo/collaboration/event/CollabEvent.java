package com.clevertap.todo.collaboration.event;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Wire format for collaboration fan-out.
 *
 * <p>{@code eventId} — client-side dedupe. {@code sequence} — per-room monotonic ordering.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CollabEvent {

    private String eventId;
    private CollabEventType eventType;
    private String collaborationId;
    private long sequence;
    private Instant timestamp;
    private String actorId;
    private String actorName;

    /** Incremental payload: todo fields, deleted id, presence, or sync snapshot. */
    private Map<String, Object> payload;
}
