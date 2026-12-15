package com.petalo.ciclo.wear.tile

import androidx.concurrent.futures.SuspendToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.CircularProgressIndicator
import androidx.wear.protolayout.material.ProgressIndicatorColors
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.EdgeContentLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.petalo.ciclo.wear.R
import com.petalo.ciclo.wear.data.WatchText
import com.petalo.ciclo.wear.ui.WearMainActivity
import com.petalo.ciclo.wear.watchRepository

/** Mosaico rosa: anillo del ciclo, día actual y cuánto falta para la regla. */
class PetaloTileService : TileService() {

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> =
        SuspendToFutureAdapter.launchFuture {
            val layout = layout(requestParams.deviceConfiguration)
            TileBuilders.Tile.Builder()
                .setResourcesVersion(RESOURCES_VERSION)
                .setFreshnessIntervalMillis(60 * 60 * 1000L)
                .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout))
                .build()
        }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> = SuspendToFutureAdapter.launchFuture {
        ResourceBuilders.Resources.Builder().setVersion(RESOURCES_VERSION).build()
    }

    private fun layout(device: DeviceParameters): LayoutElementBuilders.LayoutElement {
        val p = watchRepository.predict()
        val content: LayoutElementBuilders.LayoutElement = if (p == null) {
            Text.Builder(this, getString(R.string.no_data))
                .setTypography(Typography.TYPOGRAPHY_CAPTION2)
                .setColor(argb(BLUSH))
                .setMaxLines(4)
                .build()
        } else {
            EdgeContentLayout.Builder(device)
                .setEdgeContent(
                    CircularProgressIndicator.Builder()
                        .setProgress(WatchText.progress(p))
                        .setCircularProgressIndicatorColors(ProgressIndicatorColors(PINK, TRACK))
                        .build(),
                )
                .setPrimaryLabelTextContent(
                    Text.Builder(this, "🌸 ${getString(R.string.app_name)}")
                        .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                        .setColor(argb(BUBBLEGUM))
                        .build(),
                )
                .setContent(
                    Text.Builder(this, getString(R.string.day, p.cycleDay))
                        .setTypography(Typography.TYPOGRAPHY_DISPLAY3)
                        .setColor(argb(WHITE))
                        .build(),
                )
                .setSecondaryLabelTextContent(
                    Text.Builder(this, WatchText.headline(this, p))
                        .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                        .setColor(argb(BLUSH))
                        .build(),
                )
                .build()
        }
        val open = ModifiersBuilders.Clickable.Builder()
            .setId("abrir")
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(WearMainActivity::class.java.name)
                            .build(),
                    )
                    .build(),
            )
            .build()
        return LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setClickable(open).build())
            .addContent(content)
            .build()
    }

    private companion object {
        const val RESOURCES_VERSION = "1"
        const val PINK = 0xFFFF4FA3.toInt()
        const val BUBBLEGUM = 0xFFFF8CC6.toInt()
        const val BLUSH = 0xFFFFE4F1.toInt()
        const val TRACK = 0xFF4C1F3F.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
