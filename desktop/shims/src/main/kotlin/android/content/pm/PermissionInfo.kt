package android.content.pm

/** Windows-заглушка PermissionInfo: разрешений Android на ПК нет. */
class PermissionInfo {
    @JvmField var name: String? = null
    @JvmField var protectionLevel: Int = PROTECTION_NORMAL
    val protection: Int get() = protectionLevel and PROTECTION_MASK_BASE

    companion object {
        const val PROTECTION_NORMAL = 0
        const val PROTECTION_DANGEROUS = 1
        const val PROTECTION_SIGNATURE = 2
        const val PROTECTION_MASK_BASE = 0xf
    }
}
