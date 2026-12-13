package androidx.compose.ui.platform

import android.content.Context
import android.content.DesktopApplicationContext
import android.content.res.Configuration
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf

/** Windows-аналог Android LocalContext: всегда контекст приложения. */
val LocalContext = staticCompositionLocalOf<Context> { DesktopApplicationContext }

/** Windows-аналог Android LocalConfiguration; размеры окна подставляет корень приложения. */
val LocalConfiguration = compositionLocalOf { Configuration() }

/** Windows-аналог Android LocalResources. */
val LocalResources = staticCompositionLocalOf { android.content.res.Resources }
/** Windows-аналог LocalView: одна «корневая» View окна (keepScreenOn и т.п.). */
val LocalView = staticCompositionLocalOf { DesktopRootView }

object DesktopRootView : android.view.View()