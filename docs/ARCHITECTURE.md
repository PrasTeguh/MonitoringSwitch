# NetSwitch Architecture — Phase 2

## Status and scope

This document defines the implementation boundary for real SNMP monitoring. The current `frontend/` directory remains a native HTML/CSS/JavaScript PWA. It is a demo inventory and dashboard until it is connected to the backend described here.

## Components

1. **PWA** — Android-first static application. It calls the Monitoring API over HTTPS. It must never receive SNMP community strings or SNMPv3 secrets.
2. **Monitoring API** — Go HTTP service. It authenticates users, validates inventory changes, returns dashboard/port/event data, and manages notification subscriptions.
3. **SNMP collector** — Go service running on a host that can reach the managed switches over UDP/161. It polls IF-MIB using read-only SNMP credentials.
4. **Storage** — relational database for inventory, credential references, poll snapshots, events, users, and push subscriptions. PostgreSQL is the production target.
5. **Push delivery** — Web Push using VAPID. Push delivery is optional; persisted events remain the source of truth.

For a single-phone installation, see [Android-native collector architecture](ANDROID-COLLECTOR.md): a Kotlin foreground service can poll switches locally while the PWA runs in a WebView. A plain browser PWA cannot send arbitrary SNMP UDP packets. The centralized Go API/collector architecture below remains an optional multi-user/server deployment path.

## Network and trust boundaries

- Android clients connect to the API using HTTPS.
- The collector connects to switches on the management network using UDP/161.
- Only the collector can read SNMP secrets.
- Secrets are encrypted at rest using a key supplied outside the database (environment/secret manager); never commit keys or credentials.
- The API returns a credential reference and redacted switch configuration only.
- Do not expose the collector's SNMP interface directly to the public internet.
- Restrict outbound SNMP targets to approved management subnets to reduce SSRF/network pivot risk.
- Use SNMPv3 authPriv where supported; otherwise use read-only SNMPv2c and tightly restrict network access.

## Polling and state model

Poll each enabled switch on a configurable interval. Read `ifName`, `ifDescr`, `ifAdminStatus`, and `ifOperStatus` from IF-MIB.

Operational status mapping:
- `up(1)` → `up`
- `down(2)` → `down`
- `testing(3)`, `unknown(4)`, `dormant(5)`, `notPresent(6)`, `lowerLayerDown(7)` → preserve a specific non-UP state or map to `unknown` in the first release.

A timeout, authentication failure, or unreachable device is a **poll failure**, not a port DOWN event. Keep device reachability separate from interface operational state.

For each successful poll:
1. Store the latest interface snapshot and poll timestamp.
2. Compare each monitored interface with its last valid operational state.
3. Require two consecutive successful observations of a changed state before creating an event (initial default debounce).
4. Create one event per confirmed transition; do not create repeat events while state remains unchanged.
5. Deliver push asynchronously after event persistence.

The first successful poll initializes baseline state and must not create change events.

## Initial deployment topology

For a small installation, deploy the API and collector on a Linux host inside the switch management network. Put the API behind HTTPS reverse proxy. Use PostgreSQL and a persistent volume for encrypted data/backups. Configure firewall rules so only the collector can reach switch management IPs on UDP/161.

GitHub Pages can host the static PWA only. It cannot host the Go collector or provide access to private switch networks.

## Delivery sequence

1. Lock API schema and CSV import/export behavior.
2. Implement Go API health/readiness and authentication boundary.
3. Implement encrypted credential storage and switch CRUD.
4. Implement IF-MIB polling and interface discovery.
5. Implement event debounce/history.
6. Add Web Push subscription and delivery.
7. Connect PWA to API and remove demo-only assumptions.

## Decisions to validate before production

- API authentication: local administrator account or existing identity provider.
- Database deployment and backup policy.
- VAPID key ownership and push retention.
- Supported switch vendors/models and SNMPv3 capabilities.
- Approved management subnet allowlist and polling interval limits.
