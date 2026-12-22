package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/** Xử lý các nút bấm trên widget (làm mới thời tiết, chuyển tháng). */
class ActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val act = intent.getStringExtra("act") ?: return
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (act) {
            "refresh" -> {
                Toast.makeText(context, "Đang cập nhật thời tiết...", Toast.LENGTH_SHORT).show()
                WeatherWorker.enqueue(context, forceLocation = false, showSpinner = true)
            }
            "month_prev", "month_next", "month_today" -> {
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
                val cur = prefs.getInt("month_offset_$id", 0)
                val next = when (act) {
                    "month_prev" -> cur - 1
                    "month_next" -> cur + 1
                    else -> 0
                }.coerceIn(-240, 240)
                prefs.edit().putInt("month_offset_$id", next).apply()
                refreshWidget(context, id)
            }
            "swipe_toggle" -> {
                if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
                val cur = prefs.getInt("swipe_page_$id", 0)
                val next = if (cur == 1) 0 else 1
                prefs.edit().putInt("swipe_page_$id", next).apply()
                refreshWidget(context, id)
            }
        }
    }

    companion object {
        fun pending(context: Context, action: String, widgetId: Int): android.app.PendingIntent {
            val i = Intent(context, ActionReceiver::class.java)
                .putExtra("act", action)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            return android.app.PendingIntent.getBroadcast(
                context,
                ((action.hashCode() * 31 + widgetId) and 0x7fffffff),
                i,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        }

        /** Mẫu PendingIntent cho StackView (mỗi nút điền thêm "act" bằng fill-in intent). */
        fun template(context: Context): android.app.PendingIntent = android.app.PendingIntent.getBroadcast(
            context,
            9100,
            Intent(context, ActionReceiver::class.java),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_MUTABLE
        )

        fun refreshWidget(context: Context, id: Int) {
            val mgr = AppWidgetManager.getInstance(context)
            val cls = mgr.getAppWidgetInfo(id)?.provider?.className ?: return
            val type = WType.values().firstOrNull { it.providerClass.name == cls } ?: return
            WidgetKit.update(context, mgr, id, type)
        }
    }
}
