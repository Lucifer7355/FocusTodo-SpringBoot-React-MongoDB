import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { getWsEndpoint } from './collabConfig';

/**
 * STOMP over SockJS client with reconnect, eventId dedupe, and sequence ordering.
 */
export function createCollabClient({
  collaborationId,
  collaboratorId,
  displayName,
  onEvent,
  onStatus,
}) {
  const seenEventIds = new Set();
  let lastSequence = 0;
  let intentionalClose = false;

  const client = new Client({
    webSocketFactory: () => new SockJS(getWsEndpoint()),
    reconnectDelay: 2000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      onStatus?.({ status: 'connected', message: 'Connected' });
      client.subscribe(`/topic/collab/${collaborationId}`, (frame) => {
        let event;
        try {
          event = JSON.parse(frame.body);
        } catch {
          return;
        }
        if (event.eventId && seenEventIds.has(event.eventId)) {
          return;
        }
        if (event.eventId) {
          seenEventIds.add(event.eventId);
          if (seenEventIds.size > 500) {
            const first = seenEventIds.values().next().value;
            seenEventIds.delete(first);
          }
        }
        // Ignore out-of-order deltas (allow SYNC_RESPONSE anytime)
        if (
          event.eventType !== 'SYNC_RESPONSE' &&
          typeof event.sequence === 'number' &&
          event.sequence > 0 &&
          event.sequence <= lastSequence
        ) {
          return;
        }
        if (typeof event.sequence === 'number' && event.sequence > lastSequence) {
          lastSequence = event.sequence;
        }
        onEvent?.(event);
      });

      client.publish({
        destination: '/app/collab.join',
        body: JSON.stringify({ collaborationId, collaboratorId, displayName }),
      });
    },
    onDisconnect: () => {
      if (!intentionalClose) {
        onStatus?.({ status: 'disconnected', message: 'Disconnected — reconnecting…' });
      }
    },
    onStompError: (frame) => {
      onStatus?.({
        status: 'error',
        message: frame.headers?.message || 'STOMP error',
      });
    },
    onWebSocketClose: () => {
      if (!intentionalClose) {
        onStatus?.({ status: 'reconnecting', message: 'Connection lost — reconnecting…' });
      }
    },
  });

  onStatus?.({ status: 'connecting', message: 'Connecting…' });
  client.activate();

  return {
    requestSync() {
      if (!client.connected) return;
      client.publish({
        destination: '/app/collab.sync',
        body: JSON.stringify({ collaborationId, collaboratorId, displayName }),
      });
    },
    disconnect() {
      intentionalClose = true;
      client.deactivate();
      onStatus?.({ status: 'offline', message: 'Offline' });
    },
  };
}
