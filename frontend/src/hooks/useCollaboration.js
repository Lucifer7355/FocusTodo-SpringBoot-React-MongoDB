import { useEffect, useRef, useState } from 'react';
import { createCollabClient } from '../collaboration/collabClient';
import { getCollaboratorIdentity } from '../collaboration/collabConfig';

export function useCollaboration({ collaborationId, enabled, onEvent }) {
  const [connection, setConnection] = useState({
    status: 'offline',
    message: 'Offline',
  });
  const [onlineCount, setOnlineCount] = useState(0);
  const [collaborators, setCollaborators] = useState([]);
  const clientRef = useRef(null);
  const identity = getCollaboratorIdentity();

  useEffect(() => {
    if (!enabled || !collaborationId) {
      return undefined;
    }

    const client = createCollabClient({
      collaborationId,
      collaboratorId: identity.collaboratorId,
      displayName: identity.displayName,
      onStatus: setConnection,
      onEvent: (event) => {
        if (
          event.eventType === 'USER_JOINED' ||
          event.eventType === 'USER_LEFT' ||
          event.eventType === 'PRESENCE' ||
          event.eventType === 'SYNC_RESPONSE'
        ) {
          if (typeof event.payload?.onlineCount === 'number') {
            setOnlineCount(event.payload.onlineCount);
          }
          if (Array.isArray(event.payload?.collaborators)) {
            setCollaborators(event.payload.collaborators);
          } else if (event.payload?.collaborators instanceof Set) {
            setCollaborators([...event.payload.collaborators]);
          }
        }
        onEvent?.(event);
      },
    });
    clientRef.current = client;

    return () => {
      client.disconnect();
      clientRef.current = null;
    };
  }, [collaborationId, enabled, identity.collaboratorId, identity.displayName, onEvent]);

  return {
    connection,
    onlineCount,
    collaborators,
    displayName: identity.displayName,
    collaboratorId: identity.collaboratorId,
    requestSync: () => clientRef.current?.requestSync(),
  };
}
