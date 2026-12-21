# NetSwitch Android Host

This directory is the planned native Android host for the NetSwitch PWA and SNMP collector.

## Why native Android is required

A browser PWA cannot create arbitrary UDP sockets to query SNMP devices. The Android host will package the existing `frontend/` web assets in a WebView and run the collector in Kotlin.

## Planned stack

- Kotlin and Android SDK
- Gradle Kotlin DSL
- WebView for the existing HTML/CSS/JavaScript UI
- Foreground service for user-started monitoring
- UDP socket transport and SNMPv2c read-only polling initially
- Room/SQLite for local inventory, interface snapshots, and event history
- Android Keystore-backed encryption for SNMP credentials
- Android notification channels for port transition alerts

No Node.js or React runtime is required.

## Development status

An initial Android project scaffold has been committed: Gradle Kotlin DSL, WebView host, a restricted JavaScript bridge, a foreground-service shell, and SNMP/repository interfaces. This is not yet a working collector: UDP SNMP, secure credential storage, Room persistence, port transition detection, PWA bridge integration, and Android notification permission flow remain to be implemented. No APK has been built or device-tested yet.

See [Android collector architecture](../docs/ANDROID-COLLECTOR.md).
