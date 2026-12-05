package com.kuyermqi.quotawidget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.kuyermqi.quotawidget.R
import com.kuyermqi.quotawidget.domain.RefreshIconPhase
import com.kuyermqi.quotawidget.domain.WidgetDisplayState
import com.kuyermqi.quotawidget.platform.PlatformIds

/** Zhipu BigModel balance: the stored [QuotaSnapshot.primaryDisplay] is the title. */
class ZhipuBigModelBalanceWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        providePlatformGlance(context, id, PlatformIds.ZHIPU_BIG_MODEL) { state, refreshPhase, openApp, platformTitle ->
            ZhipuBigModelWidgetContent(
                state = state,
                refreshPhase = refreshPhase,
                openApp = openApp,
                platformTitle = platformTitle,
            )
        }
    }
}

class ZhipuBigModelBalanceCompactWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        providePlatformGlance(context, id, PlatformIds.ZHIPU_BIG_MODEL) { state, refreshPhase, openApp, _ ->
            ZhipuBigModelCompactWidgetContent(
                state = state,
                refreshPhase = refreshPhase,
                openApp = openApp,
            )
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun ZhipuBigModelWidgetContent(
    state: WidgetDisplayState,
    refreshPhase: RefreshIconPhase,
    openApp: Action,
    platformTitle: String,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .systemWidgetBackgroundCornerRadius()
            .clickableNoRipple(openApp),
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_rounded_bg),
            contentDescription = null,
            colorFilter = ColorFilter.tint(GlanceTheme.colors.widgetBackground),
            modifier = GlanceModifier.fillMaxSize(),
        )
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 22.dp),
        ) {
            WidgetHeader(PlatformIds.ZHIPU_BIG_MODEL, platformTitle, refreshPhase, openApp)
            Spacer(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxWidth()
                    .clickableNoRipple(openApp),
            )
            when (state) {
                is WidgetDisplayState.Success -> {
                    val balance = state.snapshot.primaryDisplay
                    BalanceBlock(
                        title = balance,
                        subtitle = updatedAtLabel(state.snapshot.updatedAtEpochMs),
                        titleSize = balanceTitleSize(balance, compact = false),
                        openApp = openApp,
                    )
                }
                else -> WidgetStatusBlock(state = state, openApp = openApp)
            }
        }
    }
}

@Suppress("FunctionNaming")
@Composable
private fun ZhipuBigModelCompactWidgetContent(
    state: WidgetDisplayState,
    refreshPhase: RefreshIconPhase,
    openApp: Action,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .systemWidgetBackgroundCornerRadius()
            .clickableNoRipple(openApp),
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_rounded_bg),
            contentDescription = null,
            colorFilter = ColorFilter.tint(GlanceTheme.colors.widgetBackground),
            modifier = GlanceModifier.fillMaxSize(),
        )
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (state) {
                is WidgetDisplayState.Success -> {
                    val title = state.snapshot.primaryDisplay
                    val subtitle = updatedAtLabel(state.snapshot.updatedAtEpochMs, compact = true)
                    val titleSize = balanceTitleSize(title, compact = true)
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickableNoRipple(openApp),
                    ) {
                        Text(
                            text = title,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = titleSize,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.clickableNoRipple(openApp),
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = subtitle,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 10.sp,
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.clickableNoRipple(openApp),
                            )
                        }
                    }
                }
                else -> CompactStatusTitle(
                    state = state,
                    openApp = openApp,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
            RefreshButton(
                platformId = PlatformIds.ZHIPU_BIG_MODEL,
                phase = refreshPhase,
                hitSize = 34.dp,
                iconSize = 30.dp,
                spinnerSize = 28.dp,
            )
        }
    }
}

class ZhipuBigModelBalanceWidgetReceiver : QuotaGlanceReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ZhipuBigModelBalanceWidget()
}

class ZhipuBigModelBalanceCompactWidgetReceiver : QuotaGlanceReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ZhipuBigModelBalanceCompactWidget()
}
