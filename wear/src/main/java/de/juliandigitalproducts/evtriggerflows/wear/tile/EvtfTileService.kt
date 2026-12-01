package de.juliandigitalproducts.evtriggerflows.wear.tile

import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ResourceBuilders.Resources
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material.Chip
import androidx.wear.protolayout.material.ChipColors
import androidx.wear.protolayout.material.Colors
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.MultiSlotLayout
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.wear.R

private const val RESOURCES_VERSION = "1"

class EvtfTileService : TileService() {

  override fun onTileRequest(
    requestParams: RequestBuilders.TileRequest,
  ): ListenableFuture<TileBuilders.Tile> {
    val layout = layout(requestParams.deviceConfiguration)
    val tile = TileBuilders.Tile.Builder()
      .setResourcesVersion(RESOURCES_VERSION)
      .setTileTimeline(Timeline.fromLayoutElement(layout))
      .build()
    return CallbackToFutureAdapter.getFuture { completer ->
      completer.set(tile)
      "EvtfTile"
    }
  }

  override fun onTileResourcesRequest(
    requestParams: RequestBuilders.ResourcesRequest,
  ): ListenableFuture<Resources> {
    val resources = Resources.Builder().setVersion(RESOURCES_VERSION).build()
    return CallbackToFutureAdapter.getFuture { completer ->
      completer.set(resources)
      "EvtfTileResources"
    }
  }

  private fun launch(action: EvtfAction): Clickable =
    Clickable.Builder()
      .setId(action.id)
      .setOnClick(
        ActionBuilders.LaunchAction.Builder()
          .setAndroidActivity(
            ActionBuilders.AndroidActivity.Builder()
              .setPackageName(packageName)
              .setClassName("de.juliandigitalproducts.evtriggerflows.wear.WearMainActivity")
              .build(),
          )
          .build(),
      )
      .build()

  private fun chip(action: EvtfAction, device: DeviceParameters): Chip =
    Chip.Builder(this, launch(action), device)
      // The tile opens EV Trigger Flows on the watch (its action grid), so it says so; it used to read "Open Tesla app".
      .setPrimaryLabelContent(getString(R.string.wear_tile_open))
      .setChipColors(ChipColors.primaryChipColors(Colors.DEFAULT))
      .build()

  private fun layout(device: DeviceParameters): LayoutElementBuilders.LayoutElement =
    PrimaryLayout.Builder(device)
      .setPrimaryLabelTextContent(
        Text.Builder(this, getString(R.string.app_name))
          .setTypography(Typography.TYPOGRAPHY_TITLE3)
          .setColor(androidx.wear.protolayout.ColorBuilders.argb(0xFFFFFFFF.toInt()))
          .build(),
      )
      .setContent(
        MultiSlotLayout.Builder()
          .addSlotContent(chip(EvtfAction.OPEN_TESLA_APP, device))
          .build(),
      )
      .build()
}
