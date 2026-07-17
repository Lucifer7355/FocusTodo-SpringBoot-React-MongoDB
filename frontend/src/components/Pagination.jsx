export default function Pagination({ offset, limit, total, hasMore, onChange, disabled }) {
  const from = total === 0 ? 0 : offset + 1;
  const to = Math.min(offset + limit, total);
  const canPrev = offset > 0;
  const canNext = hasMore;

  return (
    <div className="pagination">
      <span>
        Showing {from}–{to} of {total}
      </span>
      <div className="actions">
        <button
          type="button"
          className="btn btn-ghost"
          disabled={disabled || !canPrev}
          onClick={() => onChange({ offset: Math.max(0, offset - limit) })}
        >
          Previous
        </button>
        <button
          type="button"
          className="btn btn-ghost"
          disabled={disabled || !canNext}
          onClick={() => onChange({ offset: offset + limit })}
        >
          Next
        </button>
      </div>
    </div>
  );
}
