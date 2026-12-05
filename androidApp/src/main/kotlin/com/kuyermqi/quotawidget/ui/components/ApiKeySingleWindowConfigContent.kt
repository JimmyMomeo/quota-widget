package com.kuyermqi.quotawidget.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kuyermqi.quotawidget.R
import com.kuyermqi.quotawidget.domain.QuotaWindow
import com.kuyermqi.quotawidget.domain.UsageDisplayMode
import com.kuyermqi.quotawidget.domain.UsageProgressStyle
import com.kuyermqi.quotawidget.domain.UsageResetStyle
import com.kuyermqi.quotawidget.domain.UsageWindowKind
import com.kuyermqi.quotawidget.domain.availableUsageWindowKinds

/**
 * Single-window API-key platform editor (AMD Token Factory): key, widget window and
 * display prefs, without the CN/global region switch.
 */
@Suppress("FunctionNaming", "LongParameterList")
@Composable
fun ColumnScope.ApiKeySingleWindowConfigContent(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    apiKeyHint: String,
    windows: List<QuotaWindow>,
    widgetWindowKind: UsageWindowKind,
    onWidgetWindowKindChange: (UsageWindowKind) -> Unit,
    usageDisplayMode: UsageDisplayMode,
    onUsageDisplayModeChange: (UsageDisplayMode) -> Unit,
    usageProgressStyle: UsageProgressStyle,
    onUsageProgressStyleChange: (UsageProgressStyle) -> Unit,
    usageResetStyle: UsageResetStyle,
    onUsageResetStyleChange: (UsageResetStyle) -> Unit,
    isDirty: Boolean,
    isSaving: Boolean,
    saveError: String?,
    onSave: () -> Unit,
    platformName: String = "",
    updatedAtEpochMs: Long = 0L,
) {
    AuthAccountCard {
        SecretOutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = stringResource(R.string.api_key_label),
            supportingText = apiKeyHint,
            enabled = !isSaving,
        )
    }
    Spacer(modifier = Modifier.height(12.dp))

    val availableWindowKinds = availableUsageWindowKinds(windows)
    UsageDisplayPrefsSection(
        windows = windows,
        widgetWindowKind = widgetWindowKind,
        onWidgetWindowKindChange = onWidgetWindowKindChange,
        usageDisplayMode = usageDisplayMode,
        onUsageDisplayModeChange = onUsageDisplayModeChange,
        usageProgressStyle = usageProgressStyle,
        onUsageProgressStyleChange = onUsageProgressStyleChange,
        usageResetStyle = usageResetStyle,
        onUsageResetStyleChange = onUsageResetStyleChange,
        enabled = !isSaving,
        windowKindChoices = availableWindowKinds,
        showWindowKindPicker = availableWindowKinds.size >= 2,
        overviewKinds = emptyList(),
        platformName = platformName,
        updatedAtEpochMs = updatedAtEpochMs,
    )
    if (!saveError.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = saveError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    SaveAction(
        label = stringResource(R.string.action_save),
        enabled = isDirty,
        busy = isSaving,
        onClick = onSave,
        topSpacing = 12.dp,
    )
}
