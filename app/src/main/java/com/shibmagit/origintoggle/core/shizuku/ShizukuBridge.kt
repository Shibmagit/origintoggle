package com.shibmagit.origintoggle.core.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.shibmagit.origintoggle.BuildConfig
import com.shibmagit.origintoggle.IShellService
import com.shibmagit.origintoggle.core.model.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class ShizukuBridge(private val context: Context) {

    private val _state = MutableStateFlow<ShizukuState>(ShizukuState.Checking)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    @Volatile
    private var service: IShellService? = null

    private val requestCode = 1004

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(context.packageName, ShellService::class.java.name))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                service = IShellService.Stub.asInterface(binder)
                val uid = runCatching { Shizuku.getUid() }.getOrDefault(2000)
                _state.value = ShizukuState.Connected(uid)
            } else {
                service = null
                _state.value = ShizukuState.Error("Shizuku binder ping failed")
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            refreshState()
        }
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == requestCode) {
            if (result == PackageManager.PERMISSION_GRANTED) {
                bindService()
            } else {
                _state.value = ShizukuState.PermissionRequired
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        service = null
        _state.value = ShizukuState.NotRunning
    }

    fun registerListeners() {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
        }
        refreshState()
    }

    fun unregisterListeners() {
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
            if (service != null) {
                Shizuku.unbindUserService(userServiceArgs, connection, true)
            }
        }
        service = null
    }

    fun refreshState() {
        if (!isShizukuInstalled()) {
            _state.value = ShizukuState.NotInstalled
            return
        }
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) {
            _state.value = ShizukuState.NotRunning
            return
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            _state.value = ShizukuState.PermissionRequired
            return
        }
        if (service != null) {
            _state.value = ShizukuState.Connected(runCatching { Shizuku.getUid() }.getOrDefault(2000))
        } else {
            bindService()
        }
    }

    fun requestPermission() {
        runCatching {
            if (Shizuku.pingBinder()) {
                Shizuku.requestPermission(requestCode)
            } else {
                _state.value = ShizukuState.NotRunning
            }
        }.onFailure {
            _state.value = ShizukuState.Error(it.message ?: "Failed to request Shizuku permission")
        }
    }

    private fun bindService() {
        _state.value = ShizukuState.Binding
        runCatching {
            Shizuku.bindUserService(userServiceArgs, connection)
        }.onFailure {
            _state.value = ShizukuState.Error(it.message ?: "Failed to bind Shizuku UserService")
        }
    }

    private fun isShizukuInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        }.getOrDefault(false)
    }

    val isConnected: Boolean
        get() = service != null && _state.value is ShizukuState.Connected

    suspend fun exec(command: String): String = withContext(Dispatchers.IO) {
        val svc = service ?: return@withContext ""
        runCatching { svc.exec(command) }
            .getOrElse { "ERROR: ${it.message}" }
    }

    suspend fun getSetting(namespace: String, key: String): String? {
        if (!isConnected) return null
        val out = exec("settings get ${shellEscape(namespace)} ${shellEscape(key)}").trim()
        return if (out.isBlank() || out == "null" || out.startsWith("ERROR:")) null else out
    }

    suspend fun putSetting(namespace: String, key: String, value: String): Boolean {
        if (!isConnected) return false
        val out = exec("settings put ${shellEscape(namespace)} ${shellEscape(key)} ${shellEscape(value)}")
        return !out.startsWith("ERROR:") && !out.startsWith("Exception")
    }

    /**
     * Uses Android's typed content provider insert so OEM ContentObservers
     * (like SystemUI clock_seconds) react immediately to integer flags.
     */
    suspend fun putTypedIntSetting(namespace: String, key: String, value: Int): Boolean {
        if (!isConnected) return false
        val uri = "content://settings/$namespace"
        val out = exec(
            "content insert --uri ${shellEscape(uri)} --bind name:s:${shellEscape(key)} --bind value:i:$value"
        )
        return !out.startsWith("ERROR:") && !out.startsWith("Exception")
    }

    suspend fun reloadPackage(packageName: String): Boolean {
        if (!isConnected || packageName.isBlank()) return false
        val out = exec("am force-stop ${shellEscape(packageName)}")
        return !out.startsWith("ERROR:")
    }

    suspend fun deleteSetting(namespace: String, key: String): Boolean {
        if (!isConnected) return false
        val out = exec("settings delete ${shellEscape(namespace)} ${shellEscape(key)}")
        return !out.startsWith("ERROR:")
    }

    suspend fun listSettings(namespace: String): Map<String, String> {
        if (!isConnected) return emptyMap()
        val raw = exec("settings list ${shellEscape(namespace)}")
        return parseKeyValues(raw)
    }

    suspend fun getProps(): Map<String, String> {
        if (!isConnected) return emptyMap()
        val raw = exec("getprop")
        val map = LinkedHashMap<String, String>(512)
        val regex = Regex("^\\[(.+?)]: \\[(.*)]$")
        raw.lineSequence().forEach { line ->
            val m = regex.matchEntire(line.trim())
            if (m != null) {
                map[m.groupValues[1]] = m.groupValues[2]
            }
        }
        return map
    }

    suspend fun listEnabledPackages(): Set<String> {
        if (!isConnected) return emptySet()
        val raw = exec("pm list packages -e")
        return raw.lineSequence()
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .toSet()
    }

    private fun parseKeyValues(raw: String): Map<String, String> {
        val map = LinkedHashMap<String, String>(256)
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx).trim()] = line.substring(idx + 1)
            }
        }
        return map
    }

    private fun shellEscape(value: String): String {
        return "'" + value.replace("'", "'\"'\"'") + "'"
    }
}
