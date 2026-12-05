@file:Suppress("MatchingDeclarationName")
package com.kuyermqi.quotawidget.ui.home

import android.content.res.Resources
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kuyermqi.quotawidget.R
import com.kuyermqi.quotawidget.domain.WidgetDisplayState
import com.kuyermqi.quotawidget.platform.PlatformIds
import com.kuyermqi.quotawidget.settings.KimiOpenSettings
import com.kuyermqi.quotawidget.settings.PlatformSettingsRepository
import com.kuyermqi.quotawidget.ui.components.ApiKeyBalanceConfigContent
import com.kuyermqi.quotawidget.ui.widgetErrorText
import com.kuyermqi.quotawidget.widget.WidgetSyncCoordinator
import kotlinx.coroutines.launch

@Suppress("MatchingDeclarationName")
class KimiOpenHomeState internal constructor(
    private val settingsRepository: PlatformSettingsRepository,
) {
    var saved by mutableStateOf(KimiOpenSettings())
        internal set
    var draftApiKey by mutableStateOf("")
        internal set
    var lastDisplay by mutableStateOf<String?>(null)
        internal set
    var lastUpdatedAtEpochMs by mutableLongStateOf(0L)
        internal set
    var isSaving by mutableStateOf(false)
        internal set
    var saveError by mutableStateOf<String?>(null)
        internal set
    var loaded by mutableStateOf(false)
        internal set

    val isConfigured: Boolean
        get() = saved.isConfigured

    val isDirty: Boolean
        get() = loaded && draftApiKey != saved.apiKey

    fun discardDrafts() {
        applyLoaded(saved)
        saveError = null
    }

    fun applyLoaded(settings: KimiOpenSettings) {
        saved = settings
        draftApiKey = settings.apiKey
        loaded = true
    }

    fun summaryLabel(
        resources: Resources,
        widgetState: WidgetDisplayState,
        loadingMsg: String,
        reauthMsg: String,
    ): String? {
        if (!isConfigured) return null
        fun balanceLabel(amount: String): String =
            resources.getString(R.string.deepseek_balance_summary, amount)
        return when (widgetState) {
            is WidgetDisplayState.Success -> balanceLabel(widgetState.snapshot.primaryDisplay)
            WidgetDisplayState.Loading -> lastDisplay?.let(::balanceLabel) ?: loadingMsg
            is WidgetDisplayState.Error -> lastDisplay?.let(::balanceLabel)
            WidgetDisplayState.NeedsReauth -> reauthMsg
            WidgetDisplayState.NotConfigured -> null
        }
    }

    internal fun repository(): PlatformSettingsRepository = settingsRepository
}

/** Collects widget state and keeps [KimiOpenHomeState.lastDisplay] in sync. */
@Suppress("MatchingDeclarationName")
@Composable
fun kimiOpenHomeEffects(state: KimiOpenHomeState): WidgetDisplayState {
    val observed by state.repository().observeWidgetState(PlatformIds.KIMI_OPEN)
        .collectAsStateWithLifecycle(initialValue = WidgetDisplayState.NotConfigured)
    LaunchedEffect(observed) {
        if (observed is WidgetDisplayState.Success) {
            state.saveError = null
        }
        val success = observed as? WidgetDisplayState.Success ?: return@LaunchedEffect
        state.lastDisplay = success.snapshot.primaryDisplay
        state.lastUpdatedAtEpochMs = success.snapshot.updatedAtEpochMs
    }
    return observed
}

@Suppress("FunctionNaming")
@Composable
fun ColumnScope.KimiOpenHomeContent(
    state: KimiOpenHomeState,
    onRefreshPlatform: suspend (String) -> WidgetDisplayState,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val msgInvalidKey = stringResource(R.string.kimi_open_invalid_key)

    ApiKeyBalanceConfigContent(
        apiKey = state.draftApiKey,
        onApiKeyChange = {
            state.draftApiKey = it
            state.saveError = null
        },
        apiKeyHint = stringResource(R.string.kimi_open_api_key_hint),
        balance = state.lastDisplay.orEmpty(),
        updatedAtEpochMs = state.lastUpdatedAtEpochMs,
        isDirty = state.isDirty,
        isSaving = state.isSaving,
        saveError = state.saveError,
        onSave = {
            scope.launch {
                val next = KimiOpenSettings(apiKey = state.draftApiKey.trim())
                state.isSaving = true
                state.saveError = null
                try {
                    state.repository().saveKimiOpenSettings(next)
                    state.saved = next
                    state.draftApiKey = next.apiKey
                    if (!next.isConfigured) {
                        state.lastDisplay = null
                        state.lastUpdatedAtEpochMs = 0L
                    }
                    state.saveError = when (
                        val result = onRefreshPlatform(PlatformIds.KIMI_OPEN)
                    ) {
                        is WidgetDisplayState.Error -> widgetErrorText(result.kind, context)
                        WidgetDisplayState.NeedsReauth -> msgInvalidKey
                        else -> null
                    }
                    WidgetSyncCoordinator.syncWidgets(context, "kimi_open_save", PlatformIds.KIMI_OPEN)
                } finally {
                    state.isSaving = false
                }
            }
        },
    )
}
