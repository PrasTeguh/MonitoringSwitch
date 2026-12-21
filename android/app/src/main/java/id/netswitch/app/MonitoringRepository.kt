package id.netswitch.app

/**
 * Persistence contract. The production implementation should use Room and
 * Android Keystore-backed encryption for SNMP credentials.
 */
interface MonitoringRepository {
    suspend fun saveBaseline(switchId: String, ports: List<SnmpInterface>)
    suspend fun recordConfirmedTransition(
        switchId: String,
        ifIndex: Int,
        previousStatus: Int,
        currentStatus: Int
    )
}
