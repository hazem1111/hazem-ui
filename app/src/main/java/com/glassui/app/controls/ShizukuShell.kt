package com.glassui.app.controls

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.glassui.app.IShellService
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

/** Runs inside Shizuku's process, as the shell user. */
class ShellService : IShellService.Stub() {
    override fun destroy() = exitProcess(0)

    override fun set(toggle: String, on: Boolean): Boolean {
        val command = ShellToggle.entries.firstOrNull { it.name == toggle }?.command(on) ?: return false
        return runCatching {
            val process = ProcessBuilder(command).redirectErrorStream(true).start()
            process.outputStream.close()
            process.inputStream.readBytes()
            process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() == 0
        }.getOrDefault(false)
    }
}

class ShizukuShell(context: Context) : Shell {
    private val args = Shizuku.UserServiceArgs(ComponentName(context, ShellService::class.java))
        .daemon(false)
        .processNameSuffix("shell")
        .version(1)

    private var service = CompletableDeferred<IShellService>()

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            if (binder.pingBinder()) service.complete(IShellService.Stub.asInterface(binder))
        }

        override fun onServiceDisconnected(name: ComponentName) {
            service = CompletableDeferred()
        }
    }

    override fun ready(): Boolean = state() == State.READY

    override suspend fun set(toggle: ShellToggle, on: Boolean): Boolean = runCatching {
        withTimeoutOrNull(8_000) {
            if (!service.isCompleted) Shizuku.bindUserService(args, connection)
            val shell = service.await()
            withContext(Dispatchers.IO) { shell.set(toggle.name, on) }
        }
    }.getOrNull() ?: false

    enum class State { NOT_RUNNING, NOT_ALLOWED, READY }

    companion object {
        fun state(): State = runCatching {
            when {
                !Shizuku.pingBinder() || Shizuku.isPreV11() -> State.NOT_RUNNING
                Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> State.NOT_ALLOWED
                else -> State.READY
            }
        }.getOrDefault(State.NOT_RUNNING)
    }
}
