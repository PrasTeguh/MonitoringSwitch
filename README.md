# NetSwitch — SNMP Switch Monitor

Android-first PWA for switch inventory and port monitoring.

## Current status

**Phase 1 — PWA UI & Inventory (initial implementation)**

- Native HTML, CSS and JavaScript ES modules.
- No Node.js, React, build step or frontend framework.
- Responsive dashboard and mobile navigation.
- Switch inventory CRUD.
- CSV import/export (credentials are never exported).
- Demo data persisted in browser localStorage.
- PWA manifest and service worker application shell.

> Dashboard status is demo data only. Real SNMP polling is not implemented yet.

## Run locally

Because the app uses JavaScript ES modules and a service worker, serve the `frontend/` directory over HTTP(S). For example, use GitHub Pages after enabling Pages for the repository and selecting the appropriate publishing directory, or any static HTTPS host.

Open `frontend/index.html` through a local static web server during development. Do not open it as a `file://` URL.

## Project structure

- `PRD.md` — product requirements.
- `frontend/` — installable PWA UI.
- `docs/ARCHITECTURE.md` — backend, collector, network, and security architecture.
- `docs/API.md` — draft Monitoring API v1 contract.
- `docs/CSV-FORMAT.md` — safe CSV inventory format.
- `android/README.md` — native Android host and collector implementation plan.
- `docs/ANDROID-COLLECTOR.md` — smartphone-based collector architecture.
- `backend/README.md` — optional centralized Go backend plan.

## Security

SNMP credentials are intentionally not collected or stored by this demo frontend. Real SNMP requires a separate server-side collector/API because browsers cannot send SNMP UDP packets directly. Never commit SNMP community strings or SNMPv3 secrets.
