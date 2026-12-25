package com.repforge.wear

import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.tile
import com.repforge.core.brand.R as BrandR
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.hours

/** The next workout, or the one under way, with a button that opens the app there. */
class NextWorkoutTileService : Material3TileService(allowDynamicTheme = false) {
    override suspend fun MaterialScope.tileResponse(requestParams: TileRequest): Tile {
        val log = (application as WatchApplication).workouts.current()
        val running = log.running
        val day = log.nextDay(LocalDate.now(), ZoneId.systemDefault())
        val name = running?.name ?: day?.name
        val lifts = running?.lifts?.size ?: day?.exercises?.size ?: 0
        val label = when {
            running != null -> R.string.resume
            day != null -> R.string.start
            else -> null
        }
        val open = launchAction(ComponentName(this@NextWorkoutTileService, WearMainActivity::class.java))
        val layout = primaryLayout(
            titleSlot = {
                val title = name?.let { resources.getQuantityString(R.plurals.lifts, lifts, lifts) }
                text((title ?: getString(R.string.app_name)).layoutString, color = color(BrandR.color.repforge_mint))
            },
            mainSlot = {
                text(
                    text = (name ?: getString(R.string.no_plan_title)).layoutString,
                    typography = if (name == null) Typography.TITLE_MEDIUM else Typography.DISPLAY_MEDIUM,
                    color = color(BrandR.color.repforge_lime),
                    maxLines = 2,
                )
            },
            bottomSlot = label?.let {
                {
                    textEdgeButton(
                        onClick = clickable(open),
                        colors = ButtonColors(
                            containerColor = color(BrandR.color.repforge_lime),
                            labelColor = color(BrandR.color.repforge_night),
                        ),
                    ) { text(getString(it).layoutString) }
                }
            },
            onClick = clickable(open),
        )
        // The next day changes at midnight without anything happening in the app.
        return tile(Timeline.fromLayoutElement(layout), freshness = 1.hours)
    }

    private fun color(id: Int): LayoutColor = ContextCompat.getColor(this, id).argb
}
