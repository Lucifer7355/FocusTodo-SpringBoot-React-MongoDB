import { describe, expect, it } from 'vitest';
import { validateTodoForm } from '../utils/validation';

describe('validateTodoForm', () => {
  it('requires title and priority', () => {
    const result = validateTodoForm({ title: '', description: '', priority: '' });
    expect(result.isValid).toBe(false);
    expect(result.errors.title).toBeTruthy();
    expect(result.errors.priority).toBeTruthy();
  });

  it('accepts a valid form', () => {
    const result = validateTodoForm({
      title: 'Ship feature',
      description: 'Details',
      priority: 'HIGH',
    });
    expect(result.isValid).toBe(true);
    expect(result.errors).toEqual({});
  });

  it('rejects overlong description', () => {
    const result = validateTodoForm({
      title: 'Ok',
      description: 'x'.repeat(2001),
      priority: 'LOW',
    });
    expect(result.isValid).toBe(false);
    expect(result.errors.description).toMatch(/2000/);
  });
});
