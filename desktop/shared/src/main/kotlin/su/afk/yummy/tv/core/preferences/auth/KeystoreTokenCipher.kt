package su.afk.yummy.tv.core.preferences.auth

import com.sun.jna.platform.win32.Crypt32Util
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Windows-версия шифра токенов: вместо AndroidKeyStore — DPAPI Windows (CryptProtectData).
 * Расшифровать запись может только та же учётная запись Windows на этом компьютере.
 */
internal class KeystoreTokenCipher : TokenCipher {

    override val mode: TokenStorageMode = TokenStorageMode.KEYSTORE

    override fun encrypt(value: String): String =
        Base64.getEncoder().encodeToString(
            Crypt32Util.cryptProtectData(value.toByteArray(StandardCharsets.UTF_8), ENTROPY, 0, DESCRIPTION, null),
        )

    override fun decrypt(value: String): String =
        String(
            Crypt32Util.cryptUnprotectData(Base64.getDecoder().decode(value), ENTROPY, 0, null),
            StandardCharsets.UTF_8,
        )

    override fun selfTest(): Boolean = runCatching { decrypt(encrypt(SELF_TEST_VALUE)) }
        .getOrNull() == SELF_TEST_VALUE

    private companion object {
        const val DESCRIPTION = "YummyTV"
        val ENTROPY = "yummy_tv_yani_auth_key".toByteArray(StandardCharsets.UTF_8)
        const val SELF_TEST_VALUE = "yummy"
    }
}
