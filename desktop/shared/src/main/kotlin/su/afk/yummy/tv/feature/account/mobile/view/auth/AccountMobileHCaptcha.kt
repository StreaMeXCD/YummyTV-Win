package su.afk.yummy.tv.feature.account.mobile.view.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale

/**
 * Windows-версия: hCaptcha на Android рисуется в системном WebView, которого на Windows нет.
 * Пока показывается подсказка войти через вход по локальной сети (с телефона).
 */
@Composable
internal fun AccountMobileHCaptcha(
    siteKey: String,
    onSolved: (String) -> Unit,
    onExpired: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = when (Locale.getDefault().language) {
        "ru", "be", "kk" -> "Капча пока недоступна в Windows-версии. Войдите через вход с телефона по локальной сети."
        "uk" -> "Капча поки недоступна у Windows-версії. Увійдіть через вхід з телефону в локальній мережі."
        else -> "Captcha is not available in the Windows version yet. Sign in from your phone over the local network."
    }
    Box(modifier.padding(16.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}