package com.kuyermqi.quotawidget.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.currentState
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.kuyermqi.quotawidget.platform.PlatformIds
import com.kuyermqi.quotawidget.widget.WidgetGlanceState.toAmdTokenFactoryUsageDisplayMode
import com.kuyermqi.quotawidget.widget.WidgetGlanceState.toAmdTokenFactoryUsageProgressStyle
import com.kuyermqi.quotawidget.widget.WidgetGlanceState.toAmdTokenFactoryUsageResetStyle
import com.kuyermqi.quotawidget.widget.WidgetGlanceState.toAmdTokenFactoryUsageWindowKind
import com.kuyermqi.quotawidget.widget.usage.UsagePercentCompactContent
import com.kuyermqi.quotawidget.widget.usage.UsagePercentWidgetContent

@Suppress("FunctionNaming")
class AmdTokenFactoryWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        providePlatformGlance(context, id, PlatformIds.AMD_TOKEN_FACTORY) {
            state, refreshPhase, openApp, platformTitle ->
            val prefs = currentState<Preferences>()
            UsagePercentWidgetContent(
                platformId = PlatformIds.AMD_TOKEN_FACTORY,
                platformTitle = platformTitle,
                state = state,
                refreshPhase = refreshPhase,
                openApp = openApp,
                windowKind = prefs.toAmdTokenFactoryUsageWindowKind(),
                usageDisplayMode = prefs.toAmdTokenFactoryUsageDisplayMode(),
                usageProgressStyle = prefs.toAmdTokenFactoryUsageProgressStyle(),
                usageResetStyle = prefs.toAmdTokenFactoryUsageResetStyle(),
            )
        }
    }
}

@Suppress("FunctionNaming")
class AmdTokenFactoryCompactWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        providePlatformGlance(context, id, PlatformIds.AMD_TOKEN_FACTORY) {
            state, refreshPhase, openApp, _ ->
            val prefs = currentState<Preferences>()
            UsagePercentCompactContent(
                platformId = PlatformIds.AMD_TOKEN_FACTORY,
                state = state,
                refreshPhase = refreshPhase,
                openApp = openApp,
                windowKind = prefs.toAmdTokenFactoryUsageWindowKind(),
                usageDisplayMode = prefs.toAmdTokenFactoryUsageDisplayMode(),
                usageProgressStyle = prefs.toAmdTokenFactoryUsageProgressStyle(),
                usageResetStyle = prefs.toAmdTokenFactoryUsageResetStyle(),
            )
        }
    }
}

class AmdTokenFactoryWidgetReceiver : QuotaGlanceReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AmdTokenFactoryWidget()
}

class AmdTokenFactoryCompactWidgetReceiver : QuotaGlanceReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AmdTokenFactoryCompactWidget()
}
