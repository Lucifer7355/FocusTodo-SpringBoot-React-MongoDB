import { useRef, useState } from 'react';
import ErrorBanner from '../components/ErrorBanner';
import Pagination from '../components/Pagination';
import ShareCollabButton from '../components/ShareCollabButton';
import TodoFilters from '../components/TodoFilters';
import TodoForm from '../components/TodoForm';
import TodoList from '../components/TodoList';
import { useTodos } from '../hooks/useTodos';

export default function HomePage() {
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
    refresh,
    setError,
  } = useTodos();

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
    if (!window.confirm('Delete this todo?')) return;
    await deleteTodo(id);
  };

  return (
    <div className="app-shell">
      <header className="brand-bar">
        <div>
          <h1>FocusTodo</h1>
          <p>Personal list with optional real-time collaboration links.</p>
        </div>
        <div className="actions">
          <ShareCollabButton />
          <button
            type="button"
            className="btn btn-ghost"
            style={{ color: '#e8f5f0', borderColor: 'rgba(232,245,240,0.35)' }}
            onClick={refresh}
          >
            Refresh
          </button>
        </div>
      </header>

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
            loading={loading}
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
