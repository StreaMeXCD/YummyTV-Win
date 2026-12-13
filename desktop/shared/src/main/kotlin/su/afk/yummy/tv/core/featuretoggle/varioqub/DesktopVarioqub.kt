package su.afk.yummy.tv.core.featuretoggle.varioqub

import android.content.Context
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleInitializer
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import javax.inject.Inject
import javax.inject.Singleton

// Windows-версия: Varioqub (удалённые фиче-флаги Яндекса) есть только для Android,
// поэтому все флаги берут значения по умолчанию из FeatureFlags.

@Singleton
internal class VarioqubFeatureToggleInitializer @Inject constructor(
    private val featureToggleState: VarioqubFeatureToggleState,
) : FeatureToggleInitializer {
    override fun initialize(context: Context, clientId: String) {
        featureToggleState.markNotInitialized()
    }

    override fun refresh() = Unit
}

@Singleton
internal class VarioqubFeatureToggleProvider @Inject constructor() : FeatureToggleProvider {
    override fun isEnabled(flag: FeatureFlag.BooleanFlag): Boolean = flag.defaultValue

    override fun getString(flag: FeatureFlag.StringFlag): String = flag.defaultValue
}
