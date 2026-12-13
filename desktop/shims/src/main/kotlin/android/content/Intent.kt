package android.content

import android.net.Uri
import android.os.Bundle

/**
 * Windows-версия android.content.Intent: хватает для того, что делает приложение — открыть ссылку
 * в браузере (ACTION_VIEW), поделиться текстом (ACTION_SEND → буфер обмена). См. Context.startActivity.
 */
class Intent() {
    var action: String? = null
    var data: Uri? = null
    var type: String? = null
    var flags: Int = 0
    var `package`: String? = null
    val extras: Bundle = Bundle()
    val categories: MutableSet<String> = LinkedHashSet()

    constructor(action: String?) : this() { this.action = action }
    constructor(action: String?, uri: Uri?) : this() { this.action = action; this.data = uri }
    constructor(context: Context?, cls: Class<*>?) : this()
    constructor(other: Intent) : this() {
        action = other.action; data = other.data; type = other.type; flags = other.flags
        extras.putAll(other.extras)
    }

    @JvmName("setActionFluent")
    fun setAction(value: String?): Intent = apply { action = value }
    @JvmName("setDataFluent")
    fun setData(value: Uri?): Intent = apply { data = value }
    @JvmName("setTypeFluent")
    fun setType(value: String?): Intent = apply { type = value }
    fun setDataAndType(uri: Uri?, mime: String?): Intent = apply { data = uri; type = mime }
    @JvmName("setPackageFluent")
    fun setPackage(value: String?): Intent = apply { `package` = value }
    @JvmName("setFlagsFluent")
    fun setFlags(value: Int): Intent = apply { flags = value }
    fun addFlags(value: Int): Intent = apply { flags = flags or value }
    fun addCategory(value: String): Intent = apply { categories += value }
    fun setClassName(pkg: String, cls: String): Intent = this
    fun setComponent(component: ComponentName?): Intent = this

    fun putExtra(name: String, value: Any?): Intent = apply { extras.put(name, value) }
    fun putExtras(other: Bundle): Intent = apply { extras.putAll(other) }

    fun getStringExtra(name: String): String? = extras.get(name) as? String
    fun getCharSequenceExtra(name: String): CharSequence? = extras.get(name) as? CharSequence
    fun getIntExtra(name: String, def: Int): Int = extras.get(name) as? Int ?: def
    fun getLongExtra(name: String, def: Long): Long = extras.get(name) as? Long ?: def
    fun getBooleanExtra(name: String, def: Boolean): Boolean = extras.get(name) as? Boolean ?: def
    fun hasExtra(name: String): Boolean = extras.containsKey(name)

    fun resolveActivity(pm: Any?): ComponentName? = ComponentName("desktop", "browser")

    companion object {
        const val ACTION_VIEW = "android.intent.action.VIEW"
        const val ACTION_SEND = "android.intent.action.SEND"
        const val ACTION_SENDTO = "android.intent.action.SENDTO"
        const val ACTION_MAIN = "android.intent.action.MAIN"
        const val ACTION_DIAL = "android.intent.action.DIAL"
        const val ACTION_CHOOSER = "android.intent.action.CHOOSER"
        const val ACTION_OPEN_DOCUMENT = "android.intent.action.OPEN_DOCUMENT"
        const val ACTION_CREATE_DOCUMENT = "android.intent.action.CREATE_DOCUMENT"
        const val ACTION_OPEN_DOCUMENT_TREE = "android.intent.action.OPEN_DOCUMENT_TREE"
        const val ACTION_GET_CONTENT = "android.intent.action.GET_CONTENT"
        const val CATEGORY_DEFAULT = "android.intent.category.DEFAULT"
        const val CATEGORY_BROWSABLE = "android.intent.category.BROWSABLE"
        const val CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER"
        const val CATEGORY_OPENABLE = "android.intent.category.OPENABLE"
        const val EXTRA_TEXT = "android.intent.extra.TEXT"
        const val EXTRA_SUBJECT = "android.intent.extra.SUBJECT"
        const val EXTRA_TITLE = "android.intent.extra.TITLE"
        const val EXTRA_EMAIL = "android.intent.extra.EMAIL"
        const val EXTRA_STREAM = "android.intent.extra.STREAM"
        const val EXTRA_INTENT = "android.intent.extra.INTENT"
        const val EXTRA_MIME_TYPES = "android.intent.extra.MIME_TYPES"
        const val FLAG_ACTIVITY_NEW_TASK = 0x10000000
        const val FLAG_ACTIVITY_CLEAR_TOP = 0x04000000
        const val FLAG_ACTIVITY_SINGLE_TOP = 0x20000000
        const val FLAG_ACTIVITY_CLEAR_TASK = 0x00008000
        const val FLAG_ACTIVITY_NO_HISTORY = 0x40000000
        const val FLAG_GRANT_READ_URI_PERMISSION = 0x00000001
        const val FLAG_GRANT_WRITE_URI_PERMISSION = 0x00000002

        @JvmStatic
        fun createChooser(target: Intent, title: CharSequence?): Intent = Intent(target)
    }
}

class ComponentName(val packageName: String, val className: String) {
    constructor(context: Context, cls: Class<*>) : this(context.packageName, cls.name)
}

class ActivityNotFoundException(message: String? = null) : RuntimeException(message)
