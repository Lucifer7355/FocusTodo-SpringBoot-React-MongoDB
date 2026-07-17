package com.clevertap.todo.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.clevertap.todo.document.Priority;
import com.clevertap.todo.document.Todo;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@DataMongoTest
@Testcontainers(disabledWithoutDocker = true)
@Import(TodoCustomRepositoryImpl.class)
class TodoRepositoryTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer(DockerImageName.parse("mongo:7.0"));

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @Autowired
    private TodoRepository todoRepository;

    @BeforeEach
    void clean() {
        todoRepository.deleteAll();
    }

    @Test
    @DisplayName("findWithFilters supports search, completed filter, sort and offset")
    void findWithFilters_searchAndPagination() {
        Instant base = Instant.parse("2026-07-14T10:00:00Z");
        todoRepository.save(todo("Alpha Task", false, Priority.LOW, base, null));
        todoRepository.save(todo("Beta Task", true, Priority.HIGH, base.plusSeconds(10), null));
        todoRepository.save(todo("Alpha Again", false, Priority.MEDIUM, base.plusSeconds(20), null));

        List<Todo> page =
                todoRepository.findWithFilters("alpha", false, null, null, "createdAt", "desc", 0, 10);

        assertThat(page).hasSize(2);
        assertThat(page.get(0).getTitle()).isEqualTo("Alpha Again");
        assertThat(todoRepository.countWithFilters("alpha", false, null, null)).isEqualTo(2L);
    }

    @Test
    @DisplayName("count and find honor priority filter")
    void filterByPriority() {
        Instant now = Instant.now();
        todoRepository.save(todo("P1", false, Priority.URGENT, now, null));
        todoRepository.save(todo("P2", false, Priority.LOW, now, null));

        assertThat(todoRepository.countWithFilters(null, null, Priority.URGENT, null)).isEqualTo(1L);
        assertThat(todoRepository.findWithFilters(null, null, Priority.URGENT, null, "createdAt", "asc", 0, 5))
                .extracting(Todo::getTitle)
                .containsExactly("P1");
    }

    @Test
    @DisplayName("scopes collaborative todos separately from personal list")
    void scopesByCollaborationId() {
        Instant now = Instant.now();
        todoRepository.save(todo("Personal", false, Priority.LOW, now, null));
        todoRepository.save(todo("Room A", false, Priority.LOW, now, "room-a"));
        todoRepository.save(todo("Room B", false, Priority.LOW, now, "room-b"));

        assertThat(todoRepository.countWithFilters(null, null, null, null)).isEqualTo(1L);
        assertThat(todoRepository.findWithFilters(null, null, null, "room-a", "createdAt", "desc", 0, 10))
                .extracting(Todo::getTitle)
                .containsExactly("Room A");
    }

    private Todo todo(
            String title, boolean completed, Priority priority, Instant createdAt, String collaborationId) {
        return Todo.builder()
                .title(title)
                .description("")
                .completed(completed)
                .priority(priority)
                .collaborationId(collaborationId)
                .createdAt(createdAt)
                .updatedAt(createdAt)
                .build();
    }
}
