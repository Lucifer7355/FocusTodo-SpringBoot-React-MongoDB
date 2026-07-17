import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import TodoForm from '../components/TodoForm';

describe('TodoForm', () => {
  it('shows client-side validation when title is empty', async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();
    render(<TodoForm onSubmit={onSubmit} submitting={false} />);

    await user.click(screen.getByRole('button', { name: /add todo/i }));

    expect(screen.getByText(/title is required/i)).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('submits a valid todo', async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<TodoForm onSubmit={onSubmit} submitting={false} />);

    await user.type(screen.getByLabelText(/title/i), 'Write tests');
    await user.selectOptions(screen.getByLabelText(/^priority$/i), 'HIGH');
    await user.click(screen.getByRole('button', { name: /add todo/i }));

    expect(onSubmit).toHaveBeenCalledWith({
      title: 'Write tests',
      description: '',
      priority: 'HIGH',
      completed: false,
    });
  });
});
