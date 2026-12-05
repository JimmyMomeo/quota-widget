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
import com.kuyermqi.quotawidget.settings.PlatformSettingsRepository
import com.kuyermqi.quotawidget.settings.ZhipuBigModelSettings
import com.kuyermqi.quotawidget.ui.components.ApiKeyBalanceConfigContent
import com.kuyermqi.quotawidget.ui.widgetErrorText
import com.kuyermqi.quotawidget.widget.WidgetSyncCoordinator
import kotlinx.coroutines.launch

class ZhipuBigModelHomeState internal constructor(
    private val settingsRepository: PlatformSettingsRepository,
) {
    var saved by mutableStateOf(ZhipuBigModelSettings())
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

    fun applyLoaded(settings: ZhipuBigModelSettings) {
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

/** Collects widget state and keeps [ZhipuBigModelHomeState.lastDisplay] in sync. */
@Composable
fun zhipuBigModelHomeEffects(state: ZhipuBigModelHomeState): WidgetDisplayState {
    val observed by state.repository().observeWidgetState(PlatformIds.ZHIPU_BIG_MODEL)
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
fun ColumnScope.ZhipuBigModelHomeContent(
    state: ZhipuBigModelHomeState,
    onRefreshPlatform: suspend (String) -> WidgetDisplayState,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val msgInvalidKey = stringResource(R.string.zhipu_big_model_invalid_key)

    ApiKeyBalanceConfigContent(
        apiKey = state.draftApiKey,
        onApiKeyChange = {
            state.draftApiKey = it
            state.saveError = null
        },
        apiKeyHint = stringResource(R.string.zhipu_big_model_api_key_hint),
        balance = state.lastDisplay.orEmpty(),
        updatedAtEpochMs = state.lastUpdatedAtEpochMs,
        isDirty = state.isDirty,
        isSaving = state.isSaving,
        saveError = state.saveError,
        onSave = {
            scope.launch {
                val next = ZhipuBigModelSettings(apiKey = state.draftApiKey.trim())
                state.isSaving = true
                state.saveError = null
                try {
                    state.repository().saveZhipuBigModelSettings(next)
                    state.saved = next
                    state.draftApiKey = next.apiKey
                    if (!next.isConfigured) {
                        state.lastDisplay = null
                        state.lastUpdatedAtEpochMs = 0L
                    }
                    state.saveError = when (
                        val result = onRefreshPlatform(PlatformIds.ZHIPU_BIG_MODEL)
                    ) {
                        is WidgetDisplayState.Error -> widgetErrorText(result.kind, context)
                        WidgetDisplayState.NeedsReauth -> msgInvalidKey
                        else -> null
                    }
                    WidgetSyncCoordinator.syncWidgets(
                        context,
                        "zhipu_big_model_save",
                        PlatformIds.ZHIPU_BIG_MODEL,
                    )
                } finally {
                    state.isSaving = false
                }
            }
        },
    )
}
