package com.speakmaster.ai.data.security

import com.russhwolf.settings.Settings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.InetAddress
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

actual class SecureSettingsFactory {
    actual fun create(): Settings {
        val dir = File(System.getProperty("user.home"), ".speakmaster")
        if (!dir.exists()) dir.mkdirs()
        return EncryptedDesktopSettings(File(dir, "secure_keys.enc"))
    }
}

private class EncryptedDesktopSettings(
    private val storeFile: File
) : Settings {

    private val json = Json { ignoreUnknownKeys = true }
    private val map = LinkedHashMap<String, String>()
    private val secretKey: SecretKeySpec = deriveMachineKey()

    init {
        loadFromDisk()
    }

    override val keys: Set<String>
        @Synchronized get() = map.keys.toSet()

    override val size: Int
        @Synchronized get() = map.size

    @Synchronized
    override fun clear() {
        map.clear()
        saveToDisk()
    }

    @Synchronized
    override fun remove(key: String) {
        map.remove(key)
        saveToDisk()
    }

    @Synchronized
    override fun hasKey(key: String): Boolean = map.containsKey(key)

    @Synchronized
    override fun putInt(key: String, value: Int) {
        map[key] = value.toString()
        saveToDisk()
    }

    @Synchronized
    override fun getInt(key: String, defaultValue: Int): Int = map[key]?.toIntOrNull() ?: defaultValue

    @Synchronized
    override fun getIntOrNull(key: String): Int? = map[key]?.toIntOrNull()

    @Synchronized
    override fun putLong(key: String, value: Long) {
        map[key] = value.toString()
        saveToDisk()
    }

    @Synchronized
    override fun getLong(key: String, defaultValue: Long): Long = map[key]?.toLongOrNull() ?: defaultValue

    @Synchronized
    override fun getLongOrNull(key: String): Long? = map[key]?.toLongOrNull()

    @Synchronized
    override fun putString(key: String, value: String) {
        map[key] = value
        saveToDisk()
    }

    @Synchronized
    override fun getString(key: String, defaultValue: String): String = map[key] ?: defaultValue

    @Synchronized
    override fun getStringOrNull(key: String): String? = map[key]

    @Synchronized
    override fun putFloat(key: String, value: Float) {
        map[key] = value.toString()
        saveToDisk()
    }

    @Synchronized
    override fun getFloat(key: String, defaultValue: Float): Float = map[key]?.toFloatOrNull() ?: defaultValue

    @Synchronized
    override fun getFloatOrNull(key: String): Float? = map[key]?.toFloatOrNull()

    @Synchronized
    override fun putDouble(key: String, value: Double) {
        map[key] = value.toString()
        saveToDisk()
    }

    @Synchronized
    override fun getDouble(key: String, defaultValue: Double): Double = map[key]?.toDoubleOrNull() ?: defaultValue

    @Synchronized
    override fun getDoubleOrNull(key: String): Double? = map[key]?.toDoubleOrNull()

    @Synchronized
    override fun putBoolean(key: String, value: Boolean) {
        map[key] = value.toString()
        saveToDisk()
    }

    @Synchronized
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = map[key]?.toBooleanStrictOrNull() ?: defaultValue

    @Synchronized
    override fun getBooleanOrNull(key: String): Boolean? = map[key]?.toBooleanStrictOrNull()

    private fun deriveMachineKey(): SecretKeySpec {
        val host = runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("windows-desktop")
        val seed = "${System.getProperty("user.name")}|${System.getProperty("user.home")}|$host|SpeakMasterAI_v1"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    private fun loadFromDisk() {
        if (!storeFile.exists()) return
        runCatching {
            val allBytes = storeFile.readBytes()
            if (allBytes.size < 13) return
            val iv = allBytes.copyOfRange(0, 12)
            val ciphertext = allBytes.copyOfRange(12, allBytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            val plain = String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            val decoded = json.decodeFromString<Map<String, String>>(plain)
            map.clear()
            map.putAll(decoded)
        }
    }

    private fun saveToDisk() {
        runCatching {
            val plain = json.encodeToString(map.toMap()).toByteArray(Charsets.UTF_8)
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plain)
            storeFile.writeBytes(iv + encrypted)
        }
    }
}
