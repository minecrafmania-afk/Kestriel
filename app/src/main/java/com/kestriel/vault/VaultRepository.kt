package com.kestriel.vault

import android.content.Context
import android.util.Base64
import com.kestriel.data.db.VaultDao
import com.kestriel.data.db.VaultEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID
import javax.crypto.SecretKey

class VaultRepository(
    private val context: Context,
    private val vaultDao: VaultDao,
) {
    private var sessionKey: SecretKey? = null
    private var salt: ByteArray? = null
    private var wrapIv: ByteArray? = null
    private var wrapCipher: ByteArray? = null

    val items: Flow<List<VaultEntity>> = vaultDao.observeAll()

    val isUnlocked: Boolean get() = sessionKey != null

    fun vaultDir(): File = File(context.filesDir, "vault").also { it.mkdirs() }

    suspend fun createVault(password: CharArray) = withContext(Dispatchers.Default) {
        val salt = VaultCrypto.newSalt()
        val kek = VaultCrypto.deriveKek(password, salt)
        val dataKey = VaultCrypto.newDataKey()
        val wrapped = VaultCrypto.wrapDataKey(kek, dataKey)
        val meta = File(vaultDir(), "vault.meta")
        meta.writeText(
            JSONObject()
                .put("v", 1)
                .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .put("iv", Base64.encodeToString(wrapped.iv, Base64.NO_WRAP))
                .put("wrapped", Base64.encodeToString(wrapped.ciphertext, Base64.NO_WRAP))
                .toString(),
        )
        this@VaultRepository.salt = salt
        wrapIv = wrapped.iv
        wrapCipher = wrapped.ciphertext
        sessionKey = dataKey
    }

    suspend fun unlock(password: CharArray) = withContext(Dispatchers.Default) {
        val meta = File(vaultDir(), "vault.meta")
        require(meta.exists()) { "Vault not created" }
        val json = JSONObject(meta.readText())
        val salt = Base64.decode(json.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(json.getString("iv"), Base64.NO_WRAP)
        val wrapped = Base64.decode(json.getString("wrapped"), Base64.NO_WRAP)
        val kek = VaultCrypto.deriveKek(password, salt)
        sessionKey = VaultCrypto.unwrapDataKey(kek, iv, wrapped)
        this@VaultRepository.salt = salt
        wrapIv = iv
        wrapCipher = wrapped
    }

    fun lock() {
        sessionKey = null
    }

    suspend fun sealBytes(
        name: String,
        mime: String,
        kind: String,
        plain: ByteArray,
    ): VaultEntity = withContext(Dispatchers.IO) {
        val key = sessionKey ?: error("Vault locked")
        val id = UUID.randomUUID().toString()
        val header = JSONObject()
            .put("v", 1)
            .put("name", name)
            .put("mime", mime)
            .toString()
            .toByteArray(Charsets.UTF_8)
        val sealed = VaultCrypto.seal(key, header, plain)
        val file = File(vaultDir(), "$id.kestrel")
        file.writeBytes(sealed)
        val entity = VaultEntity(
            id = id,
            name = name,
            kind = kind,
            mime = mime,
            size = plain.size.toLong(),
            durationMs = 0,
            sealPath = file.absolutePath,
            addedAt = System.currentTimeMillis(),
            lastPlayedAt = 0,
            positionMs = 0,
            favorite = false,
        )
        vaultDao.upsert(entity)
        entity
    }

    suspend fun openToTemp(id: String): File = withContext(Dispatchers.IO) {
        val key = sessionKey ?: error("Vault locked")
        val row = vaultDao.get(id) ?: error("Missing vault item")
        val bytes = File(row.sealPath).readBytes()
        val (_, media) = VaultCrypto.openSeal(key, bytes)
        val out = File(context.cacheDir, "vault-play-$id")
        out.writeBytes(media)
        out
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        val row = vaultDao.get(id) ?: return@withContext
        File(row.sealPath).delete()
        vaultDao.delete(id)
    }
}
