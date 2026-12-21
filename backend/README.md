# NetSwitch Backend

This directory is reserved for an optional centralized Phase 2 Go Monitoring API and server-side SNMP collector. For the selected single-smartphone direction, the primary collector is planned as a Kotlin Android foreground service under `android/`. No backend service is deployed yet.

## Runtime direction

- Language: Go (no Node.js runtime and no React).
- API: Go standard library HTTP server initially; middleware and routing can be selected during implementation.
- SNMP: Go SNMP library implementing IF-MIB GET/WALK.
- Database: PostgreSQL for production.
- Secrets: encrypted at rest; encryption key supplied via deployment secret manager/environment, never committed.
- Push: Web Push with VAPID, added after event persistence is stable.

## Security requirements

- Do not expose SNMP secrets to the PWA.
- Do not log request bodies for credential endpoints.
- Restrict SNMP target hosts to administrator-approved management subnets.
- Use read-only SNMP accounts.
- Distinguish SNMP timeout/unreachable from interface DOWN.
- Require HTTPS and authentication for inventory and event APIs.

## Planned layout

```text
backend/
  cmd/
    api/
    collector/
  internal/
    config/
    httpapi/
    inventory/
    snmp/
    events/
    storage/
    secrets/
```

## Current status

Planning only. The API and collector are not implemented and no live SNMP polling is taking place.
See [../docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) and [../docs/API.md](../docs/API.md).
