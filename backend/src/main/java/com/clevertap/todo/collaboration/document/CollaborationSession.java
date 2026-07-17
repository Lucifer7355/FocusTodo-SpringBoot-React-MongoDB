package com.clevertap.todo.collaboration.document;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Persistent collaboration room metadata.
 *
 * <p>Active collaborator presence is kept in-memory ({@code CollaborationSessionManager})
 * for low-latency fan-out; this document is the durable source of truth for room existence.
 *
 * <p><b>Indexes:</b>
 * <ul>
 *   <li>{@code collaborationId} unique — primary lookup when joining via share link.</li>
 *   <li>{@code createdAt} — optional housekeeping / TTL jobs later.</li>
 * </ul>
 * No index on {@code activeUsers}: presence is ephemeral and not stored here.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "collaboration_sessions")
public class CollaborationSession {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("collaborationId")
    private String collaborationId;

    @Indexed
    @Field("createdAt")
    private Instant createdAt;

    @Field("lastActiveAt")
    private Instant lastActiveAt;

    /** Optional opaque owner label (no auth in v1). */
    @Field("ownerId")
    private String ownerId;

    @Field("seededTodoCount")
    private int seededTodoCount;

    @Field("metadata")
    private String metadata;
}
