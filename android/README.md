# NetSwitch Android Host

This directory contains the native Android host for the NetSwitch PWA and the first SNMPv2c collector implementation.

## Why native Android is required

A browser PWA cannot create arbitrary UDP sockets to query SNMP devices. The Android host packages the existing `frontend/` web assets in a WebView and runs SNMP transport code in Kotlin.

## Stack

- Kotlin and Android SDK; no Node.js or React runtime
- WebView for the existing HTML/CSS/JavaScript UI
- UDP socket transport for read-only SNMPv2c on UDP/161
- IF-MIB discovery for `ifName`, `ifDescr`, `ifAdminStatus`, and `ifOperStatus`
- Android Keystore AES-256-GCM storage for community strings
- Foreground service scaffold for user-started monitoring

## Implemented in this increment

- `UdpSnmpV2cClient` sends SNMPv2c GETNEXT requests over UDP and performs bounded walks of the four IF-MIB columns.
- SNMP request IDs, BER values, response errors, and timeout/retry handling are checked.
- A timeout or SNMP agent error is raised as a collection failure; it is never converted into interface status DOWN.
- `SnmpTarget` carries an opaque credential reference rather than a community string.
- `AndroidKeystoreCommunityStore` encrypts community strings using an Android Keystore AES/GCM key. Plaintext is returned only to the native SNMP client.
- The client runs on `Dispatchers.IO`, not the UI thread.

## Not yet integrated / verified

This is an implementation increment, not a release-ready collector. The following work remains:

- Add switch inventory and credential entry to the native/PWA bridge.
- Instantiate the client with the Keystore credential provider from the monitoring service.
- Add periodic polling, baseline persistence, two-successful-poll transition confirmation, and Android notifications.
- Add Room persistence and Android 13+ notification permission UX.
- Add automated BER/protocol tests and test against real switch vendors.
- Build and install an APK, then validate on a physical Android device and local LAN.

No APK build or physical-device SNMP test has been completed. The Android capability bridge therefore still reports live SNMP as unavailable until service wiring and device validation are complete.

## Network requirements

- Smartphone and switch must be on the same reachable Wi-Fi/LAN.
- The switch must allow SNMPv2c read-only queries from the phone's LAN IP.
- UDP port 161 must be reachable; the community string must match the switch configuration.
- Use a dedicated read-only community. SNMPv2c community strings are not encrypted on the network; use a trusted LAN and consider SNMPv3 authPriv for sensitive environments.
- Android Doze, Wi-Fi sleep, vendor battery controls, and foreground-service policy can interrupt long-running monitoring. Do not treat a phone as a guaranteed 24/7 appliance.

See [Android collector architecture](../docs/ANDROID-COLLECTOR.md).
