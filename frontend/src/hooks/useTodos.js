import { useCallback, useEffect, useRef, useState } from 'react';
import { todoApi } from '../api/todoApi';

const initialFilters = {
  search: '',
  completed: '',
  priority: '',
  sort: 'createdAt:desc',
  offset: 0,
  limit: 10,
};

/**
 * @param {{ collaborationId?: string, suppressRemoteRefetch?: boolean }} options
 */
export function useTodos(options = {}) {
  const { collaborationId = null } = options;
  const [filters, setFilters] = useState(initialFilters);
  const [items, setItems] = useState([]);
  const [total, setTotal] = useState(0);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);
  const [mutating, setMutating] = useState(false);
  const [error, setError] = useState(null);
  const pendingOptimistic = useRef(new Set());

  const fetchTodos = useCallback(
    async (activeFilters) => {
      setLoading(true);
      setError(null);
      try {
        const [sortBy, sortDir] = activeFilters.sort.split(':');
        const params = {
          offset: activeFilters.offset,
          limit: activeFilters.limit,
          sortBy,
          sortDir,
        };
        if (collaborationId) params.collaborationId = collaborationId;
        if (activeFilters.search.trim()) params.search = activeFilters.search.trim();
        if (activeFilters.completed !== '') params.completed = activeFilters.completed === 'true';
        if (activeFilters.priority) params.priority = activeFilters.priority;

        const response = await todoApi.list(params);
        const page = response.data;
        setItems(page.items || []);
        setTotal(page.total || 0);
        setHasMore(Boolean(page.hasMore));
      } catch (err) {
        setError(err.message || 'Failed to load todos');
        setItems([]);
        setTotal(0);
        setHasMore(false);
      } finally {
        setLoading(false);
      }
    },
    [collaborationId]
  );

  useEffect(() => {
    fetchTodos(filters);
  }, [filters, fetchTodos]);

  const updateFilters = (patch) => {
    setFilters((prev) => ({
      ...prev,
      ...patch,
      offset: Object.prototype.hasOwnProperty.call(patch, 'offset') ? patch.offset : 0,
    }));
  };

  const createTodo = async (payload) => {
    setMutating(true);
    setError(null);
    try {
      const body = collaborationId ? { ...payload, collaborationId } : payload;
      const response = await todoApi.create(body);
      const created = response.data;
      if (created?.id) {
        pendingOptimistic.current.add(created.id);
        setItems((prev) => [created, ...prev.filter((t) => t.id !== created.id)]);
        setTotal((prev) => prev + 1);
      }
      setFilters((prev) => ({ ...prev, offset: 0 }));
      return created;
    } catch (err) {
      setError(err.message || 'Failed to create todo');
      throw err;
    } finally {
      setMutating(false);
    }
  };

  const updateTodo = async (id, payload) => {
    setMutating(true);
    setError(null);
    const previous = items.find((t) => t.id === id);
    if (previous) {
      pendingOptimistic.current.add(id);
      setItems((prev) =>
        prev.map((t) =>
          t.id === id
            ? {
                ...t,
                ...payload,
                completed: payload.completed !== undefined ? payload.completed : t.completed,
              }
            : t
        )
      );
    }
    try {
      const response = await todoApi.update(id, payload);
      const updated = response.data;
      setItems((prev) => prev.map((t) => (t.id === id ? updated : t)));
      return updated;
    } catch (err) {
      if (previous) {
        setItems((prev) => prev.map((t) => (t.id === id ? previous : t)));
      }
      setError(err.message || 'Failed to update todo');
      throw err;
    } finally {
      setMutating(false);
    }
  };

  const deleteTodo = async (id) => {
    setMutating(true);
    setError(null);
    const snapshot = items;
    pendingOptimistic.current.add(id);
    setItems((prev) => prev.filter((t) => t.id !== id));
    setTotal((prev) => Math.max(0, prev - 1));
    try {
      await todoApi.remove(id);
      const nextOffset =
        snapshot.length === 1 && filters.offset > 0
          ? Math.max(0, filters.offset - filters.limit)
          : filters.offset;
      if (nextOffset !== filters.offset) {
        setFilters({ ...filters, offset: nextOffset });
      }
    } catch (err) {
      setItems(snapshot);
      setTotal(snapshot.length);
      setError(err.message || 'Failed to delete todo');
      throw err;
    } finally {
      setMutating(false);
    }
  };

  /** Apply incremental WebSocket events without full refetch. */
  const applyRemoteEvent = useCallback((event) => {
    if (!event?.eventType) return;

    if (event.eventType === 'SYNC_RESPONSE') {
      const todos = event.payload?.todos || [];
      setItems(todos);
      setTotal(todos.length);
      setHasMore(false);
      setLoading(false);
      return;
    }

    const todo = event.payload?.todo;
    const deletedId = event.payload?.id;

    if (event.eventType === 'TODO_CREATED' && todo) {
      if (pendingOptimistic.current.has(todo.id)) {
        pendingOptimistic.current.delete(todo.id);
        setItems((prev) => prev.map((t) => (t.id === todo.id ? todo : t)));
        return;
      }
      setItems((prev) => {
        if (prev.some((t) => t.id === todo.id)) {
          return prev.map((t) => (t.id === todo.id ? todo : t));
        }
        return [todo, ...prev];
      });
      setTotal((prev) => prev + 1);
      return;
    }

    if (
      (event.eventType === 'TODO_UPDATED' || event.eventType === 'TODO_COMPLETED') &&
      todo
    ) {
      if (pendingOptimistic.current.has(todo.id)) {
        pendingOptimistic.current.delete(todo.id);
      }
      setItems((prev) => {
        const exists = prev.some((t) => t.id === todo.id);
        if (!exists) return [todo, ...prev];
        return prev.map((t) => {
          if (t.id !== todo.id) return t;
          // Prefer higher version on conflict
          if (t.version != null && todo.version != null && t.version > todo.version) return t;
          return todo;
        });
      });
      return;
    }

    if (event.eventType === 'TODO_DELETED' && deletedId) {
      if (pendingOptimistic.current.has(deletedId)) {
        pendingOptimistic.current.delete(deletedId);
      }
      setItems((prev) => {
        const next = prev.filter((t) => t.id !== deletedId);
        if (next.length !== prev.length) {
          setTotal((t) => Math.max(0, t - 1));
        }
        return next;
      });
    }
  }, []);

  const refresh = () => fetchTodos(filters);

  return {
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
    applyRemoteEvent,
    setItems,
    setTotal,
  };
}
