import { useCallback, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import CollabStatusBar from '../components/CollabStatusBar';
import ErrorBanner from '../components/ErrorBanner';
import Pagination from '../components/Pagination';
import TodoFilters from '../components/TodoFilters';
import TodoForm from '../components/TodoForm';
import TodoList from '../components/TodoList';
import { useCollaboration } from '../hooks/useCollaboration';
import { useTodos } from '../hooks/useTodos';

export default function CollaborationPage() {
  const { collaborationId } = useParams();
  const {
    items,
    total,
    hasMore,
    loading,
    mutating,
    error,
    filters,
    updateFilters,
    createTodo,
    updateTodo,
    deleteTodo,
    setError,
    applyRemoteEvent,
  } = useTodos({ collaborationId });

  const onEvent = useCallback(
    (event) => {
      applyRemoteEvent(event);
    },
    [applyRemoteEvent]
  );

  const { connection, onlineCount, collaborators, displayName } = useCollaboration({
    collaborationId,
    enabled: Boolean(collaborationId),
    onEvent,
  });

  const [searchEcho, setSearchEcho] = useState(filters.search);
  const searchTimer = useRef(null);

  const handleFilterChange = (patch) => {
    if (Object.prototype.hasOwnProperty.call(patch, 'search')) {
      setSearchEcho(patch.search);
      if (searchTimer.current) clearTimeout(searchTimer.current);
      searchTimer.current = setTimeout(() => updateFilters(patch), 350);
      return;
    }
    updateFilters(patch);
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this todo for everyone in the room?')) return;
    await deleteTodo(id);
  };

  return (
    <div className="app-shell">
      <header className="brand-bar">
        <div>
          <h1>FocusTodo · Live</h1>
          <p>
            Shared room <code>{collaborationId}</code> — changes stream to all collaborators.
          </p>
        </div>
        <Link
          to="/"
          className="btn btn-ghost"
          style={{ color: '#e8f5f0', borderColor: 'rgba(232,245,240,0.35)', textDecoration: 'none' }}
        >
          Personal list
        </Link>
      </header>

      <CollabStatusBar
        connection={connection}
        onlineCount={onlineCount}
        collaborators={collaborators}
        displayName={displayName}
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="layout">
        <TodoForm onSubmit={createTodo} submitting={mutating} />

        <section className="panel">
          <TodoFilters
            filters={{ ...filters, search: searchEcho }}
            onChange={handleFilterChange}
            disabled={false}
          />
          <TodoList
            items={items}
            loading={loading && connection.status !== 'connected'}
            busy={mutating}
            onToggle={(id, payload) => updateTodo(id, payload)}
            onDelete={handleDelete}
          />
          <Pagination
            offset={filters.offset}
            limit={filters.limit}
            total={total}
            hasMore={hasMore}
            disabled={loading || mutating}
            onChange={updateFilters}
          />
        </section>
      </div>
    </div>
  );
}
