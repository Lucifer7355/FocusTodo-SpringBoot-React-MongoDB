# Notes

Random design notes so I don't have to re-derive them later.

## Mongo indexes

Personal list mostly hits `{ completed, createdAt }` or `{ createdAt }` alone.
Collab rooms hit `{ collaborationId, createdAt }` (and with `completed` when filtered).

No title index — search is `/substring/i`, which won't use a normal B-tree unless it's left-anchored. Fine for this size.

## Collab scaling

`CollaborationSessionManager` is a `ConcurrentHashMap` on one JVM. That's intentional for the demo.

To run more than one backend instance:

1. Move presence + sequence to Redis
2. Switch STOMP to an external broker relay (Rabbit / Redis)
3. Publish room events through that broker so every node can fan out

Until then, keep a single backend (or sticky sessions *and* accept that publish-on-wrong-node breaks).

## Optimistic lock

Todos have `@Version`. Clients should send the version they last saw on `PUT`. Mismatch → `409`. UI should refetch / merge rather than blindly retry the same body.
