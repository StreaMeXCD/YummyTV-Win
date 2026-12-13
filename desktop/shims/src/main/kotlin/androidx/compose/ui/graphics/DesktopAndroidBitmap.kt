package androidx.compose.ui.graphics

/** Аналог Android-расширения Bitmap.asImageBitmap() для обёртки android.graphics.Bitmap. */
fun android.graphics.Bitmap.asImageBitmap(): ImageBitmap = image.toComposeImageBitmap()