import { PAGE_SIZE_OPTIONS, PRIORITIES, SORT_OPTIONS } from '../constants/priorities';

export default function TodoFilters({ filters, onChange, disabled }) {
  return (
    <div className="toolbar">
      <div className="field">
        <label htmlFor="search">Search title</label>
        <input
          id="search"
          value={filters.search}
          disabled={disabled}
          placeholder="Search…"
          onChange={(e) => onChange({ search: e.target.value })}
        />
      </div>

      <div className="field">
        <label htmlFor="completed">Status</label>
        <select
          id="completed"
          value={filters.completed}
          disabled={disabled}
          onChange={(e) => onChange({ completed: e.target.value })}
        >
          <option value="">All</option>
          <option value="false">Active</option>
          <option value="true">Completed</option>
        </select>
      </div>

      <div className="field">
        <label htmlFor="priorityFilter">Priority</label>
        <select
          id="priorityFilter"
          value={filters.priority}
          disabled={disabled}
          onChange={(e) => onChange({ priority: e.target.value })}
        >
          <option value="">All</option>
          {PRIORITIES.map((p) => (
            <option key={p.value} value={p.value}>
              {p.label}
            </option>
          ))}
        </select>
      </div>

      <div className="field">
        <label htmlFor="sort">Sort</label>
        <select
          id="sort"
          value={filters.sort}
          disabled={disabled}
          onChange={(e) => onChange({ sort: e.target.value })}
        >
          {SORT_OPTIONS.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
      </div>

      <div className="field">
        <label htmlFor="limit">Page size</label>
        <select
          id="limit"
          value={filters.limit}
          disabled={disabled}
          onChange={(e) => onChange({ limit: Number(e.target.value) })}
        >
          {PAGE_SIZE_OPTIONS.map((n) => (
            <option key={n} value={n}>
              {n}
            </option>
          ))}
        </select>
      </div>
    </div>
  );
}
