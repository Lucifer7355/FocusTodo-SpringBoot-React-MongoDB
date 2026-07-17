export default function LoadingSpinner({ label = 'Loading todos…' }) {
  return (
    <div className="loading" role="status" aria-live="polite">
      <div className="spinner" />
      <p>{label}</p>
    </div>
  );
}
