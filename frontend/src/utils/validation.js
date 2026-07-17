export function validateTodoForm({ title, description, priority }) {
  const errors = {};

  const trimmedTitle = (title || '').trim();
  if (!trimmedTitle) {
    errors.title = 'Title is required';
  } else if (trimmedTitle.length > 200) {
    errors.title = 'Title must be at most 200 characters';
  }

  if ((description || '').length > 2000) {
    errors.description = 'Description must be at most 2000 characters';
  }

  if (!priority) {
    errors.priority = 'Priority is required';
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
}
