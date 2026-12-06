package com.tminus.clock

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import org.json.JSONObject
import rikka.shizuku.Shizuku
import java.io.File

internal sealed class WorldRead {
    data class Value(val seconds: Double) : WorldRead()
    data object Waiting : WorldRead()
    data object NoAccess : WorldRead()
}
internal interface WorldFileReader { fun read(world: String): WorldRead; fun close() {} }
internal fun parseWorld(text: String): WorldRead = try {
    val value = JSONObject(text).getDouble("worldTime")
    if (value.isFinite()) WorldRead.Value(value) else WorldRead.Waiting
} catch (_: Exception) { WorldRead.Waiting }

internal class DirectWorldReader(private val context: Context) : WorldFileReader {
    override fun read(world: String): WorldRead {
        if (Build.VERSION.SDK_INT > 29 || context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) return WorldRead.NoAccess
        return try {
            val file = File(worldPath(world))
            when {
                !file.exists() -> if (File(worldPath(world).substringBefore("/$world/Persistent/")).canRead()) WorldRead.Waiting else WorldRead.NoAccess
                !file.canRead() -> WorldRead.NoAccess
                file.length() > 8 * 1024 * 1024 -> WorldRead.Waiting
                else -> parseWorld(file.readText())
            }
        } catch (_: SecurityException) { WorldRead.NoAccess } catch (_: Exception) { WorldRead.Waiting }
    }
}

internal class ShizukuWorldReader(context: Context) : WorldFileReader {
    @Volatile private var remote: IWorldFileService? = null
    private var bound = false
    private val args = Shizuku.UserServiceArgs(ComponentName(context, WorldFileService::class.java))
        .daemon(false).processNameSuffix("world_reader").debuggable(false).version(1)
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) { remote = IWorldFileService.Stub.asInterface(binder) }
        override fun onServiceDisconnected(name: ComponentName) { remote = null; bound = false }
    }
    fun connect() {
        try {
            if (!bound && Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Shizuku.bindUserService(args, connection); bound = true
            }
        } catch (_: Exception) { bound = false }
    }
    override fun read(world: String): WorldRead = try {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) WorldRead.NoAccess
        else {
            val result = remote?.readWorld(world)
            when {
                result == null || result == "WAIT" -> WorldRead.Waiting
                result.startsWith("OK\n") -> parseWorld(result.substring(3))
                else -> WorldRead.NoAccess
            }
        }
    } catch (_: Exception) { WorldRead.NoAccess }
    override fun close() { try { if (bound) Shizuku.unbindUserService(args, connection, true) } catch (_: Exception) {} ; remote = null; bound = false }
}