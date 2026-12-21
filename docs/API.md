# NetSwitch Monitoring API — v1 draft

Base path: `/api/v1`

All endpoints except health checks require authenticated HTTPS. JSON requests and responses use UTF-8. This is the initial contract for Phase 2; it is not implemented yet.

## Common rules

- IDs are opaque strings.
- Timestamps are RFC 3339 UTC.
- Secrets are write-only. API responses never return SNMP community strings, passwords, authentication keys, or privacy keys.
- Validation errors use HTTP 400; unauthenticated requests 401; forbidden requests 403; missing resources 404; conflicts 409; unexpected failures 500.
- Pagination uses `limit` and `cursor` where applicable.

## Health

### GET /healthz
Liveness check. Returns `200` while the process is running.

### GET /readyz
Readiness check. Returns `200` only when required dependencies are available.

## Switch inventory

### GET /switches
Optional query: `q`, `status`, `limit`, `cursor`.

### POST /switches
Example request:

```json
{
  "name": "SW-Core",
  "host": "192.168.1.1",
  "location": "Server Room",
  "vendor": "Generic",
  "model": "",
  "snmp": {
    "version": "v2c",
    "port": 161,
    "timeout_seconds": 3,
    "retries": 1,
    "community": "write-only-secret"
  },
  "enabled": true
}
```

For SNMPv3, the `snmp` object contains username, security level, authentication protocol, privacy protocol, and corresponding write-only secrets. The server validates and stores secrets in its secret store; it never echoes them.

### GET /switches/{switch_id}
Returns redacted switch configuration, reachability, and last successful poll time.

### PATCH /switches/{switch_id}
Updates non-secret fields. Secret rotation is a separate explicit operation.

### DELETE /switches/{switch_id}
Deletes or disables the switch according to retention policy. The final implementation must define event retention behavior.

### POST /switches/{switch_id}/credentials
Rotates SNMP credentials. Request body is write-only and must not be logged.

### POST /switches/{switch_id}/test
Performs a bounded SNMP connectivity test and returns a result without exposing secrets.

## Interfaces and monitoring

### GET /switches/{switch_id}/ports
Returns discovered interfaces including `if_index`, `if_name`, `if_descr`, `admin_status`, `oper_status`, `monitoring_enabled`, and `last_polled_at`.

### PATCH /ports/{port_id}/monitoring
Request: `{"enabled": true}`.

### GET /dashboard
Returns counts for switches (up/down/unknown), monitored ports (up/down/unknown), latest poll time, and recent events. Stale data must be identified explicitly.

## Events

### GET /events
Filters: `switch_id`, `port_id`, `transition`, `from`, `to`, `limit`, `cursor`.

An event contains `id`, `switch_id`, `switch_name`, `port_id`, `if_name`, `previous_status`, `current_status`, and `detected_at`.

### POST /events/{event_id}/acknowledge
Acknowledges an event for the authenticated user.

## CSV

### POST /switches/import
Multipart upload or validated CSV payload. The server returns a preview with row-level errors and duplicate candidates. Import is committed only after explicit confirmation.

### GET /switches/export
Returns UTF-8 CSV. SNMP credentials are always omitted.

## Push

### POST /push/subscribe
Stores a browser PushSubscription for the authenticated user.

### DELETE /push/subscribe
Removes the current browser subscription.

## Event semantics

- Port events are generated only from successful SNMP observations.
- A polling timeout is a switch communication issue, not a port DOWN transition.
- First poll establishes baseline.
- Default transition debounce is two consecutive successful polls showing the new state.
- Repeated polls with an unchanged state do not create duplicate events.
