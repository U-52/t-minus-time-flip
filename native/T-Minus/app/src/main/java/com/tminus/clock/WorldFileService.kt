package com.tminus.clock

import java.io.File

/** Runs as Shizuku's shell/root user. No arbitrary paths or write operations. */
class WorldFileService : IWorldFileService.Stub() {
    override fun readWorld(world: String): String = try {
        val file = File(worldPath(world))
        when {
            !file.exists() -> if (File(worldPath(world).substringBefore("/$world/Persistent/")).canRead()) "WAIT" else "ACCESS"
            !file.canRead() -> "ACCESS"
            file.length() > 8 * 1024 * 1024 -> "WAIT"
            else -> "OK\n" + file.readText()
        }
    } catch (_: SecurityException) { "ACCESS" } catch (_: Exception) { "WAIT" }
    override fun destroy() { kotlin.system.exitProcess(0) }
}