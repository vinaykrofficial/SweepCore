package com.sweepcore.cleaner.core.data.shizuku

import android.content.Context
import androidx.annotation.Keep
import com.sweepcore.cleaner.ISweepShellService
import java.io.File
import kotlin.system.exitProcess

@Keep
class SweepShellUserService : ISweepShellService.Stub {

    @Suppress("unused")
    constructor()

    @Suppress("unused")
    constructor(context: Context)

    override fun execShell(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()
            "EXIT:$exitCode\n$output"
        } catch (t: Throwable) {
            "EXIT:-1\n${t.message ?: "Shell execution failed"}"
        }
    }

    override fun listDirectory(path: String): MutableList<String> {
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory) return mutableListOf()
        return dir.list()?.toMutableList() ?: mutableListOf()
    }

    override fun destroy() {
        exitProcess(0)
    }
}
