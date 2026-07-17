package com.clevertap.todo.document;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * MongoDB document for a Todo item.
 *
 * <p><b>Document design decisions (Read &gt; Write):</b>
 * <ul>
 *   <li>Single collection — todos are self-contained; no joins needed for list/detail.</li>
 *   <li>Timestamps as Instant (UTC) for consistent sorting across timezones.</li>
 *   <li>{@code @Version} for optimistic locking on concurrent updates.</li>
 *   <li>{@code collaborationId} null/absent = personal list (backward compatible);
 *       set = scoped to a shareable collaboration room.</li>
 * </ul>
 *
 * <p><b>Indexes:</b>
 * <ul>
 *   <li>{@code completed + createdAt} / {@code completed + updatedAt} — personal filter+sort.</li>
 *   <li>{@code createdAt} / {@code updatedAt} — unfiltered sorted lists.</li>
 *   <li>{@code collaborationId + createdAt} — room-scoped list (dominant collab read path).</li>
 *   <li>{@code collaborationId + completed + createdAt} — room + status filter.</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "todos")
@CompoundIndexes({
        @CompoundIndex(name = "idx_completed_createdAt", def = "{'completed': 1, 'createdAt': -1}"),
        @CompoundIndex(name = "idx_completed_updatedAt", def = "{'completed': 1, 'updatedAt': -1}"),
        @CompoundIndex(name = "idx_collab_createdAt", def = "{'collaborationId': 1, 'createdAt': -1}"),
        @CompoundIndex(
                name = "idx_collab_completed_createdAt",
                def = "{'collaborationId': 1, 'completed': 1, 'createdAt': -1}")
})
public class Todo {

    @Id
    private String id;

    @Field("title")
    private String title;

    @Field("description")
    private String description;

    @Field("completed")
    private boolean completed;

    @Field("priority")
    private Priority priority;

    /**
     * Null/absent = personal (non-collaborative) todo.
     * Set = belongs to a collaboration room addressed by share link.
     */
    @Indexed
    @Field("collaborationId")
    private String collaborationId;

    @Indexed
    @Field("createdAt")
    private Instant createdAt;

    @Indexed
    @Field("updatedAt")
    private Instant updatedAt;

    /**
     * Optimistic lock version. Spring Data MongoDB increments on each save;
     * concurrent writers receive OptimisticLockingFailureException.
     */
    @Version
    private Long version;
}
