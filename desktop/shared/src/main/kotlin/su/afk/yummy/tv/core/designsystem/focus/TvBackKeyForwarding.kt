package su.afk.yummy.tv.core.designsystem.focus

import androidx.compose.ui.Modifier

/**
 * Windows-версия: на Android ≤ 15 модификатор пересылает «Назад» из диалога в OnBackPressedDispatcher.
 * На Windows «Назад» (Esc) обрабатывает DesktopBackDispatcher, пересылать нечего.
 */
fun Modifier.tvBackKeyForwarding(): Modifier = this
