package com.clevertap.todo.collaboration.event;

/**
 * Incremental collaboration event types broadcast over STOMP.
 * Clients apply deltas; full snapshot only on SYNC_RESPONSE.
 */
public enum CollabEventType {
    TODO_CREATED,
    TODO_UPDATED,
    TODO_DELETED,
    TODO_COMPLETED,
    USER_JOINED,
    USER_LEFT,
    SYNC_REQUEST,
    SYNC_RESPONSE,
    PRESENCE
}
