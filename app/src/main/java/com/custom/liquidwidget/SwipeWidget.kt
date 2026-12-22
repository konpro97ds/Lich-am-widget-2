package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/** Widget vuốt (StackView): vuốt lên/xuống để đổi giữa đồng hồ & thời tiết và lịch tháng. */
class SwipeService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        SwipeFactory(applicationContext, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
}

class SwipeFactory(private val context: Context, private val widgetId: Int) : RemoteViewsService.RemoteViewsFactory {

    private companion object {
        const val PAGE_CLOCK = 0
        const val PAGE_MONTH = 1
    }

    private val pages: List<Int> = listOf(PAGE_CLOCK, PAGE_MONTH)

    override fun onCreate() {}
    override fun onDataSetChanged() {}
    override fun onDestroy() {}

    override fun getCount(): Int = pages.size

    override fun getViewAt(position: Int): RemoteViews {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val mgr = AppWidgetManager.getInstance(context)
        val o = mgr.getAppWidgetOptions(widgetId)
        val isLand = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val w = (if (isLand) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 250) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)).coerceAtLeast(160)
        val h = (if (isLand) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 200)).coerceAtLeast(140)
        val cleanOpts = WidgetKit.optsFromPrefs(prefs).copy(enableEffects = false, testEffect = "NONE")
        val cardOpts = if (cleanOpts.widgetStyle == "CLEAR") {
            cleanOpts.copy(bgAlpha = maxOf(cleanOpts.bgAlpha, 65))
        } else {
            cleanOpts.copy(bgAlpha = maxOf(cleanOpts.bgAlpha, 90))
        }
        return when (pages.getOrElse(position) { PAGE_CLOCK }) {
            PAGE_MONTH -> WidgetKit.build(context, WType.MONTH, w, h, cardOpts, widgetId, prefs.getInt("month_offset_$widgetId", 0), true, isSwipe = true)
            else -> WidgetKit.build(context, WType.FLIP, w, h, cardOpts, widgetId, 0, true, isSwipe = true)
        }
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 2
    override fun getItemId(position: Int): Long = pages.getOrElse(position) { 0 }.toLong()
    override fun hasStableIds(): Boolean = true
}
