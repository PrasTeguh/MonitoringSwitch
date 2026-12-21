package id.netswitch.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.webkit.JavascriptInterface

class NativeBridge(private val context: Context) {
    @JavascriptInterface
    fun startMonitoring(): String {
        val intent = Intent(context, MonitoringService::class.java).setAction(MonitoringService.ACTION_START)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
        return """{"accepted":true,"state":"starting","snmpReady":false}"""
    }

    @JavascriptInterface
    fun stopMonitoring(): String {
        context.stopService(Intent(context, MonitoringService::class.java))
        return """{"accepted":true,"state":"stopped","snmpReady":false}"""
    }

    @JavascriptInterface
    fun capabilityStatus(): String =
        """{"nativeHost":true,"udpSnmp":false,"snmpVersion":"not-implemented"}"""
}
