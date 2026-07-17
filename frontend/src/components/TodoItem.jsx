function formatDate(value) {
  if (!value) return '—';
  try {
    return new Intl.DateTimeFormat(undefined, {
      dateStyle: 'medium',
      timeStyle: 'short',
    }).format(new Date(value));
  } catch {
    return value;
  }
}

export default function TodoItem({ todo, onToggle, onDelete, busy }) {
  return (
    <article className={`todo-item ${todo.completed ? 'done' : ''}`}>
      <input
        className="checkbox"
        type="checkbox"
        checked={todo.completed}
        disabled={busy}
        aria-label={`Mark ${todo.title} as ${todo.completed ? 'active' : 'completed'}`}
        onChange={() =>
          onToggle(todo.id, {
            completed: !todo.completed,
            version: todo.version,
          })
        }
      />

      <div>
        <h3 className="todo-title">{todo.title}</h3>
        {todo.description ? <p className="todo-desc">{todo.description}</p> : null}
        <div className="meta">
          <span className={`chip priority-${todo.priority}`}>{todo.priority}</span>
          <span className="chip">{todo.completed ? 'Done' : 'Active'}</span>
          <span className="chip">Created {formatDate(todo.createdAt)}</span>
          <span className="chip">Updated {formatDate(todo.updatedAt)}</span>
        </div>
      </div>

      <div className="item-actions">
        <button
          type="button"
          className="btn btn-danger"
          disabled={busy}
          onClick={() => onDelete(todo.id)}
        >
          Delete
        </button>
      </div>
    </article>
  );
}
