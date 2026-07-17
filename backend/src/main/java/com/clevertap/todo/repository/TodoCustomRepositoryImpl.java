package com.clevertap.todo.repository;

import com.clevertap.todo.document.Priority;
import com.clevertap.todo.document.Todo;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
@RequiredArgsConstructor
public class TodoCustomRepositoryImpl implements TodoCustomRepository {

    private static final String FIELD_TITLE = "title";
    private static final String FIELD_COMPLETED = "completed";
    private static final String FIELD_PRIORITY = "priority";
    private static final String FIELD_COLLAB = "collaborationId";
    private static final String FIELD_CREATED_AT = "createdAt";
    private static final String FIELD_UPDATED_AT = "updatedAt";

    private final MongoTemplate mongoTemplate;

    @Override
    public List<Todo> findWithFilters(
            String search,
            Boolean completed,
            Priority priority,
            String collaborationId,
            String sortBy,
            String sortDir,
            int offset,
            int limit) {
        Query query = buildFilterQuery(search, completed, priority, collaborationId);
        query.with(Sort.by(resolveDirection(sortDir), resolveSortField(sortBy)));
        query.skip(offset).limit(limit);
        query.fields()
                .include(FIELD_TITLE)
                .include("description")
                .include(FIELD_COMPLETED)
                .include(FIELD_PRIORITY)
                .include(FIELD_COLLAB)
                .include(FIELD_CREATED_AT)
                .include(FIELD_UPDATED_AT)
                .include("version");
        return mongoTemplate.find(query, Todo.class);
    }

    @Override
    public long countWithFilters(String search, Boolean completed, Priority priority, String collaborationId) {
        Query query = buildFilterQuery(search, completed, priority, collaborationId);
        return mongoTemplate.count(query, Todo.class);
    }

    private Query buildFilterQuery(
            String search, Boolean completed, Priority priority, String collaborationId) {
        Query query = new Query();

        if (StringUtils.hasText(collaborationId)) {
            query.addCriteria(Criteria.where(FIELD_COLLAB).is(collaborationId));
        } else {
            // Personal / legacy list: missing field or explicit null
            query.addCriteria(new Criteria().orOperator(
                    Criteria.where(FIELD_COLLAB).exists(false),
                    Criteria.where(FIELD_COLLAB).is(null)));
        }

        if (StringUtils.hasText(search)) {
            String escaped = Pattern.quote(search.trim());
            query.addCriteria(Criteria.where(FIELD_TITLE).regex(escaped, "i"));
        }

        if (completed != null) {
            query.addCriteria(Criteria.where(FIELD_COMPLETED).is(completed));
        }

        if (priority != null) {
            query.addCriteria(Criteria.where(FIELD_PRIORITY).is(priority));
        }

        return query;
    }

    private String resolveSortField(String sortBy) {
        if (FIELD_UPDATED_AT.equalsIgnoreCase(sortBy)) {
            return FIELD_UPDATED_AT;
        }
        return FIELD_CREATED_AT;
    }

    private Sort.Direction resolveDirection(String sortDir) {
        if ("asc".equalsIgnoreCase(sortDir)) {
            return Sort.Direction.ASC;
        }
        return Sort.Direction.DESC;
    }
}
