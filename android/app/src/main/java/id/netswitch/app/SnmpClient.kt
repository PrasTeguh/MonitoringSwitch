package id.netswitch.app

package id.netswitch.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger

/**
 * Supplies a community string from encrypted native storage.
 * Implementations must never log or expose the returned value to the WebView.
 */
fun interface SnmpCommunityProvider {
    suspend fun readCommunity(credentialReference: String): String
}

interface SnmpClient {
    suspend fun discoverInterfaces(target: SnmpTarget): List<SnmpInterface>
    suspend fun pollInterfaces(target: SnmpTarget): List<SnmpInterface>
}

/**
 * Minimal SNMPv2c read-only IF-MIB client. Uses bounded GETNEXT walks over UDP.
 *
 * This intentionally avoids a JavaScript/browser SNMP implementation: all UDP
 * traffic and community handling remain inside the Android process.
 */
class UdpSnmpV2cClient(
    private val communities: SnmpCommunityProvider,
    private val timeoutMs: Int = DEFAULT_TIMEOUT_MS,
    private val maxRetries: Int = DEFAULT_RETRIES,
    private val maxRowsPerColumn: Int = DEFAULT_MAX_ROWS
) : SnmpClient {

    override suspend fun discoverInterfaces(target: SnmpTarget): List<SnmpInterface> =
        pollInterfaces(target)

    override suspend fun pollInterfaces(target: SnmpTarget): List<SnmpInterface> =
        withContext(Dispatchers.IO) {
            require(target.version == SnmpTarget.Version.V2C) {
                "This client supports SNMP v2c only."
            }
            require(target.host.isNotBlank()) { "Switch address is required." }
            require(target.port in 1..65535) { "Invalid SNMP UDP port." }

            val community = communities.readCommunity(target.credentialReference)
            require(community.isNotEmpty()) { "SNMP community is empty." }

            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                socket.connect(InetSocketAddress(target.host, target.port))

                val names = walkColumn(socket, community, target, IF_NAME)
                val descriptions = walkColumn(socket, community, target, IF_DESCR)
                val admin = walkColumn(socket, community, target, IF_ADMIN_STATUS)
                val oper = walkColumn(socket, community, target, IF_OPER_STATUS)

                val indices = (names.keys + descriptions.keys + admin.keys + oper.keys).toSortedSet()
                indices.map { index ->
                    SnmpInterface(
                        ifIndex = index,
                        ifName = names[index]?.asText().orEmpty()
                            .ifBlank { descriptions[index]?.asText().orEmpty() }
                            .ifBlank { "ifIndex $index" },
                        ifDescr = descriptions[index]?.asText().orEmpty(),
                        adminStatus = admin[index]?.asInteger() ?: STATUS_UNKNOWN,
                        operStatus = oper[index]?.asInteger() ?: STATUS_UNKNOWN
                    )
                }
            }
        }

    private fun walkColumn(
        socket: DatagramSocket,
        community: String,
        target: SnmpTarget,
        columnOid: List<Int>
    ): Map<Int, BerValue> {
        val values = linkedMapOf<Int, BerValue>()
        var cursor = columnOid
        repeat(maxRowsPerColumn) {
            val response = exchange(socket, community, cursor)
            val binding = response.bindings.singleOrNull()
                ?: throw SnmpProtocolException("SNMP response must contain one variable binding.")
            if (binding.oid.size <= columnOid.size || binding.oid.take(columnOid.size) != columnOid) {
                return values
            }
            if (binding.value.tag == TAG_END_OF_MIB_VIEW ||
                binding.value.tag == TAG_NO_SUCH_OBJECT ||
                binding.value.tag == TAG_NO_SUCH_INSTANCE) {
                return values
            }
            val index = binding.oid.last()
            if (index <= 0 || values.containsKey(index)) {
                throw SnmpProtocolException("Invalid or repeated IF-MIB index.")
            }
            values[index] = binding.value
            cursor = binding.oid
        }
        throw SnmpProtocolException("IF-MIB walk exceeded the configured row limit.")
    }

    private fun exchange(
        socket: DatagramSocket,
        community: String,
        oid: List<Int>
    ): SnmpResponse {
        val requestId = REQUEST_IDS.incrementAndGet()
        val request = SnmpBer.encodeGetNext(requestId, community, oid)
        val responseBuffer = ByteArray(65507)
        var lastError: IOException? = null

        repeat(maxRetries + 1) {
            try {
                socket.send(DatagramPacket(request, request.size))
                val packet = DatagramPacket(responseBuffer, responseBuffer.size)
                socket.receive(packet)
                val response = SnmpBer.decodeResponse(packet.data.copyOf(packet.length))
                if (response.requestId != requestId) {
                    throw SnmpProtocolException("SNMP request ID mismatch.")
                }
                if (response.errorStatus != 0) {
                    throw SnmpAgentException(response.errorStatus, response.errorIndex)
                }
                return response
            } catch (e: SocketTimeoutException) {
                lastError = e
            }
        }
        throw SnmpTimeoutException(
            "No SNMP response from ${targetAddress(socket)} after ${maxRetries + 1} attempt(s).",
            lastError
        )
    }

    private fun targetAddress(socket: DatagramSocket): String =
        socket.remoteSocketAddress?.toString() ?: "switch"

    private fun BerValue.asText(): String = when (tag) {
        TAG_OCTET_STRING -> bytes.toString(Charsets.UTF_8).trimEnd('\u0000')
        TAG_INTEGER -> integer.toString()
        else -> ""
    }

    private fun BerValue.asInteger(): Int? =
        if (tag == TAG_INTEGER || tag == TAG_COUNTER32 || tag == TAG_GAUGE32 ||
            tag == TAG_TIMETICKS || tag == TAG_COUNTER64) integer?.toInt() else null

    companion object {
        private const val DEFAULT_TIMEOUT_MS = 1500
        private const val DEFAULT_RETRIES = 1
        private const val DEFAULT_MAX_ROWS = 4096
        private const val STATUS_UNKNOWN = 0

        private val REQUEST_IDS = AtomicInteger(1000)
        private val IF_DESCR = oid("1.3.6.1.2.1.2.2.1.2")
        private val IF_ADMIN_STATUS = oid("1.3.6.1.2.1.2.2.1.7")
        private val IF_OPER_STATUS = oid("1.3.6.1.2.1.2.2.1.8")
        private val IF_NAME = oid("1.3.6.1.2.1.31.1.1.1.1")

        private fun oid(value: String) = value.split('.').map(String::toInt)
    }
}

data class SnmpTarget(
    val host: String,
    val port: Int = 161,
    val version: Version = Version.V2C,
    /** Opaque native credential key; never the community string itself. */
    val credentialReference: String
) {
    enum class Version { V2C, V3 }
}

data class SnmpInterface(
    val ifIndex: Int,
    val ifName: String,
    val ifDescr: String,
    /** IF-MIB ifAdminStatus: 1=up, 2=down, 3=testing. */
    val adminStatus: Int,
    /** IF-MIB ifOperStatus: 1=up, 2=down, 3=testing, 4=unknown, 5=dormant, 6=notPresent, 7=lowerLayerDown. */
    val operStatus: Int
)

class SnmpTimeoutException(message: String, cause: Throwable? = null) :
    IOException(message, cause)

class SnmpProtocolException(message: String) : IOException(message)

class SnmpAgentException(val status: Int, val errorIndex: Int) :
    IOException("SNMP agent returned error-status=$status at varbind=$errorIndex.")

private data class SnmpResponse(
    val requestId: Int,
    val errorStatus: Int,
    val errorIndex: Int,
    val bindings: List<SnmpBinding>
)

private data class SnmpBinding(val oid: List<Int>, val value: BerValue)

private data class BerValue(
    val tag: Int,
    val bytes: ByteArray = byteArrayOf(),
    val integer: Long? = null
)

private object SnmpBer {
    fun encodeGetNext(requestId: Int, community: String, oid: List<Int>): ByteArray {
        val varBind = tlv(TAG_SEQUENCE, tlv(TAG_OID, encodeOid(oid)) + tlv(TAG_NULL, byteArrayOf()))
        val varBindList = tlv(TAG_SEQUENCE, varBind)
        val pduBody = integer(requestId) + integer(0) + integer(0) + varBindList
        val pdu = tlv(TAG_GET_NEXT_REQUEST, pduBody)
        return tlv(TAG_SEQUENCE, integer(1) + tlv(TAG_OCTET_STRING, community.toByteArray(Charsets.UTF_8)) + pdu)
    }

    fun decodeResponse(data: ByteArray): SnmpResponse {
        val outer = BerReader(data)
        val message = outer.read(TAG_SEQUENCE).reader()
        message.read(TAG_INTEGER) // version
        message.read(TAG_OCTET_STRING) // community
        val pdu = message.read(TAG_RESPONSE).reader()
        val requestId = pdu.read(TAG_INTEGER).integer!!.toInt()
        val errorStatus = pdu.read(TAG_INTEGER).integer!!.toInt()
        val errorIndex = pdu.read(TAG_INTEGER).integer!!.toInt()
        val list = pdu.read(TAG_SEQUENCE).reader()
        val bindings = mutableListOf<SnmpBinding>()
        while (list.hasRemaining()) {
            val item = list.read(TAG_SEQUENCE).reader()
            val oid = decodeOid(item.read(TAG_OID).bytes)
            val value = item.readAny()
            bindings += SnmpBinding(oid, value)
        }
        return SnmpResponse(requestId, errorStatus, errorIndex, bindings)
    }

    private fun integer(value: Int): ByteArray {
        var v = value
        val bytes = ByteArrayOutputStream()
        do {
            bytes.write(v and 0xff)
            v = v ushr 8
        } while (v != 0 && v != -1)
        val raw = bytes.toByteArray().reversedArray()
        val signed = if (raw.isNotEmpty() && raw[0].toInt() and 0x80 != 0) byteArrayOf(0) + raw else raw
        return tlv(TAG_INTEGER, signed)
    }

    private fun encodeOid(oid: List<Int>): ByteArray {
        require(oid.size >= 2 && oid[0] in 0..2 && oid[1] >= 0)
        val out = ByteArrayOutputStream()
        writeBase128(out, oid[0] * 40 + oid[1])
        oid.drop(2).forEach { require(it >= 0); writeBase128(out, it) }
        return out.toByteArray()
    }

    private fun decodeOid(bytes: ByteArray): List<Int> {
        if (bytes.isEmpty()) throw SnmpProtocolException("Empty OID.")
        val subIds = mutableListOf<Long>()
        var value = 0L
        var open = false
        bytes.forEach { b ->
            val n = b.toInt() and 0xff
            if (value > (Long.MAX_VALUE ushr 7)) throw SnmpProtocolException("OID component overflow.")
            value = (value shl 7) or (n and 0x7f).toLong()
            open = n and 0x80 != 0
            if (!open) {
                subIds += value
                value = 0
            }
        }
        if (open || subIds.isEmpty()) throw SnmpProtocolException("Malformed OID.")
        val first = subIds.removeAt(0)
        val a = when {
            first < 40 -> 0
            first < 80 -> 1
            else -> 2
        }
        val b = first - a * 40
        return listOf(a, b) + subIds.map {
            if (it > Int.MAX_VALUE) throw SnmpProtocolException("OID component too large.")
            it.toInt()
        }
    }

    private fun writeBase128(out: ByteArrayOutputStream, number: Int) {
        var n = number
        val chunks = mutableListOf(n and 0x7f)
        n = n ushr 7
        while (n > 0) {
            chunks += (n and 0x7f) or 0x80
            n = n ushr 7
        }
        chunks.asReversed().forEach(out::write)
    }

    private fun tlv(tag: Int, value: ByteArray): ByteArray {
        val length = when {
            value.size < 128 -> byteArrayOf(value.size.toByte())
            value.size <= 255 -> byteArrayOf(0x81.toByte(), value.size.toByte())
            value.size <= 65535 -> byteArrayOf(0x82.toByte(), (value.size ushr 8).toByte(), value.size.toByte())
            else -> throw SnmpProtocolException("BER value is too large.")
        }
        return byteArrayOf(tag.toByte()) + length + value
    }

    private class BerReader(private val data: ByteArray) {
        private var position = 0
        fun hasRemaining() = position < data.size

        fun reader(): BerReader = this

        fun read(expectedTag: Int): BerValue {
            val value = readAny()
            if (value.tag != expectedTag) {
                throw SnmpProtocolException("Unexpected BER tag 0x${value.tag.toString(16)}.")
            }
            return value
        }

        fun readAny(): BerValue {
            if (position + 2 > data.size) throw SnmpProtocolException("Truncated BER value.")
            val tag = data[position++].toInt() and 0xff
            val firstLength = data[position++].toInt() and 0xff
            val length = when {
                firstLength < 128 -> firstLength
                firstLength == 0x81 -> readByte()
                firstLength == 0x82 -> (readByte() shl 8) or readByte()
                else -> throw SnmpProtocolException("Unsupported BER length encoding.")
            }
            if (length < 0 || position + length > data.size) throw SnmpProtocolException("Invalid BER length.")
            val bytes = data.copyOfRange(position, position + length)
            position += length
            val number = if (tag == TAG_INTEGER || tag == TAG_COUNTER32 ||
                tag == TAG_GAUGE32 || tag == TAG_TIMETICKS || tag == TAG_COUNTER64) {
                decodeInteger(bytes)
            } else null
            return BerValue(tag, bytes, number)
        }

        private fun readByte(): Int {
            if (position >= data.size) throw SnmpProtocolException("Truncated BER length.")
            return data[position++].toInt() and 0xff
        }

        private fun decodeInteger(bytes: ByteArray): Long {
            if (bytes.isEmpty() || bytes.size > 8) throw SnmpProtocolException("Invalid BER integer.")
            var result = if (bytes[0].toInt() and 0x80 != 0) -1L else 0L
            bytes.forEach { result = (result shl 8) or (it.toLong() and 0xff) }
            return result
        }
    }
}

private const val TAG_INTEGER = 0x02
private const val TAG_OCTET_STRING = 0x04
private const val TAG_NULL = 0x05
private const val TAG_OID = 0x06
private const val TAG_SEQUENCE = 0x30
private const val TAG_GET_NEXT_REQUEST = 0xA1
private const val TAG_RESPONSE = 0xA2
private const val TAG_COUNTER32 = 0x41
private const val TAG_GAUGE32 = 0x42
private const val TAG_TIMETICKS = 0x43
private const val TAG_COUNTER64 = 0x46
private const val TAG_NO_SUCH_OBJECT = 0x80
private const val TAG_NO_SUCH_INSTANCE = 0x81
private const val TAG_END_OF_MIB_VIEW = 0x82
