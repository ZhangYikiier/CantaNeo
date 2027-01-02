package io.github.samolego.canta.data

import io.github.samolego.canta.data.bloat.DEFAULT_BLOAT_COMMITS_URL
import io.github.samolego.canta.data.bloat.DEFAULT_BLOAT_URL
import io.github.samolego.canta.data.proto.AppSettingsProto
import io.github.samolego.canta.data.proto.ProtoBlobStore
import io.github.samolego.canta.util.mapState
import kotlinx.coroutines.flow.StateFlow

/** User-selectable appearance mode persisted in [AppSettingsProto.themeMode]. */
enum class AppThemeMode(val protoValue: Int) {
    SYSTEM(0),
    LIGHT(1),
    DARK(2);

    companion object {
        fun fromProtoValue(value: Int): AppThemeMode =
            entries.firstOrNull { it.protoValue == value } ?: SYSTEM
    }
}

/** User-selectable interface style persisted in [AppSettingsProto.uiStyle]. */
enum class AppUiStyle(val protoValue: Int) {
    LIQUID_GLASS(0),
    MATERIAL_EXPRESSIVE(1);

    companion object {
        fun fromProtoValue(value: Int): AppUiStyle =
            entries.firstOrNull { it.protoValue == value } ?: LIQUID_GLASS
    }
}

/** Settings used when nothing has been stored yet. */
private val DEFAULT_SETTINGS = AppSettingsProto(
    autoUpdateBloatList = true,
)

/**
 * App settings, persisted as one protobuf-encoded [AppSettingsProto] in
 * [storage]; platforms only choose where that is. The URL flows already
 * resolve empty values to the defaults.
 */
class CantaSettings(storage: AppBlobStorage) {

    private val store =
        ProtoBlobStore(storage, AppSettingsProto.serializer(), DEFAULT_SETTINGS, "CantaSettings")

    private fun <T> field(read: (AppSettingsProto) -> T): StateFlow<T> = store.state.mapState(read)

    private suspend fun update(transform: (AppSettingsProto) -> AppSettingsProto) {
        store.update(transform)
    }

    val autoUpdateBloatListFlow = field { it.autoUpdateBloatList }
    val disableRiskDialogFlow = field { it.disableRiskDialog }
    val latestCommitHashFlow = field { it.latestBloatCommitHash }
    val bloatListUrlFlow = field { it.bloatListUrl.ifEmpty { DEFAULT_BLOAT_URL } }
    val commitsUrlFlow = field { it.commitsUrl.ifEmpty { DEFAULT_BLOAT_COMMITS_URL } }
    val allowUnsafeUninstallsFlow = field { it.allowUnsafeUninstalls }
    val authEnabledFlow = field { it.authEnabled }
    val themeModeFlow: StateFlow<AppThemeMode> = field { AppThemeMode.fromProtoValue(it.themeMode) }
    val uiStyleFlow: StateFlow<AppUiStyle> = field { AppUiStyle.fromProtoValue(it.uiStyle) }
    val rootModeEnabledFlow = field { it.rootModeEnabled }
    val shizukuModeEnabledFlow: StateFlow<Boolean> = field { !it.shizukuModeDisabled }
    val dhizukuModeEnabledFlow: StateFlow<Boolean> = field { !it.dhizukuModeDisabled }
    val predictiveBackEnabledFlow: StateFlow<Boolean> = field { !it.predictiveBackDisabled }
    val dynamicColorEnabledFlow: StateFlow<Boolean> = field { !it.dynamicColorDisabled }
    val customSeedColorFlow: StateFlow<Int> = field { it.customSeedColor }
    val hapticFeedbackEnabledFlow: StateFlow<Boolean> = field { !it.hapticFeedbackDisabled }
    val powerSaveGuardEnabledFlow: StateFlow<Boolean> = field { !it.powerSaveGuardDisabled }

    suspend fun setAutoUpdateBloatList(autoUpdate: Boolean) = update { it.copy(autoUpdateBloatList = autoUpdate) }
    suspend fun setDisableRiskDialog(disable: Boolean) = update { it.copy(disableRiskDialog = disable) }
    suspend fun setLatestCommitHash(hash: String) = update { it.copy(latestBloatCommitHash = hash) }
    suspend fun setBloatListUrl(url: String) = update { current ->
        val normalized = url.trim().let { if (it == DEFAULT_BLOAT_URL) "" else it }
        val prevEffective = current.bloatListUrl.ifEmpty { DEFAULT_BLOAT_URL }
        val nextEffective = normalized.ifEmpty { DEFAULT_BLOAT_URL }
        if (nextEffective != prevEffective) {
            current.copy(bloatListUrl = normalized, latestBloatCommitHash = "")
        } else {
            current.copy(bloatListUrl = normalized)
        }
    }
    suspend fun setCommitsUrl(url: String) = update { current ->
        val normalized = url.trim().let { if (it == DEFAULT_BLOAT_COMMITS_URL) "" else it }
        val prevEffective = current.commitsUrl.ifEmpty { DEFAULT_BLOAT_COMMITS_URL }
        val nextEffective = normalized.ifEmpty { DEFAULT_BLOAT_COMMITS_URL }
        if (nextEffective != prevEffective) {
            current.copy(commitsUrl = normalized, latestBloatCommitHash = "")
        } else {
            current.copy(commitsUrl = normalized)
        }
    }
    suspend fun setAllowUnsafeUninstalls(allow: Boolean) = update { it.copy(allowUnsafeUninstalls = allow) }
    suspend fun setAuthEnabled(enabled: Boolean) = update { it.copy(authEnabled = enabled) }
    suspend fun setThemeMode(mode: AppThemeMode) = update { it.copy(themeMode = mode.protoValue) }
    suspend fun setUiStyle(style: AppUiStyle) = update { it.copy(uiStyle = style.protoValue) }
    suspend fun setRootModeEnabled(enabled: Boolean) = update { it.copy(rootModeEnabled = enabled) }
    suspend fun setShizukuModeEnabled(enabled: Boolean) = update { it.copy(shizukuModeDisabled = !enabled) }
    suspend fun setDhizukuModeEnabled(enabled: Boolean) = update { it.copy(dhizukuModeDisabled = !enabled) }
    suspend fun setPredictiveBackEnabled(enabled: Boolean) = update { it.copy(predictiveBackDisabled = !enabled) }
    suspend fun setDynamicColorEnabled(enabled: Boolean) = update { it.copy(dynamicColorDisabled = !enabled) }
    suspend fun setCustomSeedColor(argb: Int) = update { it.copy(customSeedColor = argb) }
    suspend fun setHapticFeedbackEnabled(enabled: Boolean) = update { it.copy(hapticFeedbackDisabled = !enabled) }
    suspend fun setPowerSaveGuardEnabled(enabled: Boolean) = update { it.copy(powerSaveGuardDisabled = !enabled) }
}
