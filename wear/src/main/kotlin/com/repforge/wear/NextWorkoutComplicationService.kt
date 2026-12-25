package com.repforge.wear

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.repforge.core.brand.R as BrandR
import java.time.LocalDate
import java.time.ZoneId

/** The next workout, or the one under way, on the watch face. */
class NextWorkoutComplicationService : SuspendingComplicationDataSourceService() {
    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val log = (application as WatchApplication).workouts.current()
        val name = log.running?.name ?: log.nextDay(LocalDate.now(), ZoneId.systemDefault())?.name
        return data(request.complicationType, name ?: getString(R.string.no_plan_title), open())
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        data(type, getString(R.string.next_workout), tap = null)

    private fun data(type: ComplicationType, name: String, tap: PendingIntent?): ComplicationData? {
        val text = PlainComplicationText.Builder(name).build()
        val description = PlainComplicationText.Builder("${getString(R.string.next_workout)}: $name").build()
        val icon = MonochromaticImage.Builder(Icon.createWithResource(this, BrandR.drawable.ic_repforge_small)).build()
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(text, description)
                .setMonochromaticImage(icon)
                .setTapAction(tap)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(text, description)
                .setMonochromaticImage(icon)
                .setTapAction(tap)
                .build()

            else -> null
        }
    }

    private fun open() = PendingIntent.getActivity(
        this,
        0,
        Intent(this, WearMainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
}
