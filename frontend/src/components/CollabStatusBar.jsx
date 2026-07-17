export default function CollabStatusBar({
  connection,
  onlineCount,
  collaborators,
  displayName,
}) {
  const statusClass =
    connection.status === 'connected'
      ? 'status-online'
      : connection.status === 'reconnecting' || connection.status === 'connecting'
        ? 'status-reconnect'
        : 'status-offline';

  return (
    <div className="collab-bar panel">
      <div className="collab-bar-main">
        <span className={`status-dot ${statusClass}`} aria-hidden="true" />
        <div>
          <strong>{connection.message}</strong>
          <div className="collab-meta">
            You are <em>{displayName}</em>
            {onlineCount > 0 ? ` · ${onlineCount} online` : ''}
          </div>
        </div>
      </div>
      {collaborators?.length ? (
        <div className="collab-avatars" title={collaborators.join(', ')}>
          {collaborators.slice(0, 6).map((name) => (
            <span key={name} className="chip">
              {name}
            </span>
          ))}
        </div>
      ) : null}
    </div>
  );
}
