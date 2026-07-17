import { useState } from 'react';
import { PRIORITIES } from '../constants/priorities';
import { validateTodoForm } from '../utils/validation';

const emptyForm = {
  title: '',
  description: '',
  priority: 'MEDIUM',
  completed: false,
};

export default function TodoForm({ onSubmit, submitting }) {
  const [form, setForm] = useState(emptyForm);
  const [errors, setErrors] = useState({});

  const handleChange = (event) => {
    const { name, value, type, checked } = event.target;
    setForm((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const result = validateTodoForm(form);
    setErrors(result.errors);
    if (!result.isValid) return;

    await onSubmit({
      title: form.title.trim(),
      description: form.description.trim(),
      priority: form.priority,
      completed: form.completed,
    });
    setForm(emptyForm);
    setErrors({});
  };

  return (
    <form className="panel stack" onSubmit={handleSubmit} noValidate>
      <div>
        <h2 style={{ margin: 0, fontFamily: 'var(--font-display)' }}>New todo</h2>
        <p style={{ margin: '0.35rem 0 0', color: 'var(--ink-soft)', fontSize: '0.9rem' }}>
          Title, priority, and an optional note.
        </p>
      </div>

      <div className="field">
        <label htmlFor="title">Title</label>
        <input
          id="title"
          name="title"
          value={form.title}
          onChange={handleChange}
          maxLength={200}
          placeholder="Ship API pagination"
          aria-invalid={Boolean(errors.title)}
        />
        {errors.title ? <div className="field-error">{errors.title}</div> : null}
      </div>

      <div className="field">
        <label htmlFor="description">Description</label>
        <textarea
          id="description"
          name="description"
          value={form.description}
          onChange={handleChange}
          maxLength={2000}
          placeholder="Optional details"
          aria-invalid={Boolean(errors.description)}
        />
        {errors.description ? <div className="field-error">{errors.description}</div> : null}
      </div>

      <div className="field">
        <label htmlFor="priority">Priority</label>
        <select
          id="priority"
          name="priority"
          value={form.priority}
          onChange={handleChange}
          aria-invalid={Boolean(errors.priority)}
        >
          {PRIORITIES.map((p) => (
            <option key={p.value} value={p.value}>
              {p.label}
            </option>
          ))}
        </select>
        {errors.priority ? <div className="field-error">{errors.priority}</div> : null}
      </div>

      <label style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
        <input
          type="checkbox"
          name="completed"
          checked={form.completed}
          onChange={handleChange}
        />
        Mark as completed
      </label>

      <div className="actions">
        <button className="btn btn-primary" type="submit" disabled={submitting}>
          {submitting ? 'Saving…' : 'Add todo'}
        </button>
      </div>
    </form>
  );
}
