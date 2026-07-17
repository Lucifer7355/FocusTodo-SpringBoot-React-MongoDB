import LoadingSpinner from './LoadingSpinner';
import TodoItem from './TodoItem';

export default function TodoList({ items, loading, busy, onToggle, onDelete }) {
  if (loading) {
    return <LoadingSpinner />;
  }

  if (!items.length) {
    return (
      <div className="empty">
        <p>No todos match these filters.</p>
      </div>
    );
  }

  return (
    <div className="todo-list">
      {items.map((todo) => (
        <TodoItem
          key={todo.id}
          todo={todo}
          busy={busy}
          onToggle={onToggle}
          onDelete={onDelete}
        />
      ))}
    </div>
  );
}
