package de.juliandigitalproducts.evtriggerflows.wear.complication

import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService

class EvtfComplicationService : SuspendingComplicationDataSourceService() {

  override fun getPreviewData(type: ComplicationType): ComplicationData? =
    if (type == ComplicationType.SHORT_TEXT) shortText("EV Trigger Flows") else null

  override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? =
    if (request.complicationType == ComplicationType.SHORT_TEXT) shortText("EV Trigger Flows") else null

  private fun shortText(text: String): ShortTextComplicationData {
    val label = PlainComplicationText.Builder(text).build()
    val content = PlainComplicationText.Builder(getString(de.juliandigitalproducts.evtriggerflows.wear.R.string.app_name)).build()
    return ShortTextComplicationData.Builder(label, content)
      .setTapAction(openAppIntent(this))
      .build()
  }
}
