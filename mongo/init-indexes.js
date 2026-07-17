// Runs once on first MongoDB container init.
// Spring Data also creates compound/single indexes via annotations when auto-index-creation=true.

db = db.getSiblingDB('todo_db');

db.todos.createIndex(
  { completed: 1, createdAt: -1 },
  { name: 'idx_completed_createdAt' }
);

db.todos.createIndex(
  { completed: 1, updatedAt: -1 },
  { name: 'idx_completed_updatedAt' }
);

db.todos.createIndex({ createdAt: -1 }, { name: 'idx_createdAt' });
db.todos.createIndex({ updatedAt: -1 }, { name: 'idx_updatedAt' });
db.todos.createIndex(
  { collaborationId: 1, createdAt: -1 },
  { name: 'idx_collab_createdAt' }
);
db.todos.createIndex(
  { collaborationId: 1, completed: 1, createdAt: -1 },
  { name: 'idx_collab_completed_createdAt' }
);

db.collaboration_sessions.createIndex(
  { collaborationId: 1 },
  { name: 'idx_collaborationId', unique: true }
);
db.collaboration_sessions.createIndex({ createdAt: -1 }, { name: 'idx_collab_session_createdAt' });

print('Todo indexes ensured');
