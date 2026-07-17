package com.clevertap.todo.repository;

import com.clevertap.todo.document.Todo;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TodoRepository extends MongoRepository<Todo, String>, TodoCustomRepository {

    long deleteByCollaborationId(String collaborationId);
}
