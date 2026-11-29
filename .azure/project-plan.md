# Project Plan

**Status**: Awaiting Integration
**Created**: 2026-11-29
**Mode**: AUGMENT

---

## 1. Project Overview

**Goal**: Add a polished React + Vite office-management frontend for listing, searching, updating, and deleting offices while preserving the existing Spring Boot REST API and PostgreSQL data model.

**App Type**: SPA + API

**API Login**: No

**Mode**: AUGMENT

**Deployment Plan**: No deployment plan found

---

## 2. Backend - Spring Boot

| Component | Technology |
|-----------|-----------|
| **Language** | Java |
| **Runtime** | JVM |
| **Framework** | Spring Boot 4.0.0 |
| **Package Manager** | Maven |
| **Test Runner** | JUnit |
| **Mocking Library** | Mockito |
| **Test Command** | ./mvnw test |
| **Orchestration** | docker-compose |

The existing backend remains unchanged. The frontend consumes the Office REST endpoints and the existing PostgreSQL `office` table. The Office API exposes `officeId` and `roomNumber`; `roomNumber` is the only editable field.

---

## 3. Frontend - Web App

| Component | Technology |
|-----------|-----------|
| **Language** | JavaScript |
| **Framework** | React + Vite |
| **Package Manager** | npm |
| **Test Runner** | vitest |
| **Mocking Library** | vi.mock |
| **Test Command** | npm test |

---

## 4. Services Required

| Azure Service | Role in App | Environment Variable | Default Value (Local) | Classification |
|---------------|------------|---------------------|----------------------|----------------|
| PostgreSQL | Primary data store reused by the existing Spring Boot API | DATABASE_URL | postgresql://${POSTGRES_USER}:${POSTGRES_PASSWORD}@localhost:5432/Clinic | Essential |

The frontend does not add a separate datastore. It communicates only with the existing API.

---

## 5. Prerequisites

### Run

| Tool | Service(s) | Installed | Version |
|------|------------|-----------|---------|
| Java | Backend | ✅ | 25.0.5.1 |
| Maven Wrapper | Backend | ✅ | 3.9.16 |
| Node.js | Frontend | ✅ | 22.22.1 |
| npm | Frontend | ✅ | 9.2.0 |
| PostgreSQL | Backend | ❓ | — |

### Debug

| Tool | Service(s) | Installed | Version |
|------|------------|-----------|---------|
| Docker | PostgreSQL | ✅ | 29.9.3 |
| Docker Compose | PostgreSQL | ✅ | v5.7.1 |
| Red Hat Java | Backend | ✅ | Installed |
| Java Debug | Backend | ✅ | Installed |
| Java Test Runner | Backend | ✅ | Installed |
| Java Dependency Viewer | Backend | ✅ | Installed |
| Containers | PostgreSQL | ✅ | Installed |

Double-check all ❓ tools are installed and configured before proceeding.

---

## 6. Design System & UI

**Component Library**: Fluent UI v9

**Style Direction**: Calm, clinical, and operational. Use a clean data-dense office table, crisp navy and teal accents, restrained elevation, and compact 8px spacing so administrators can scan room assignments quickly.

**Typography**: Segoe UI Variable, system-ui

### Color Palette

| Token | Hex | Usage |
|-------|-----|-------|
| `primary` | `#0F5B78` | Office search focus, primary update action, and active navigation |
| `accent` | `#2AA198` | Availability indicators and secondary highlights |
| `surface` | `#F4F7F8` | Application page background |
| `text` | `#17252A` | Office names, table labels, and primary content |
| `muted` | `#60777D` | Secondary metadata and table hints |
| `border` | `#CFDADC` | Table dividers and form/card borders |

### Pages

| Page | Route | Purpose | Layout |
|------|-------|---------|--------|
| Offices | `/` | Search all office records, review room numbers, and update or delete an office | `header, nav, main, table, actions, modal, footer` |

### Sample Content

```
Offices — Office:
| Room Number | Office ID | Status |
| Room 101    | 1         | Available |
| Room 204    | 2         | Assigned |
| Room 305    | 3         | Available |
| Room 410    | 4         | Assigned |

Update Office — Room number: Room 204
Search — Room number: 204
```

---

## 7. Project Structure

```
frontend/
├── index.html
├── package.json
├── vite.config.js
├── public/
└── src/
    ├── App.jsx
    ├── main.jsx
    ├── components/
    │   ├── OfficeTable.jsx
    │   ├── OfficeSearch.jsx
    │   └── OfficeDialog.jsx
    ├── services/
    │   └── officeApi.js
    └── styles/
        └── app.css
```

---

## 8. Route Definitions

| # | Method | Path | Description | Request Body | Response Body | Status Codes |
|---|--------|------|-------------|-------------|--------------|-------------|
| 1 | GET | `/api/offices` | List all office records | — | `Office[]` | 200 |
| 2 | GET | `/api/offices/{id}` | Get one office record | — | `Office` | 200, 404 |
| 3 | PUT | `/api/offices/{id}` | Update the roomNumber field | `{ roomNumber: string }` | `Office` | 200, 400, 404 |
| 4 | DELETE | `/api/offices/{id}` | Delete an unassigned office | — | `{ message, officeId }` | 200, 409 |

---

## 9. Next Steps

1. Run **azure-project-scaffold** to execute this plan
2. Run **azure-project-integrate** to wire the frontend to live data, smoke-test the backend, and create the migrations
3. Run **azure-debug-plan** → **azure-debug-generate** for Docker emulators and VS Code debugging
4. Run the **azure-deploy** agent when ready; it uses **azure-app-onboard** for architecture, cost estimation, IaC generation, provisioning, and health verification
