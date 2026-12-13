package android.os

/** Windows-версия PowerManager: режима энергосбережения Android на ПК нет. */
class PowerManager {
    val isPowerSaveMode: Boolean get() = false
    val isInteractive: Boolean get() = true

    companion object {
        const val ACTION_POWER_SAVE_MODE_CHANGED = "android.os.action.POWER_SAVE_MODE_CHANGED"
        internal val instance = PowerManager()
    }
}
