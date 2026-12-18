package com.sweepcore.cleaner.core.data.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.sweepcore.cleaner.BuildConfig
import com.sweepcore.cleaner.ISweepShellService
import com.sweepcore.cleaner.core.model.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

data class ShellResult(
    val exitCode: Int,
    val output: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

class ShizukuBridge(private val context: Context) {

    private val _state = MutableStateFlow(computeState())
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    @Volatile
    private var shellService: ISweepShellService? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(context, SweepShellUserService::class.java))
            .daemon(false)
            .processNameSuffix("sweepshell")
            .tag("SweepShellService")
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                shellService = ISweepShellService.Stub.asInterface(binder)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        refreshState()
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            bindUserServiceIfReady()
        }
        refreshState()
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        refreshState()
    }

    fun refreshState() {
        val current = computeState()
        _state.value = current
        if (current == ShizukuState.READY && shellService == null) {
            bindUserServiceIfReady()
        }
    }

    private fun computeState(): ShizukuState {
        val shizukuInstalled = try {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: Throwable) {
            false
        }
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        if (!binderAlive) {
            return if (shizukuInstalled) ShizukuState.NOT_RUNNING else ShizukuState.UNAVAILABLE
        }
        return try {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                ShizukuState.READY
            } else {
                ShizukuState.PERMISSION_REQUIRED
            }
        } catch (_: Throwable) {
            ShizukuState.NOT_RUNNING
        }
    }

    fun requestPermission(requestCode: Int = 1001) {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(requestCode)
            }
        } catch (_: Throwable) {
            refreshState()
        }
    }

    private fun bindUserServiceIfReady() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Shizuku.bindUserService(userServiceArgs, serviceConnection)
            }
        } catch (_: Throwable) {
            shellService = null
        }
    }

    suspend fun execShell(command: String): ShellResult = withContext(Dispatchers.IO) {
        refreshState()
        val service = shellService
        if (service == null) {
            bindUserServiceIfReady()
            // Brief wait for binder round-trip
            repeat(8) {
                if (shellService != null) return@repeat
                Thread.sleep(60)
            }
        }
        val active = shellService ?: return@withContext ShellResult(-1, "Shizuku shell service unavailable")
        return@withContext try {
            val raw = active.execShell(command)
            val firstNewline = raw.indexOf('\n')
            if (raw.startsWith("EXIT:") && firstNewline > 5) {
                val code = raw.substring(5, firstNewline).trim().toIntOrNull() ?: -1
                val body = raw.substring(firstNewline + 1)
                ShellResult(code, body)
            } else {
                ShellResult(0, raw)
            }
        } catch (t: Throwable) {
            ShellResult(-1, t.message ?: "IPC failure")
        }
    }

    suspend fun listDirectory(path: String): List<String> = withContext(Dispatchers.IO) {
        val active = shellService ?: return@withContext emptyList()
        return@withContext try {
            active.listDirectory(path) ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun trimAllCaches(): ShellResult = execShell("pm trim-caches 9999999999999")

    suspend fun uninstallForUser(packageName: String): ShellResult =
        execShell("pm uninstall -k --user 0 ${sanitizePkg(packageName)}")

    suspend fun disableForUser(packageName: String): ShellResult =
        execShell("pm disable-user --user 0 ${sanitizePkg(packageName)}")

    suspend fun restorePackage(packageName: String): ShellResult {
        val pkg = sanitizePkg(packageName)
        val installRes = execShell("cmd package install-existing $pkg")
        val enableRes = execShell("pm enable $pkg")
        return if (installRes.isSuccess || enableRes.isSuccess) {
            ShellResult(0, "${installRes.output}\n${enableRes.output}".trim())
        } else {
            installRes
        }
    }

    private fun sanitizePkg(pkg: String): String =
        pkg.replace(Regex("[^a-zA-Z0-9._]"), "")
}
