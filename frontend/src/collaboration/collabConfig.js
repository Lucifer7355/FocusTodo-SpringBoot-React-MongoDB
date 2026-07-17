const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';

/** Derive SockJS endpoint from REST base, e.g. http://localhost:8080/ws */
export function getWsEndpoint() {
  try {
    const url = new URL(API_BASE);
    return `${url.protocol}//${url.host}/ws`;
  } catch {
    return 'http://localhost:8080/ws';
  }
}

export function getCollaboratorIdentity() {
  const key = 'focustodo.collaborator';
  const existing = localStorage.getItem(key);
  if (existing) {
    try {
      return JSON.parse(existing);
    } catch {
      /* fall through */
    }
  }
  const identity = {
    collaboratorId: crypto.randomUUID(),
    displayName: `Guest-${Math.floor(Math.random() * 900 + 100)}`,
  };
  localStorage.setItem(key, JSON.stringify(identity));
  return identity;
}
