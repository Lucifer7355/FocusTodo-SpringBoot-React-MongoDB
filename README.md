# FocusTodo

A small full-stack todo app with real-time collaboration. Built as a take-home / interview-style project — personal lists over REST, shared rooms over WebSockets.

**Stack:** React (Vite) · Spring Boot 3 / Java 21 · MongoDB 7 · Docker Compose

---

## What you get

- CRUD todos with search, filters, sort, and offset pagination
- Priority levels + optimistic locking (`version` → `409` on conflict)
- Shareable collab rooms (`/collab/{id}`) — open the link in another tab and edits show up live
- Swagger at `/swagger-ui.html`

Collab is bolted onto the existing todo APIs rather than a separate product. Rooms live in Mongo; who's online right now is kept in memory on the backend (fine for a single instance — see notes below).

---

## Run it

Easiest path is Docker:

```bash
docker compose up --build
```

| | |
|---|---|
| App | http://localhost:3000 |
| API | http://localhost:8080/api/v1 |
| Swagger | http://localhost:8080/swagger-ui.html |
| Mongo | `localhost:27017` / db `todo_db` |

```bash
docker compose down        # stop
docker compose down -v     # stop + wipe mongo volume
```

Copy `.env.example` → `.env` if you want to change ports or CORS.

### Without Docker

Needs JDK 21, Maven 3.9+, Node 20+, and Mongo on `localhost:27017`.

```bash
# terminal 1
cd backend && mvn spring-boot:run

# terminal 2
cd frontend && npm install && npm run dev
```

Frontend dev server: http://localhost:5173  
Point `frontend/.env` at the API (`VITE_API_BASE_URL=http://localhost:8080/api/v1`).

```bash
cd backend && mvn test
cd frontend && npm test
```

Repo tests that need Testcontainers skip if Docker isn't around.

---

## Collaboration (quick walkthrough)

1. From your personal list, hit **Share collaborate**
2. Share `/collab/{uuid}` (or open it in an incognito window)
3. Changes fan out over STOMP/SockJS on `/ws`

Same todo REST endpoints — pass `collaborationId` to scope the list. On join, the client gets a full sync snapshot, then applies incremental events (`TODO_CREATED`, `TODO_UPDATED`, …, `USER_JOINED` / `USER_LEFT`).

Room metadata is durable (`collaboration_sessions`). Presence + event sequence numbers are in-memory — if you run multiple backend replicas you'll want Redis (or similar) for presence and a real STOMP broker relay. Sticky sessions alone aren't enough when publish and subscribe land on different nodes.

---

## API cheat sheet

Base: `/api/v1`

| Method | Path | Notes |
|--------|------|--------|
| `POST` | `/todos` | create |
| `GET` | `/todos` | list — `search`, `completed`, `priority`, `collaborationId`, `offset`, `limit`, `sortBy`, `sortDir` |
| `GET` | `/todos/{id}` | |
| `PUT` | `/todos/{id}` | partial update; send `version` for concurrency |
| `DELETE` | `/todos/{id}` | `204` |
| `POST` | `/collaborations` | create room (optional seed from personal todos) |
| `GET` | `/collaborations/{id}` | room + online count + todo count |
| `GET` | `/collaborations?ownerId=` | rooms for an owner |
| `DELETE` | `/collaborations/{id}` | room + its todos |

There's a Postman collection under `postman/`.

Example list call:

```http
GET /api/v1/todos?search=interview&completed=false&offset=0&limit=10
```

Responses wrap payload in `{ success, message, data, timestamp }`. Validation failures come back as `400` with `fieldErrors`.

---

## Layout

```text
backend/     Spring Boot API (controllers → services → repos)
frontend/    React SPA
mongo/       index bootstrap for the compose mongo container
postman/     API collection
docker-compose.yml
```

Hot paths are indexed for common filters (`completed` + time, and `collaborationId` + time). Title search is a case-insensitive substring — fine at demo scale, not something you'd index with a plain B-tree.

---

## Things I deliberately skipped

- Auth / multi-tenant isolation — out of scope for v1
- Cursor pagination — offset is simpler; deep pages will hurt eventually
- Horizontal scaling of WS — needs an external broker (called out above)
- Fancy CQRS / event sourcing — plain REST + STOMP fan-out was enough

---

## Env vars

| Var | Where | Default-ish |
|-----|--------|-------------|
| `MONGODB_URI` | backend | `mongodb://localhost:27017/todo_db` |
| `SERVER_PORT` | backend | `8080` |
| `CORS_ALLOWED_ORIGINS` | backend | localhost frontend ports |
| `VITE_API_BASE_URL` | frontend build | `http://localhost:8080/api/v1` |
| `MONGO_PORT` / `BACKEND_PORT` / `FRONTEND_PORT` | compose | `27017` / `8080` / `3000` |
