package com.custom.liquidwidget

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * Theo dõi tắt/bật màn hình, mở khoá, tiết kiệm pin, pin yếu và cắm/rút sạc để widget tự dừng
 * toàn bộ hiệu ứng & báo thức khi màn hình tắt (chống hao pin, nóng máy) và chạy lại khi bật màn hình.
 */
class LichAmApp : Application() {

    private val handler = Handler(Looper.getMainLooper())

    private val refresh = Runnable {
        val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        if (!PowerPolicy.isScreenOff && prefs.getString("power_mode", "AUTO") == "ALWAYS_ON") {
            return@Runnable
        }
        LiquidWidgetProvider.refreshAllIfStateChanged(this)
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction("android.os.action.POWER_SAVE_MODE_CHANGED")
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(Intent.ACTION_BATTERY_OKAY)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                handler.removeCallbacks(refresh)
                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        PowerPolicy.isScreenOff = true
                        LiquidWidgetProvider.cancelPeriodicRefresh(this@LichAmApp)
                        LiquidWidgetProvider.refreshAllIfStateChanged(this@LichAmApp)
                    }
                    Intent.ACTION_SCREEN_ON,
                    Intent.ACTION_USER_PRESENT -> {
                        // LiquidWidgetProvider tự xử lý ACTION_SCREEN_ON / ACTION_USER_PRESENT qua Manifest;
                        // không gọi WidgetUpdater.updateAll lần 2 để tránh giật lag Launcher khi mở khoá.
                        PowerPolicy.isScreenOff = false
                    }
                    else -> {
                        handler.postDelayed(refresh, 1200)
                    }
                }
            }
        }, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}
