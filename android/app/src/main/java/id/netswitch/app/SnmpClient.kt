package id.netswitch.app

/**
 * SNMP transport boundary for the Android collector.
 *
 * Implementation must use UDP/161, enforce timeouts/retry limits, support
 * read-only IF-MIB queries, and distinguish transport failures from port DOWN.
 * No credentials may be passed to the WebView bridge or written to logs.
 */
interface SnmpClient {
    suspend fun discoverInterfaces(target: SnmpTarget): List<SnmpInterface>
    suspend fun pollInterfaces(target: SnmpTarget): List<SnmpInterface>
}

data class SnmpTarget(
    val host: String,
    val port: Int = 161,
    val version: Version = Version.V2C,
    val credentialReference: String
) {
    enum class Version { V2C, V3 }
}

data class SnmpInterface(
    val ifIndex: Int,
    val ifName: String,
    val ifDescr: String,
    val adminStatus: Int,
    val operStatus: Int
)

class SnmpNotImplementedException :
    UnsupportedOperationException("SNMP transport has not been implemented yet.")
