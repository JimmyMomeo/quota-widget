package com.kuyermqi.quotawidget.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kuyermqi.quotawidget.R
import com.kuyermqi.quotawidget.domain.CurrencyPreference

/**
 * Balance-only API-key platform editor (Kimi open platform): key and save action,
 * without any usage-window or card-style knobs.
 */
@Suppress("FunctionNaming", "LongParameterList")
@Composable
fun ColumnScope.ApiKeyBalanceConfigContent(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    apiKeyHint: String,
    balance: String,
    updatedAtEpochMs: Long,
    isDirty: Boolean,
    isSaving: Boolean,
    saveError: String?,
    onSave: () -> Unit,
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
    DeepSeekWidgetPreviewCard(
        balance = balance,
        currency = CurrencyPreference.CNY,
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
