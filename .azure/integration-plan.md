# Integration Handoff

## Backend
- Project folder: repository root (`.`)
- Run: `./mvnw spring-boot:run`
- Port: `8080`
- Build: `./mvnw -q -DskipTests package`
- Smoke/health probe: `GET /api/offices` (no dedicated health endpoint is listed in the approved plan)

## Frontend
- Project folder: `frontend/`
- Install: `npm --prefix frontend install`
- Build: `npm --prefix frontend run build`
- Dev: `npm --prefix frontend run dev`
- API seam: `frontend/src/api/index.js` (`api`); `frontend/src/services/officeApi.js` re-exports the seam.
- Mock client: `frontend/src/api/mockClient.js`; fixtures: `frontend/src/mocks/data.js`; preview-state switcher: `frontend/src/api/previewState.js`. Replace the import in `src/api/index.js` with the live client, then delete the mock client, fixtures, and preview-state switcher.
- UI components: `frontend/src/components/`
- Vite proxies `/api` to `http://localhost:8080`.

## API routes from approved plan
- `GET /api/offices` → `Office[]`
- `GET /api/offices/{id}` → `Office`
- `PUT /api/offices/{id}` body `{ "roomNumber": "string" }` → `Office`
- `DELETE /api/offices/{id}` → `{ "message": "string", "officeId": "string" }`; assigned offices may return conflict.
- Existing backend also exposes `GET /api/offices/free` (outside the approved route inventory). Use this existing endpoint alongside `GET /api/offices` if the live UI must derive the Assigned/Available display; the Office JSON itself only has `officeId` and `roomNumber`.

## Database
- Existing PostgreSQL database, owned by the unchanged Spring Boot backend.
- Connection configuration remains in the existing backend environment/properties.
- Do not add a frontend datastore.
- No schema changes or seed data are required for this frontend integration.

## Shared types and service classification
- Shared types package: none; frontend currently defines its mock Office shape locally.
- Assignment state is preview-only in fixtures; live Office responses do not include an `assigned` property.
- Existing service: PostgreSQL via the Spring Boot API — Essential.
