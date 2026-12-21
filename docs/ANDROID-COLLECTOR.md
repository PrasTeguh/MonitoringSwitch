# NetSwitch Android-Native SNMP Collector

## Decision

The preferred deployment for a single-phone installation is an Android application that hosts the existing PWA UI and provides an Android-native SNMP collector. A plain installed PWA running in Chrome cannot open arbitrary UDP sockets for SNMP polling. Therefore, the collector must be implemented in native Android code (Kotlin), not in browser JavaScript.

## Target experience

- One Android application icon and one application installation.
- Existing HTML/CSS/JavaScript PWA is displayed in an Android WebView.
- A Kotlin service performs SNMP polling over the phone's Wi-Fi or Ethernet network.
- The WebView and native service communicate through a narrowly scoped JavaScript bridge.
- Port transitions are stored locally and surfaced through Android notifications.
- No Node.js, React, or cloud server is required for a single-phone/local-only first release.

## Components

1. **Web UI**: the current `frontend/` HTML/CSS/JavaScript interface.
2. **Android host**: Kotlin Android application with WebView, network permissions, notification channels, and lifecycle management.
3. **Collector service**: Kotlin foreground service for user-enabled monitoring sessions. It uses UDP sockets and an SNMP implementation to query IF-MIB.
4. **Local persistence**: Room/SQLite for switch inventory, credential references/secrets, interface snapshots, and event history. Credentials must be stored using Android Keystore-backed encryption.
5. **Native bridge**: exposes only validated operations to the PWA: list/start/stop monitoring, request a one-shot test, read port snapshots, and acknowledge events. Never expose raw credential values to JavaScript.

## Android constraints

- Android requires the appropriate network permissions; network operations must run off the UI thread.
- A foreground service must show a persistent notification while continuous monitoring is active. Respect Android foreground-service type and permission requirements for the target SDK.
- Android Doze, battery optimization, Wi-Fi sleep, OEM background limits, and force-stop can interrupt polling. Do not promise uninterrupted 24/7 monitoring on a phone.
- The app must explain that monitoring is active and provide a clear Stop control.
- Android 13+ notification permission must be requested at runtime before showing notifications.
- Local network connectivity is required. The phone must be able to route to the switch management IPs; guest Wi-Fi/client isolation may block access.
- The initial implementation should poll only while the user has explicitly started monitoring. Provide configurable polling interval with a conservative minimum (for example 30 seconds) and bounded timeouts/retries.

## SNMP behavior

- Support SNMPv2c read-only first; add SNMPv3 authPriv after the transport and credential model is verified.
- Discover interfaces using IF-MIB and retain ifIndex, ifName, ifDescr, ifAdminStatus, and ifOperStatus.
- A successful first poll establishes baseline; it does not generate transition alerts.
- Confirm transitions using two consecutive successful observations by default.
- A timeout, authentication error, or unreachable switch is a device poll failure, not a port DOWN event.
- Restrict targets to administrator-entered hosts and validate addresses. Never allow arbitrary URL schemes or shell commands.

## Security

- Do not store SNMP credentials in localStorage, browser IndexedDB, CSV, logs, or JavaScript-visible objects.
- Keep secrets in Android Keystore-protected encrypted storage.
- Use read-only SNMP credentials.
- Do not expose a generic UDP proxy through the JavaScript bridge. Bridge methods must be explicit and validate every argument.
- If remote sync is added later, use authenticated HTTPS API calls; never send SNMP secrets to GitHub Pages or a public API.
- Treat WebView content as trusted bundled/local content. Disable file access and unneeded WebView capabilities; do not expose the bridge to arbitrary remote pages.

## Repository direction

The native Android project will live under `android/` and use Gradle Kotlin DSL. The PWA remains under `frontend/`. A future Android build can package the PWA assets locally rather than depend on GitHub Pages at runtime.

Proposed structure:

```text
android/
  app/
    src/main/
      java/.../
        MainActivity.kt
        MonitoringService.kt
        SnmpClient.kt
        NativeBridge.kt
        MonitoringRepository.kt
      assets/
        (packaged PWA assets or build-time copy)
      AndroidManifest.xml
    build.gradle.kts
  build.gradle.kts
  settings.gradle.kts
```

## Implementation milestones

1. Create native Android host and load the PWA in WebView.
2. Add explicit JavaScript bridge and native inventory persistence.
3. Add SNMPv2c UDP polling and interface discovery.
4. Add state comparison, debounce, event history, and Android notifications.
5. Add secure credential storage and SNMPv3.
6. Test on real Android devices and target switch models; verify battery/background behavior.
7. Optionally add a remote API for multi-device access and centralized monitoring.

## Current status

Architecture decision only. The Android app, Kotlin collector, SNMP polling, secure credential store, and notifications have not yet been implemented or tested. The existing PWA remains a frontend demo.
