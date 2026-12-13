package androidx.compose.ui.semantics

/** Android-only свойство для UI-тестов (testTag → resource-id); на Windows ни на что не влияет. */
var SemanticsPropertyReceiver.testTagsAsResourceId: Boolean
    get() = false
    set(@Suppress("UNUSED_PARAMETER") value) = Unit
