# NetSwitch CSV Format

CSV is UTF-8 (UTF-8 with or without BOM), comma-delimited, with a header row. Fields containing commas, quotes, or line breaks must use standard CSV double-quote escaping.

## Supported columns

| Column | Required | Description |
|---|---:|---|
| name | Yes | Display name |
| host | Yes | IPv4, IPv6, or DNS hostname |
| location | No | Physical/site location |
| vendor | No | Vendor label |
| model | No | Model label |
| snmp_version | No | `v2c` or `v3`; defaults to `v2c` |
| snmp_port | No | UDP port; defaults to `161` |
| enabled | No | `true` or `false`; defaults to `true` |

## Example

```csv
name,host,location,vendor,model,snmp_version,snmp_port,enabled
SW-Core,192.168.1.1,Server Room,Cisco,Catalyst,v2c,161,true
SW-Access-01,192.168.1.2,Floor 1,Aruba,,v3,161,true
```

## Credentials and safety

- Do not include community strings, passwords, authentication keys, or privacy keys in CSV exports.
- Credential provisioning is a separate authenticated operation in the backend.
- Legacy CSV files containing a `community` column must not cause the frontend to persist or display that value. The import flow should warn that credential columns are ignored and ask the administrator to configure credentials securely after import.
- Preview all rows before import. Show row-level validation errors and duplicate host candidates.
- Never silently overwrite an existing switch. The user must explicitly choose skip or update for each duplicate group.
- Validate host values and restrict collector polling to configured management network ranges.
