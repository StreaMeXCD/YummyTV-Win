package su.afk.yummy.tv.feature.account.mobile.account.utils

import android.content.Context
import su.afk.yummy.tv.feature.account.account.AccountState
import su.afk.yummy.tv.feature.account.account.model.PasskeyClientError
import su.afk.yummy.tv.feature.account.mobile.account.model.PasskeyCredentialOutcome

/**
 * Windows-версия: passkey на Android идёт через Credential Manager и Google Play Services, которых на
 * Windows нет. Вход по passkey недоступен — остальные способы входа работают как обычно.
 */
internal fun isPasskeySupportedOnDevice(): Boolean = false

internal suspend fun requestPasskeyAuthentication(
    context: Context,
    requestJson: String,
): PasskeyCredentialOutcome = PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)

internal suspend fun requestPasskeyCreation(
    context: Context,
    requestJson: String,
): PasskeyCredentialOutcome = PasskeyCredentialOutcome.Failed(PasskeyClientError.UNAVAILABLE)

/** Единый обработчик эффекта входа по passkey (как в оригинале). */
internal suspend fun launchPasskeyLoginFlow(
    context: Context,
    challengeId: Long,
    requestJson: String,
    onEvent: (AccountState.Event) -> Unit,
) {
    when (val outcome = requestPasskeyAuthentication(context, requestJson)) {
        is PasskeyCredentialOutcome.Success -> onEvent(
            AccountState.Event.PasskeyCredentialReceived(
                challengeId = challengeId,
                authenticationResponseJson = outcome.responseJson,
            ),
        )

        PasskeyCredentialOutcome.Cancelled -> onEvent(AccountState.Event.PasskeyLoginCancelled)
        is PasskeyCredentialOutcome.Failed -> onEvent(AccountState.Event.PasskeyLoginClientFailed(outcome.error))
    }
}
