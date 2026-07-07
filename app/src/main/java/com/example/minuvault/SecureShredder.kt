package com.example.minuvault

import android.util.Log
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.security.SecureRandom
import java.util.UUID
import kotlin.math.min

/**
 * Best-effort secure deletion for sensitive temporary files (imported bank
 * statements). The file is overwritten twice — once with random bytes, once
 * with zeros — synced to disk, renamed to a meaningless name, and deleted, so
 * neither its contents nor its filename linger in storage.
 */
object SecureShredder {
    private const val TAG = "SecureShredder"
    private const val BUFFER_SIZE = 64 * 1024

    fun shred(file: File) {
        if (!file.exists()) return
        try {
            overwrite(file, random = true)
            overwrite(file, random = false)
        } catch (e: IOException) {
            Log.w(TAG, "Overwrite pass failed, deleting anyway", e)
        }
        val anonymous = File(file.parentFile, UUID.randomUUID().toString())
        val target = if (file.renameTo(anonymous)) anonymous else file
        if (!target.delete()) {
            target.deleteOnExit()
        }
    }

    private fun overwrite(file: File, random: Boolean) {
        val length = file.length()
        if (length == 0L) return
        val rng = SecureRandom()
        RandomAccessFile(file, "rws").use { raf ->
            val buffer = ByteArray(BUFFER_SIZE)
            var written = 0L
            while (written < length) {
                if (random) rng.nextBytes(buffer) else buffer.fill(0)
                val chunk = min(buffer.size.toLong(), length - written).toInt()
                raf.write(buffer, 0, chunk)
                written += chunk
            }
            raf.fd.sync()
        }
    }
}
