package com.clevertap.todo.collaboration.repository;

import com.clevertap.todo.collaboration.document.CollaborationSession;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CollaborationSessionRepository extends MongoRepository<CollaborationSession, String> {

    Optional<CollaborationSession> findByCollaborationId(String collaborationId);

    boolean existsByCollaborationId(String collaborationId);

    List<CollaborationSession> findByOwnerIdOrderByLastActiveAtDesc(String ownerId);
}
