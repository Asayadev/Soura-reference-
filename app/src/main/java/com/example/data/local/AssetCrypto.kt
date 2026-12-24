package com.example.data.local

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object AssetCrypto {
    const val BIBLE_BOOKS_ASSET = "bible_books.enc"
    const val READINGS_ASSET = "readings.enc"
    const val SONGS_ASSET = "songs.enc"

    const val BIBLE_BOOKS_KEY = "SouraRef@2027_MybookKey"
    const val READINGS_KEY = "SouraRef@2027_MySecretKey"
    const val SONGS_KEY = "SouraRef@2027_MySongKey"

    private const val IV_LENGTH_BYTES = 16
    private const val CIPHER_TRANSFORMATION = "AES/CBC/PKCS5Padding"

    fun decryptAsset(context: Context, assetName: String, secretKey: String): String {
        val base64Content = context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }.trim()

        val rawBytes = Base64.decode(base64Content, Base64.DEFAULT)
        require(rawBytes.size > IV_LENGTH_BYTES) {
            "Encrypted asset $assetName is too short to contain an IV and ciphertext."
        }

        val ivBytes = rawBytes.copyOfRange(0, IV_LENGTH_BYTES)
        val cipherBytes = rawBytes.copyOfRange(IV_LENGTH_BYTES, rawBytes.size)
        val keyBytes = MessageDigest.getInstance("SHA-256")
            .digest(secretKey.toByteArray(Charsets.UTF_8))

        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            IvParameterSpec(ivBytes)
        )
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }
}
