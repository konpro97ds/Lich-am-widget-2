package com.custom.liquidwidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.transition.ChangeBounds
import android.transition.Fade
import android.transition.TransitionManager
import android.transition.TransitionSet
import android.graphics.Typeface
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

class MainActivity : AppCompatActivity() {

    private data class CityItem(val name: String, val lat: Float, val lon: Float)

    private val cityList = listOf(
        CityItem("📍 Tự động định vị khu vực của tôi", 0f, 0f),
        CityItem("TP. Hồ Chí Minh", 10.8231f, 106.6297f),
        CityItem("Hà Nội", 21.0285f, 105.8542f),
        CityItem("Đà Nẵng", 16.0544f, 108.2022f),
        CityItem("Hải Phòng", 20.8449f, 106.6881f),
        CityItem("Cần Thơ", 10.0452f, 105.7469f),
        CityItem("Nha Trang (Khánh Hòa)", 12.2388f, 109.1967f),
        CityItem("Đà Lạt (Lâm Đồng)", 11.9404f, 108.4583f),
        CityItem("Vũng Tàu (Bà Rịa - VT)", 10.4114f, 107.1362f),
        CityItem("Huế (Thừa Thiên Huế)", 16.4637f, 107.5909f),
        CityItem("Quy Nhơn (Bình Định)", 13.7820f, 109.2197f),
        CityItem("Buôn Ma Thuột (Đắk Lắk)", 12.6667f, 108.0500f),
        CityItem("Biên Hòa (Đồng Nai)", 10.9453f, 106.8243f),
        CityItem("Thủ Dầu Một (Bình Dương)", 10.9804f, 106.6519f),
        CityItem("Vinh (Nghệ An)", 18.6796f, 105.6813f),
        CityItem("Thanh Hóa", 19.8067f, 105.7852f),
        CityItem("Hạ Long (Quảng Ninh)", 20.9599f, 107.0425f),
        CityItem("Phú Quốc (Kiên Giang)", 10.2899f, 103.9840f),
        CityItem("Cà Mau", 9.1769f, 105.1524f)
    )

    private val fontLabels = listOf(
        "Mặc định (Sans Bold)",
        "Chữ có chân sang trọng (Serif)",
        "Chữ kỹ thuật số (Monospace)",
        "Nét mảnh hiện đại (Sans Light)",
        "Nghiêng nghệ thuật (Serif Italic)",
        "Phông chữ / Thư pháp tự chọn (.ttf / .otf)"
    )
    private val fontValues = listOf("DEFAULT", "SERIF", "MONO", "LIGHT", "ITALIC", "CUSTOM")

    private val bgLabels = listOf("Xanh Đêm Sâu (#0F172A)", "Đen Kính Mờ (#090D16)", "Xanh Đại Dương (#0C4A6E)", "Tím Hoàng Hôn (#311042)", "Rêu Ngọc Lục (#064E3B)")
    private val bgValues = listOf("#0F172A", "#090D16", "#0C4A6E", "#311042", "#064E3B")

    private val accentLabels = listOf("Vàng Nắng Ấm (#FFD54F)", "Xanh Băng Giá (#7DD3FC)", "Hồng Hoa Đào (#FDA4AF)", "Xanh Bạc Hà (#6EE7B7)", "Trắng Tinh Khôi (#FFFFFF)")
    private val accentValues = listOf("#FFD54F", "#7DD3FC", "#FDA4AF", "#6EE7B7", "#FFFFFF")

    private val effectLabels = listOf(
        "Tự động theo Thời tiết & Lễ Tết (AUTO)",
        "Mưa rơi & Giọt đọng (RAIN)",
        "Giông bão & Sấm chớp (THUNDER)",
        "Trời quang · mặt trời hào quang (CLEAR)",
        "Nắng ấm rực rỡ (SUN)",
        "Nắng nhẹ & Mây trôi (SUN_CLOUD)",
        "Trăng sao ban đêm (MOON)",
        "Trăng mờ & Mây đêm (MOON_CLOUD)",
        "Mây nhiều âm u (CLOUD)",
        "Tết Nguyên Đán & Pháo hoa (TET)",
        "Quốc Khánh 2/9 · Bác Hồ, Cờ & Pháo Hoa (NATIONAL_29)",
        "Quốc Khánh / 30-4 / 1-5 Cờ Đỏ Sao Vàng (NATIONAL)",
        "Sinh nhật Bác Hồ 19/5 & Hoa Sen (UNCLE_HO)",
        "Năm Mới 1/1 Happy New Year (NEW_YEAR)",
        "Tết Trung Thu Trăng Rằm (MID_AUTUMN)",
        "Giáng Sinh 24-25/12 · Cây thông & Tuyết rơi (XMAS)",
        "Quốc tế Phụ nữ 8/3 · Hoa đung đưa (WOMENS_INTL)",
        "Phụ nữ Việt Nam 20/10 · Áo dài & Tóc bay (VN_WOMEN)",
        "Ngày của Mẹ 9/5 · Dây len đung đưa (MOTHERS_DAY)",
        "Ngày của Cha 21/6 · Mái tóc đung đưa (FATHERS_DAY)",
        "Lễ Vu Lan báo hiếu 15/7 ÂL · Hồng & Hoa đăng (VU_LAN)",
        "Vía Thần Tài 10/1 ÂL · Vàng & Tài lộc (THAN_TAI)",
        "Tết Đoan Ngọ 5/5 ÂL · Bánh ú & Lá xanh (DOAN_NGO)",
        "Nhà giáo Việt Nam 20/11 · Sách vở lơ lửng (TEACHERS_DAY)",
        "Lễ Tình Nhân 14/2 · Trái tim pha lê (VALENTINE)",
        "Hoa sen & nước trôi · 1, 14, 15, 28/29 ÂL (LOTUS)",
        "Đưa Táo về trời · 23/12 ÂL (KITCHEN_GODS)",
        "Trống đồng Việt Nam · 10/3 ÂL & 25/11 (BRONZE_DRUM)",
        "Đồng hồ đóng băng · trời quá lạnh (FREEZE)",
        "Đồng hồ đổ mồ hôi & máy lạnh · quá nóng (MELT)"
    )
    private val effectValues = listOf(
        "AUTO", "RAIN", "THUNDER", "CLEAR", "SUN", "SUN_CLOUD", "MOON", "MOON_CLOUD", "CLOUD",
        "TET", "NATIONAL_29", "NATIONAL", "UNCLE_HO", "NEW_YEAR", "MID_AUTUMN", "XMAS",
        "WOMENS_INTL", "VN_WOMEN", "MOTHERS_DAY", "FATHERS_DAY", "VU_LAN", "THAN_TAI",
        "DOAN_NGO", "TEACHERS_DAY", "VALENTINE",
        "LOTUS", "KITCHEN_GODS", "BRONZE_DRUM", "FREEZE", "MELT"
    )

    // ---- các lựa chọn mới ----
    private val themeLabels = listOf("Tự động theo hệ thống", "Sáng", "Tối")
    private val themeValues = listOf("AUTO", "LIGHT", "DARK")

    private val clockFormatLabels = listOf("24 giờ (13:05)", "12 giờ có số 0 (01:05)", "12 giờ gọn (1:05)")
    private val clockFormatValues = listOf("24", "12", "12N")

    private val clockColorLabels = listOf("Theo giao diện (mặc định)", "Theo màu nhấn", "Vàng nắng ấm", "Xanh băng giá", "Hồng hoa đào", "Xanh bạc hà")
    private val clockColorValues = listOf("AUTO", "ACCENT", "GOLD", "ICE", "ROSE", "MINT")

    private val clockBgLabels = listOf("Không nền", "Nền kính mờ quanh đồng hồ")
    private val clockBgValues = listOf("NONE", "GLASS")

    private val clockColonLabels = listOf("Bật nhấp nháy (Blink)", "Tắt nháy (Sáng tĩnh)", "Ẩn dấu hai chấm")
    private val clockColonValues = listOf("BLINK", "SOLID", "HIDDEN")

    private val quoteLabels = listOf("Tắt", "Chỉ ngày lễ & kỷ niệm", "Mỗi ngày một câu ca dao, tục ngữ", "Ngẫu nhiên thư pháp & danh ngôn")
    private val quoteValues = listOf("OFF", "EVENT", "DAILY", "RANDOM")

    private val presetLabels = listOf(
        "— Chọn mẫu nhanh —",
        "Cổ điển · giờ to, chữ trắng",
        "Hiện đại · nền kính, màu nhấn",
        "Nắng ấm · vàng, căn giữa",
        "Tối giản · nhỏ gọn, xanh băng"
    )

    private lateinit var previewRoot: View
    private lateinit var prefs: android.content.SharedPreferences

    private lateinit var sbClockSize: SeekBar
    private lateinit var tvClockSizeVal: TextView
    private lateinit var sbTextScale: SeekBar
    private lateinit var tvTextScaleVal: TextView
    private lateinit var sbBgAlpha: SeekBar
    private lateinit var tvBgAlphaVal: TextView
    private lateinit var sbFrost: SeekBar
    private lateinit var tvFrostVal: TextView

    private lateinit var spCitySelect: Spinner
    private lateinit var spLayoutMode: Spinner
    private lateinit var spFontType: Spinner
    private lateinit var spBgColor: Spinner
    private lateinit var spAccentColor: Spinner
    private lateinit var swEnableEffects: Switch
    private lateinit var spTestEffect: Spinner
    private lateinit var themePillAuto: TextView
    private lateinit var themePillLight: TextView
    private lateinit var themePillDark: TextView
    private var selectedThemeMode: String = "AUTO"
    private lateinit var spClockPreset: Spinner
    private lateinit var spClockFormat: Spinner
    private lateinit var spClockColor: Spinner
    private lateinit var swClockBg: Switch
    private lateinit var spClockBg: Spinner
    private lateinit var spClockColon: Spinner
    private lateinit var sbColonSize: SeekBar
    private lateinit var tvColonSizeVal: TextView
    private lateinit var tvCustomFontSample: TextView
    private lateinit var btnPickFontFolder: Button
    private lateinit var btnChooseFolderFont: Button
    private lateinit var tvFontFolderStatus: TextView
    private var folderFontEntries: List<CustomFontStore.FontFileEntry> = emptyList()
    private lateinit var spQuoteMode: Spinner
    private lateinit var spWeatherSource: Spinner
    private lateinit var etWeatherKey: EditText
    private lateinit var tvWeatherKeyHint: TextView
    private lateinit var tvWeatherStatus: TextView
    private lateinit var tvQuotePreview: TextView
    private lateinit var tvTodayInfo: TextView
    private lateinit var spPowerMode: Spinner
    private lateinit var tvBatteryInfo: TextView
    private lateinit var swSceneAvoid: Switch
    private lateinit var sbSceneSize: SeekBar
    private lateinit var tvSceneSizeVal: TextView
    private lateinit var sbSceneShift: SeekBar
    private lateinit var tvSceneShiftVal: TextView
    private lateinit var sbSceneShiftY: SeekBar
    private lateinit var tvSceneShiftYVal: TextView
    private lateinit var spWidgetStyle: Spinner
    private lateinit var swClockDate: Switch
    private lateinit var sbLunarScale: SeekBar
    private lateinit var tvLunarScaleVal: TextView
    private lateinit var spCountdown: Spinner
    private lateinit var rootMain: ViewGroup
    private lateinit var llTabsBar: View
    private lateinit var tabDockController: ColorOsMotion.TabDockController
    private lateinit var scrollContent: ScrollView
    private lateinit var llGallery: LinearLayout
    private lateinit var previewAlt: FrameLayout
    private lateinit var previewWrapper: FrameLayout
    private lateinit var tvSubtitle: TextView
    private lateinit var llBottomActions: View
    private lateinit var tvSelectedPlace: TextView
    private lateinit var etPlaceSearch: EditText
    private lateinit var btnSearchPlace: Button
    private lateinit var tvPlaceSearchStatus: TextView
    private lateinit var llPlaceResults: LinearLayout
    private lateinit var btnPinWidget: Button
    private lateinit var btnSyncWeather: Button
    private lateinit var pbSyncWeatherSpin: ProgressBar
    private lateinit var lunarTabHelper: LunarTabHelper
    private lateinit var swGlassShimmer: Switch
    private lateinit var swShowBattery: Switch
    private lateinit var tvBatteryWarning: TextView
    private lateinit var tvCustomBgStatus: TextView
    private lateinit var btnPickCustomBg: Button
    private lateinit var btnResetCustomBg: Button
    private lateinit var sbCustomBgDim: SeekBar
    private lateinit var tvCustomBgDimVal: TextView
    private lateinit var swBgGpsDot: Switch
    private lateinit var swBgHideWeatherFx: Switch
    private lateinit var llBgPresets: LinearLayout
    private lateinit var swTextShadow: Switch
    private lateinit var rowPickTextColor: View
    private lateinit var vDotTextColor: View
    private lateinit var tvValTextColor: TextView
    private lateinit var rowPickLunarStrip: View
    private lateinit var vDotLunarStrip: View
    private lateinit var tvValLunarStrip: TextView
    private lateinit var rowPickGlassBorder: View
    private lateinit var vDotGlassBorder: View
    private lateinit var tvValGlassBorder: TextView
    private lateinit var rowPickShadowColor: View
    private lateinit var vDotShadowColor: View
    private lateinit var tvValShadowColor: TextView
    private lateinit var rowPickClockColor: View
    private lateinit var vDotClockColor: View
    private lateinit var tvValClockColor: TextView
    private var selectedTextColorHex: String = "AUTO"
    private var selectedLunarStripColorHex: String = "AUTO"
    private var selectedGlassBorderColorHex: String = "AUTO"
    private var selectedShadowColorHex: String = "#B3000000"
    private var customClockColorHex: String? = null
    private val bgThumbCache = HashMap<String, android.graphics.Bitmap>()
    private val thumbnailCache = HashMap<String, android.graphics.Bitmap>()
    private val syncHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var syncTimeoutRunnable: Runnable? = null
    private var previewDebounceRunnable: Runnable? = null
    private var selectedType: WType? = null
    private var swipePreviewPage: Int = 0
    private var lastRenderedAltType: WType? = null
    private var previewHeightAnimator: android.animation.ValueAnimator? = null
    private var lastBatPct: Int = Int.MIN_VALUE
    private var lastBatCharging: Boolean = false
    private var lastBatTempDeci: Int = Int.MIN_VALUE
    private var wasWeatherSyncingUi: Boolean = false
    private var didPostInitialPreview: Boolean = false
    private var customPlaceName: String? = null
    private var customPlaceLat: Float = 0f
    private var customPlaceLon: Float = 0f
    private var lastCitySpinnerPos: Int = 0

    private val styleLabels = listOf("Kính lỏng", "Sáng", "Tối", "Trong suốt")
    private val styleValues = listOf("LIQUID", "LIGHT", "DARK", "CLEAR")
    private val countdownLabels = listOf("Tắt", "Ở dòng ngày dương (thứ, ngày tháng năm)", "Ở dòng âm lịch", "Chỉ đếm ngược sự kiện của tôi")
    private val countdownValues = listOf("OFF", "SOLAR", "LUNAR", "CUSTOM")
    private var currentTab = 0
    private var expandedCustIndex = 0
    private var isUiReady = false

    private val powerLabels = listOf("Tự động (khuyên dùng)", "Luôn chạy hiệu ứng", "Luôn tiết kiệm (chỉ hình tĩnh)")
    private val powerValues = listOf("AUTO", "ALWAYS_ON", "SAVER")

    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { refreshBattery() }
    }

    private val screenStateReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    PowerPolicy.isScreenOff = true
                    sendBroadcast(Intent(this@MainActivity, LiquidWidgetProvider::class.java).apply {
                        action = Intent.ACTION_SCREEN_OFF
                    })
                }
                Intent.ACTION_SCREEN_ON -> {
                    PowerPolicy.isScreenOff = false
                }
            }
        }
    }

    // 0: Lịch âm · 1: Cài đặt · 2: Nền · 3: Kiểu widget
    private val tabIds = intArrayOf(R.id.tab_lunar, R.id.tab_customize, R.id.tab_bg, R.id.tab_6)
    private val secIds = intArrayOf(R.id.sec_lunar, R.id.sec_customize, R.id.sec_bg, R.id.sec_6)
    private val accHdrIds = intArrayOf(R.id.acc_hdr_0, R.id.acc_hdr_1, R.id.acc_hdr_2, R.id.acc_hdr_3, R.id.acc_hdr_4)
    private val accArrIds = intArrayOf(R.id.acc_arr_0, R.id.acc_arr_1, R.id.acc_arr_2, R.id.acc_arr_3, R.id.acc_arr_4)
    private val accSecIds = intArrayOf(R.id.sec_0, R.id.sec_1, R.id.sec_2, R.id.sec_3, R.id.sec_4)

    // API key đang nhập cho từng nguồn (OWM / WeatherAPI)
    private val keyDraft = mutableMapOf<String, String>()
    private var shownKeySource = WeatherSources.OPEN_METEO
    private val handler = Handler(Looper.getMainLooper())

    private val locationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerWeatherSync(forceLocation = true)
            Toast.makeText(this, "Đã cấp quyền vị trí, đang lấy thời tiết khu vực của bạn...", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickFontLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            applyCustomFontUri(uri, preferredName = null)
        }
    }

    private val pickFontFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {}
            val folderName = CustomFontStore.saveFolderUri(this, prefs, treeUri)
            val (entries, autoApplied) = CustomFontStore.syncAutoFromFolder(this, prefs, autoApplyFirstIfMissing = true)
            folderFontEntries = entries
            refreshFolderFontsUi()
            if (autoApplied != null) {
                spFontType.setSelection(fontValues.indexOf("CUSTOM"))
                refreshCustomFontSample(customNameOverride = autoApplied.displayName)
                refreshInfoTexts()
                updateLivePreview()
                refreshWidgets()
                Toast.makeText(
                    this,
                    "Đã liên kết \"$folderName\" (${entries.size} phông) và tự áp dụng ${autoApplied.displayName}",
                    Toast.LENGTH_SHORT
                ).show()
            } else if (entries.isNotEmpty()) {
                Toast.makeText(
                    this,
                    "Đã liên kết \"$folderName\": tìm thấy ${entries.size} phông chữ .ttf/.otf",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Thư mục \"$folderName\" chưa có file .ttf hoặc .otf nào.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private val pickBgLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            Thread {
                val ok = BackgroundPresets.saveGalleryImage(this, uri)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (ok) {
                        prefs.edit().putString("custom_bg_mode", BackgroundPresets.MODE_GALLERY).apply()
                        bgThumbCache.clear()
                        refreshBgStatus()
                        buildBackgroundGallery()
                        updateLivePreview()
                        refreshWidgets()
                        Toast.makeText(this, "Đã áp dụng ảnh nền mới cho widget!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Không đọc được ảnh này. Vui lòng thử ảnh khác.", Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        }
    }

    private fun nightModeOf(theme: String?) = when (theme) {
        "LIGHT" -> AppCompatDelegate.MODE_NIGHT_NO
        "DARK" -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    private fun adapterOf(labels: List<String>) =
        ArrayAdapter(this, R.layout.spinner_glass_item, labels).apply {
            setDropDownViewResource(R.layout.spinner_glass_dropdown_item)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        AppCompatDelegate.setDefaultNightMode(nightModeOf(prefs.getString("widget_theme", "AUTO")))
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNightMode
            isAppearanceLightNavigationBars = !isNightMode
        }

        rootMain = findViewById(R.id.root_main)
        llTabsBar = findViewById(R.id.ll_tabs_bar)
        scrollContent = findViewById(R.id.scroll_content)
        val baseLeft = rootMain.paddingLeft
        val baseTop = rootMain.paddingTop
        val baseRight = rootMain.paddingRight
        val baseBottom = rootMain.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(rootMain) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(
                baseLeft + bars.left,
                baseTop + bars.top,
                baseRight + bars.right,
                baseBottom + bars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(rootMain)

        previewRoot = findViewById(R.id.included_widget_preview)
        sbClockSize = findViewById(R.id.sb_clock_size)
        tvClockSizeVal = findViewById(R.id.tv_clock_size_val)
        sbTextScale = findViewById(R.id.sb_text_scale)
        tvTextScaleVal = findViewById(R.id.tv_text_scale_val)
        sbBgAlpha = findViewById(R.id.sb_bg_alpha)
        tvBgAlphaVal = findViewById(R.id.tv_bg_alpha_val)
        sbFrost = findViewById(R.id.sb_frost)
        tvFrostVal = findViewById(R.id.tv_frost_val)

        spCitySelect = findViewById(R.id.sp_city_select)
        spLayoutMode = findViewById(R.id.sp_layout_mode)
        spFontType = findViewById(R.id.sp_font_type)
        spBgColor = findViewById(R.id.sp_bg_color)
        spAccentColor = findViewById(R.id.sp_accent_color)
        swEnableEffects = findViewById(R.id.sw_enable_effects)
        spTestEffect = findViewById(R.id.sp_test_effect)
        themePillAuto = findViewById(R.id.theme_pill_auto)
        themePillLight = findViewById(R.id.theme_pill_light)
        themePillDark = findViewById(R.id.theme_pill_dark)
        selectedThemeMode = prefs.getString("widget_theme", "AUTO") ?: "AUTO"
        spClockPreset = findViewById(R.id.sp_clock_preset)
        spClockFormat = findViewById(R.id.sp_clock_format)
        spClockColor = findViewById(R.id.sp_clock_color)
        swClockBg = findViewById(R.id.sw_clock_bg)
        spClockBg = findViewById(R.id.sp_clock_bg)
        spClockColon = findViewById(R.id.sp_clock_colon)
        sbColonSize = findViewById(R.id.sb_colon_size)
        tvColonSizeVal = findViewById(R.id.tv_colon_size_val)
        tvCustomFontSample = findViewById(R.id.tv_custom_font_sample)
        btnPickFontFolder = findViewById(R.id.btn_pick_font_folder)
        btnChooseFolderFont = findViewById(R.id.btn_choose_folder_font)
        tvFontFolderStatus = findViewById(R.id.tv_font_folder_status)
        spQuoteMode = findViewById(R.id.sp_quote_mode)
        spWeatherSource = findViewById(R.id.sp_weather_source)
        etWeatherKey = findViewById(R.id.et_weather_key)
        tvWeatherKeyHint = findViewById(R.id.tv_weather_key_hint)
        tvWeatherStatus = findViewById(R.id.tv_weather_status)
        tvQuotePreview = findViewById(R.id.tv_quote_preview)
        tvTodayInfo = findViewById(R.id.tv_today_info)
        spPowerMode = findViewById(R.id.sp_power_mode)
        tvBatteryInfo = findViewById(R.id.tv_battery_info)
        swGlassShimmer = findViewById(R.id.sw_glass_shimmer)
        swShowBattery = findViewById(R.id.sw_show_battery)
        tvBatteryWarning = findViewById(R.id.tv_battery_warning)
        swSceneAvoid = findViewById(R.id.sw_scene_avoid)
        sbSceneSize = findViewById(R.id.sb_scene_size)
        tvSceneSizeVal = findViewById(R.id.tv_scene_size_val)
        sbSceneShift = findViewById(R.id.sb_scene_shift)
        tvSceneShiftVal = findViewById(R.id.tv_scene_shift_val)
        sbSceneShiftY = findViewById(R.id.sb_scene_shift_y)
        tvSceneShiftYVal = findViewById(R.id.tv_scene_shift_y_val)
        tvCustomBgStatus = findViewById(R.id.tv_custom_bg_status)
        btnPickCustomBg = findViewById(R.id.btn_pick_custom_bg)
        btnResetCustomBg = findViewById(R.id.btn_reset_custom_bg)
        sbCustomBgDim = findViewById(R.id.sb_custom_bg_dim)
        tvCustomBgDimVal = findViewById(R.id.tv_custom_bg_dim_val)
        swBgGpsDot = findViewById(R.id.sw_bg_gps_dot)
        swBgHideWeatherFx = findViewById(R.id.sw_bg_hide_weather_fx)
        llBgPresets = findViewById(R.id.ll_bg_presets)
        swTextShadow = findViewById(R.id.sw_text_shadow)
        rowPickTextColor = findViewById(R.id.row_pick_text_color)
        vDotTextColor = findViewById(R.id.v_dot_text_color)
        tvValTextColor = findViewById(R.id.tv_val_text_color)
        rowPickLunarStrip = findViewById(R.id.row_pick_lunar_strip_color)
        vDotLunarStrip = findViewById(R.id.v_dot_lunar_strip)
        tvValLunarStrip = findViewById(R.id.tv_val_lunar_strip)
        rowPickGlassBorder = findViewById(R.id.row_pick_glass_border)
        vDotGlassBorder = findViewById(R.id.v_dot_glass_border)
        tvValGlassBorder = findViewById(R.id.tv_val_glass_border)
        rowPickShadowColor = findViewById(R.id.row_pick_shadow_color)
        vDotShadowColor = findViewById(R.id.v_dot_shadow_color)
        tvValShadowColor = findViewById(R.id.tv_val_shadow_color)
        rowPickClockColor = findViewById(R.id.row_pick_clock_color)
        vDotClockColor = findViewById(R.id.v_dot_clock_color)
        tvValClockColor = findViewById(R.id.tv_val_clock_color)
        spWidgetStyle = findViewById(R.id.sp_widget_style)
        swClockDate = findViewById(R.id.sw_clock_date)
        sbLunarScale = findViewById(R.id.sb_lunar_scale)
        tvLunarScaleVal = findViewById(R.id.tv_lunar_scale_val)
        spCountdown = findViewById(R.id.sp_countdown)
        llGallery = findViewById(R.id.ll_widget_gallery)
        previewAlt = findViewById(R.id.preview_alt)
        previewWrapper = findViewById(R.id.preview_wrapper)
        tvSubtitle = findViewById(R.id.tv_subtitle)
        llBottomActions = findViewById(R.id.ll_bottom_actions)
        tvSelectedPlace = findViewById(R.id.tv_selected_place)
        etPlaceSearch = findViewById(R.id.et_place_search)
        btnSearchPlace = findViewById(R.id.btn_search_place)
        tvPlaceSearchStatus = findViewById(R.id.tv_place_search_status)
        llPlaceResults = findViewById(R.id.ll_place_results)

        val btnPickFont = findViewById<Button>(R.id.btn_pick_font)
        btnSyncWeather = findViewById(R.id.btn_sync_weather)
        pbSyncWeatherSpin = findViewById(R.id.pb_sync_weather_spin)
        btnPinWidget = findViewById(R.id.btn_pin_widget)
        val btnApply = findViewById<Button>(R.id.btn_apply)

        val savedTypeKey = prefs.getString("selected_widget_type", "") ?: ""
        selectedType = if (savedTypeKey.isEmpty()) null else WType.values().firstOrNull { it.key == savedTypeKey }
        updatePinButtonLabel()

        // ---------------- khu vực ----------------
        spCitySelect.adapter = adapterOf(cityList.map { it.name })
        val savedLocMode = prefs.getString("location_mode", "AUTO")
        val savedManualCity = prefs.getString("manual_city_name", "").orEmpty().trim()
        val presetCityIdx = if (savedLocMode == "MANUAL") cityList.indexOfFirst { it.name == savedManualCity } else -1
        val initCityIdx = if (savedLocMode == "MANUAL") {
            if (presetCityIdx >= 1) {
                customPlaceName = null
                presetCityIdx
            } else if (savedManualCity.isNotEmpty()) {
                customPlaceName = savedManualCity
                customPlaceLat = prefs.getFloat("manual_lat", 0f)
                customPlaceLon = prefs.getFloat("manual_lon", 0f)
                0
            } else {
                0
            }
        } else 0
        lastCitySpinnerPos = initCityIdx
        spCitySelect.setSelection(initCityIdx)
        refreshSelectedPlaceLabel()
        btnSearchPlace.setOnClickListener { runPlaceSearch() }
        etPlaceSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                runPlaceSearch()
                true
            } else false
        }

        // ---------------- thanh trượt ----------------
        val initClock = prefs.getInt("clock_size", 46)
        sbClockSize.progress = (initClock - 24).coerceIn(0, 36)
        val initScale = prefs.getInt("text_scale", 95)
        sbTextScale.progress = (initScale - 70).coerceIn(0, 60)
        sbBgAlpha.progress = prefs.getInt("bg_alpha", 48).coerceIn(0, 100)
        sbFrost.progress = prefs.getInt("frost", 55).coerceIn(0, 100)
        sbSceneSize.progress = (prefs.getInt("scene_size", 100) - 50).coerceIn(0, 100)
        sbLunarScale.progress = (prefs.getInt("lunar_scale", 100) - 70).coerceIn(0, 90)
        swClockDate.isChecked = prefs.getBoolean("clock_date", true)
        sbSceneShift.progress = (prefs.getInt("scene_shift", 0) + 80).coerceIn(0, 160)
        sbSceneShiftY.progress = prefs.getInt("scene_shift_y", 0).coerceIn(0, 80)
        sbColonSize.progress = (prefs.getInt("colon_size", 100) - 50).coerceIn(0, 110)
        swSceneAvoid.isChecked = prefs.getBoolean("scene_avoid", true)
        syncSeekLabels()
        refreshCustomFontSample()

        val seekListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                syncSeekLabels()
                scheduleLivePreview(immediate = false)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {
                scheduleLivePreview(immediate = true)
                if (currentTab == 3 && (sb === sbBgAlpha || sb === sbFrost || sb === sbClockSize || sb === sbTextScale)) {
                    buildGallery()
                }
            }
        }
        sbClockSize.setOnSeekBarChangeListener(seekListener)
        sbTextScale.setOnSeekBarChangeListener(seekListener)
        sbBgAlpha.setOnSeekBarChangeListener(seekListener)
        sbFrost.setOnSeekBarChangeListener(seekListener)
        sbSceneSize.setOnSeekBarChangeListener(seekListener)
        sbLunarScale.setOnSeekBarChangeListener(seekListener)
        sbSceneShift.setOnSeekBarChangeListener(seekListener)
        sbSceneShiftY.setOnSeekBarChangeListener(seekListener)
        sbColonSize.setOnSeekBarChangeListener(seekListener)

        // ---------------- danh sách lựa chọn ----------------
        syncThemePills(themePillAuto, themePillLight, themePillDark, selectedThemeMode)
        ColorOsMotion.bindTapGlow(themePillAuto, scaleDown = 0.96f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(themePillLight, scaleDown = 0.96f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(themePillDark, scaleDown = 0.96f, delayForScroll = true)
        themePillAuto.setOnClickListener { applyThemeMode("AUTO") }
        themePillLight.setOnClickListener { applyThemeMode("LIGHT") }
        themePillDark.setOnClickListener { applyThemeMode("DARK") }

        spLayoutMode.adapter = adapterOf(listOf("Giờ bên Trái (Mặc định)", "Giờ Căn Giữa", "Giờ bên Phải"))
        spLayoutMode.setSelection(prefs.getInt("layout_mode", 0).coerceIn(0, 2))

        spFontType.adapter = adapterOf(fontLabels)
        val savedFontRaw = prefs.getString("font_type", "DEFAULT") ?: "DEFAULT"
        val normalizedSavedFont = when (savedFontRaw) {
            "CALLIGRAPHY", "CALLIGRAPHY_SOFT" -> if (CustomFontStore.hasCustomFont(this)) "CUSTOM" else "DEFAULT"
            else -> savedFontRaw
        }
        spFontType.setSelection(fontValues.indexOf(normalizedSavedFont).coerceAtLeast(0))
        folderFontEntries = CustomFontStore.loadCachedEntries(prefs)
        refreshFolderFontsUi()

        spBgColor.adapter = adapterOf(bgLabels)
        spBgColor.setSelection(bgValues.indexOf(prefs.getString("bg_color", "#0F172A")).coerceAtLeast(0))

        spAccentColor.adapter = adapterOf(accentLabels)
        spAccentColor.setSelection(accentValues.indexOf(prefs.getString("accent_color", "#FFD54F")).coerceAtLeast(0))

        spClockFormat.adapter = adapterOf(clockFormatLabels)
        spClockFormat.setSelection(clockFormatValues.indexOf(prefs.getString("clock_format", "24")).coerceAtLeast(0))
        spClockColor.adapter = adapterOf(clockColorLabels)
        val savedClockColor = prefs.getString("clock_color", "AUTO") ?: "AUTO"
        if (savedClockColor.startsWith("#")) {
            customClockColorHex = savedClockColor
            spClockColor.setSelection(0)
        } else {
            customClockColorHex = null
            spClockColor.setSelection(clockColorValues.indexOf(savedClockColor).coerceAtLeast(0))
        }
        spClockBg.adapter = adapterOf(clockBgLabels)
        val initClockBg = prefs.getString("clock_bg", "NONE") ?: "NONE"
        spClockBg.setSelection(clockBgValues.indexOf(initClockBg).coerceAtLeast(0))
        swClockBg.isChecked = initClockBg == "GLASS"
        spClockColon.adapter = adapterOf(clockColonLabels)
        spClockColon.setSelection(clockColonValues.indexOf(prefs.getString("clock_colon", "BLINK")).coerceAtLeast(0))
        spClockPreset.adapter = adapterOf(presetLabels)

        selectedTextColorHex = prefs.getString("text_color", "AUTO") ?: "AUTO"
        selectedLunarStripColorHex = prefs.getString("lunar_strip_color", "AUTO") ?: "AUTO"
        selectedGlassBorderColorHex = prefs.getString("glass_border_color", "AUTO") ?: "AUTO"
        selectedShadowColorHex = prefs.getString("text_shadow_color", "#B3000000") ?: "#B3000000"
        swTextShadow.isChecked = prefs.getBoolean("text_shadow_enabled", true)
        setupColorPaletteControls()

        spWidgetStyle.adapter = adapterOf(styleLabels)
        spWidgetStyle.setSelection(styleValues.indexOf(prefs.getString("widget_style", "LIQUID")).coerceAtLeast(0))
        spCountdown.adapter = adapterOf(countdownLabels)
        spCountdown.setSelection(countdownValues.indexOf(prefs.getString("countdown_mode", "SOLAR")).coerceAtLeast(0))

        spPowerMode.adapter = adapterOf(powerLabels)
        spPowerMode.setSelection(powerValues.indexOf(prefs.getString("power_mode", "AUTO")).coerceAtLeast(0))

        spQuoteMode.adapter = adapterOf(quoteLabels)
        spQuoteMode.setSelection(quoteValues.indexOf(prefs.getString("quote_mode", "EVENT")).coerceAtLeast(0))

        swEnableEffects.isChecked = prefs.getBoolean("enable_effects", true)
        swGlassShimmer.isChecked = prefs.getBoolean("glass_shimmer", true)
        swShowBattery.isChecked = prefs.getBoolean("show_battery", true)
        spTestEffect.adapter = adapterOf(effectLabels)
        spTestEffect.setSelection(effectValues.indexOf(prefs.getString("test_effect", "AUTO")).coerceAtLeast(0))
        installSafeEffectPicker()

        // ---------------- nguồn thời tiết ----------------
        keyDraft[WeatherSources.OWM] = prefs.getString("owm_key", "") ?: ""
        keyDraft[WeatherSources.WEATHER_API] = prefs.getString("weatherapi_key", "") ?: ""
        spWeatherSource.adapter = adapterOf(WeatherSources.labels)
        val initSource = prefs.getString("weather_source", WeatherSources.OPEN_METEO) ?: WeatherSources.OPEN_METEO
        shownKeySource = initSource
        spWeatherSource.setSelection(WeatherSources.ids.indexOf(initSource).coerceAtLeast(0))
        showKeyFieldFor(initSource)

        val itemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (parent === spClockPreset) {
                    if (position > 0) {
                        applyClockPreset(position)
                        spClockPreset.setSelection(0)
                    }
                    return
                }
                if (parent === spWeatherSource) {
                    flushKeyDraft()
                    val newId = WeatherSources.ids[position]
                    shownKeySource = newId
                    showKeyFieldFor(newId)
                    return
                }
                if (parent === spCitySelect) {
                    if (isUiReady && position != lastCitySpinnerPos) {
                        lastCitySpinnerPos = position
                        customPlaceName = null
                        refreshSelectedPlaceLabel()
                    }
                }
                if (parent === spClockColor && isUiReady) {
                    customClockColorHex = null
                    refreshColorPaletteDots()
                }
                if (parent === spClockBg && ::swClockBg.isInitialized) {
                    val wantGlass = clockBgValues.getOrNull(position) == "GLASS"
                    if (swClockBg.isChecked != wantGlass) {
                        swClockBg.isChecked = wantGlass
                    }
                }
                if (parent === spQuoteMode) refreshInfoTexts()
                if (parent === spFontType) {
                    refreshCustomFontSample()
                    refreshInfoTexts()
                }
                updateLivePreview()
                if (isUiReady && currentTab == 3 && ::llGallery.isInitialized && parent !== spPowerMode) {
                    buildGallery()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        listOf(spCitySelect, spLayoutMode, spFontType, spBgColor, spAccentColor, spTestEffect,
            spClockPreset, spClockFormat, spClockColor, spClockBg, spClockColon, spQuoteMode, spWeatherSource, spPowerMode, spWidgetStyle, spCountdown
        ).forEach {
            it.setPopupBackgroundResource(R.drawable.bg_glass_popup)
            it.onItemSelectedListener = itemSelectedListener
        }
        swEnableEffects.setOnCheckedChangeListener { _, _ ->
            updateLivePreview()
            if (isUiReady && currentTab == 3 && ::llGallery.isInitialized) buildGallery()
        }
        swGlassShimmer.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("glass_shimmer", isChecked).apply()
            updateLivePreview()
            refreshWidgets()
        }
        swShowBattery.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("show_battery", isChecked).apply()
            updateLivePreview()
            refreshWidgets()
        }
        swClockBg.setOnCheckedChangeListener { _, isChecked ->
            val targetVal = if (isChecked) "GLASS" else "NONE"
            val idx = clockBgValues.indexOf(targetVal).coerceAtLeast(0)
            if (spClockBg.selectedItemPosition != idx) {
                spClockBg.setSelection(idx)
            }
            prefs.edit().putString("clock_bg", targetVal).apply()
            updateLivePreview()
            refreshWidgets()
        }
        swSceneAvoid.setOnCheckedChangeListener { _, _ -> updateLivePreview() }
        swClockDate.setOnCheckedChangeListener { _, _ ->
            updateLivePreview()
            if (isUiReady && currentTab == 3 && ::llGallery.isInitialized) buildGallery()
        }
        setupBackgroundTab()

        // ---------------- tab & accordion ----------------
        lunarTabHelper = LunarTabHelper(this, prefs) {
            refreshInfoTexts()
            updateLivePreview()
            if (currentTab == 3 && ::llGallery.isInitialized) buildGallery()
            refreshWidgets()
        }
        lunarTabHelper.bind(findViewById(R.id.sec_lunar))

        expandedCustIndex = prefs.getInt("last_cust_section", 0).coerceIn(-1, accSecIds.size - 1)
        accHdrIds.forEachIndexed { idx, hdrId ->
            val hdr = findViewById<View>(hdrId)
            ColorOsMotion.bindTapGlow(hdr, scaleDown = 0.98f, delayForScroll = true)
            hdr.setOnClickListener {
                if (isUiReady && ::rootMain.isInitialized && !DevicePerfProfile.isLowEnd(this)) {
                    val tr = TransitionSet().apply {
                        ordering = TransitionSet.ORDERING_TOGETHER
                        addTransition(ChangeBounds())
                        addTransition(Fade())
                        duration = ColorOsMotion.ACCORDION_DURATION_MS
                        interpolator = ColorOsMotion.FLUID_INTERPOLATOR
                    }
                    TransitionManager.beginDelayedTransition(rootMain, tr)
                }
                expandedCustIndex = if (expandedCustIndex == idx) -1 else idx
                prefs.edit().putInt("last_cust_section", expandedCustIndex).apply()
                syncAccordion(animate = isUiReady)
                updateLivePreview()
            }
        }
        syncAccordion(animate = false)

        val tabViews = tabIds.map { findViewById<TextView>(it) }
        tabDockController = ColorOsMotion.TabDockController(
            dockContainer = findViewById(R.id.ll_tabs_dock),
            indicator = findViewById(R.id.view_tab_indicator),
            dragGlow = findViewById(R.id.view_tab_drag_glow),
            tabs = tabViews,
            onTabSelected = { idx -> selectTab(idx) }
        )
        tabViews.forEachIndexed { i, tv -> tv.setOnClickListener { selectTab(i) } }
        val initTab = prefs.getInt("last_tab_v2", 1).coerceIn(0, tabIds.size - 1)
        selectTab(initTab)

        // ---------------- nút ----------------
        ColorOsMotion.bindTapGlow(btnPinWidget, scaleDown = 0.96f, delayForScroll = false)
        ColorOsMotion.bindTapGlow(btnApply, scaleDown = 0.96f, delayForScroll = false)
        ColorOsMotion.bindTapGlow(btnPickFont, scaleDown = 0.97f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(btnPickFontFolder, scaleDown = 0.97f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(btnChooseFolderFont, scaleDown = 0.97f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(btnSyncWeather, scaleDown = 0.97f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(btnSearchPlace, scaleDown = 0.96f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(findViewById(R.id.btn_author_menu), scaleDown = 0.92f, delayForScroll = false)
        btnPickFont.setOnClickListener { pickFontLauncher.launch("*/*") }
        btnPickFontFolder.setOnClickListener { pickFontFolderLauncher.launch(null) }
        btnChooseFolderFont.setOnClickListener { openFolderFontPicker() }

        btnSyncWeather.setOnClickListener {
            flushKeyDraft()
            prefs.edit()
                .putString("weather_source", WeatherSources.ids[spWeatherSource.selectedItemPosition])
                .putString("owm_key", keyDraft[WeatherSources.OWM] ?: "")
                .putString("weatherapi_key", keyDraft[WeatherSources.WEATHER_API] ?: "")
                .apply()
            val customName = customPlaceName
            val selectedCity = cityList[spCitySelect.selectedItemPosition]
            if (customName != null) {
                prefs.edit()
                    .putString("location_mode", "MANUAL")
                    .putString("manual_city_name", customName)
                    .putFloat("manual_lat", customPlaceLat)
                    .putFloat("manual_lon", customPlaceLon)
                    .putString("last_city", "🏙️ $customName")
                    .apply()
                triggerWeatherSync(forceLocation = false)
                Toast.makeText(this, "Đang tải thời tiết $customName...", Toast.LENGTH_SHORT).show()
            } else if (spCitySelect.selectedItemPosition == 0) {
                prefs.edit().putString("location_mode", "AUTO").apply()
                val hasLoc = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (!hasLoc) {
                    locationPermLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                } else {
                    triggerWeatherSync(forceLocation = true)
                    Toast.makeText(this, "Đang lấy định vị khu vực của bạn...", Toast.LENGTH_SHORT).show()
                }
            } else {
                prefs.edit()
                    .putString("location_mode", "MANUAL")
                    .putString("manual_city_name", selectedCity.name)
                    .putFloat("manual_lat", selectedCity.lat)
                    .putFloat("manual_lon", selectedCity.lon)
                    .apply()
                triggerWeatherSync(forceLocation = false)
                Toast.makeText(this, "Đang tải thời tiết ${selectedCity.name}...", Toast.LENGTH_SHORT).show()
            }
            tvWeatherStatus.text = "Đang tải dữ liệu..."
            updateLivePreview()
        }

        btnPinWidget.setOnClickListener {
            val t = selectedType
            if (t == null) showPinDialog("Lịch Âm & Thời tiết", "4×3", "Giờ, ngày âm dương, thời tiết, lễ hội, cảnh Tết và hiệu ứng thời tiết.", LiquidWidgetProvider::class.java, null)
            else showPinDialog(t.label, t.sizeText, t.desc, t.providerClass, t)
        }

        btnApply.setOnClickListener { saveAll() }
        findViewById<View>(R.id.btn_author_menu).setOnClickListener {
            showGlassMenuDialog()
        }
        // Nút cập nhật thời tiết ngay trên bản xem trước 1:1 (có hiệu ứng xoay + nhún sáng)
        val previewRefreshBtn = previewRoot.findViewById<View>(R.id.frame_refresh_btn)
        val previewRefreshTv = previewRoot.findViewById<View>(R.id.tv_refresh)
        val onPreviewRefreshClick = View.OnClickListener {
            previewRefreshBtn?.apply {
                animate().cancel()
                scaleX = 0.86f
                scaleY = 0.86f
                animate().scaleX(1f).scaleY(1f).setDuration(220L).setInterpolator(ColorOsMotion.SPRING_INTERPOLATOR).start()
            }
            previewRefreshTv?.apply {
                animate().cancel()
                rotation = 0f
                animate().rotation(360f).setDuration(520L).setInterpolator(ColorOsMotion.FLUID_INTERPOLATOR).start()
            }
            triggerWeatherSync(forceLocation = false)
            Toast.makeText(this, "Đang cập nhật thời tiết...", Toast.LENGTH_SHORT).show()
        }
        previewRefreshBtn?.setOnClickListener(onPreviewRefreshClick)
        previewRefreshTv?.setOnClickListener(onPreviewRefreshClick)

        observeWeatherSync()

        // Ngày lễ từ Google tự cập nhật nền mỗi giờ; mở app mà dữ liệu cũ hơn 6 giờ thì làm mới ngầm không chớp widget
        if (System.currentTimeMillis() - prefs.getLong("gcal_synced_at", 0L) > 6 * 3600_000L) {
            WeatherWorker.enqueue(this, forceLocation = false, showSpinner = false)
        }

        isUiReady = true
        buildBackgroundGallery()
        buildGallery()
        refreshInfoTexts()
        refreshWeatherStatus()
        updateLivePreview()
    }

    override fun onResume() {
        super.onResume()
        if (::tvFontFolderStatus.isInitialized && CustomFontStore.getFolderUri(prefs) != null) {
            Thread {
                val (entries, autoApplied) = CustomFontStore.syncAutoFromFolder(this, prefs, autoApplyFirstIfMissing = true)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    folderFontEntries = entries
                    refreshFolderFontsUi()
                    if (autoApplied != null && ::spFontType.isInitialized) {
                        spFontType.setSelection(fontValues.indexOf("CUSTOM"))
                        refreshCustomFontSample(customNameOverride = autoApplied.displayName)
                        refreshWidgets()
                    }
                }
            }.start()
        }
        if (::tvWeatherStatus.isInitialized) refreshWeatherStatus()
        if (::pbSyncWeatherSpin.isInitialized) applySyncSpinnerUi(WeatherWorker.isSyncing(prefs))
        if (isUiReady && currentTab != 0 && ::previewRoot.isInitialized) updateLivePreview()
    }

    override fun onStart() {
        super.onStart()
        PowerPolicy.isAppForeground = true
        sendBroadcast(Intent(this, LiquidWidgetProvider::class.java).apply {
            action = "com.custom.liquidwidget.FREEZE_ANIMATIONS"
        })
        androidx.core.content.ContextCompat.registerReceiver(
            this, batteryReceiver, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val screenFilter = android.content.IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            this, screenStateReceiver, screenFilter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshBattery()
    }

    override fun onStop() {
        super.onStop()
        previewDebounceRunnable?.let { syncHandler.removeCallbacks(it) }
        previewDebounceRunnable = null
        PowerPolicy.isAppForeground = false
        if (::previewRoot.isInitialized) WidgetPreviewHelper.pausePreviewAnimations(previewRoot)
        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
        try { unregisterReceiver(screenStateReceiver) } catch (_: Exception) {}
        sendBroadcast(Intent(this, LiquidWidgetProvider::class.java).apply {
            action = "com.custom.liquidwidget.UNFREEZE_ANIMATIONS"
        })
    }

    private fun scheduleLivePreview(immediate: Boolean) {
        previewDebounceRunnable?.let { syncHandler.removeCallbacks(it) }
        if (immediate) {
            previewDebounceRunnable = null
            updateLivePreview()
            return
        }
        val r = Runnable {
            previewDebounceRunnable = null
            if (!isFinishing && !isDestroyed) updateLivePreview()
        }
        previewDebounceRunnable = r
        syncHandler.postDelayed(r, DevicePerfProfile.previewDebounceMs(this))
    }

    // ------------------------------------------------------------------ tab & accordion
    private fun syncAccordion(animate: Boolean = false) {
        for (i in accSecIds.indices) {
            val open = i == expandedCustIndex
            findViewById<View>(accSecIds[i]).visibility = if (open) View.VISIBLE else View.GONE
            val arr = findViewById<TextView>(accArrIds[i])
            val targetRot = if (open) 90f else 0f
            arr.text = "▸"
            if (animate) {
                arr.animate()
                    .rotation(targetRot)
                    .setDuration(ColorOsMotion.ACCORDION_DURATION_MS)
                    .setInterpolator(ColorOsMotion.FLUID_INTERPOLATOR)
                    .start()
            } else {
                arr.rotation = targetRot
            }
        }
    }

    private fun updatePinButtonLabel() {
        if (!::btnPinWidget.isInitialized) return
        val t = selectedType
        btnPinWidget.text = if (t == null) {
            "Ghim: Lịch Âm"
        } else {
            val shortName = when (t) {
                WType.SWIPE -> "Vuốt"
                WType.FLIPFC -> "Lật 7 ngày"
                WType.SECONDS -> "Giây"
                WType.ICLOCK -> "ĐH iPhone"
                WType.ICAL -> "Lịch iPhone"
                else -> t.label.substringBefore(" &")
            }
            "Ghim: $shortName"
        }
    }

    private fun selectTab(index: Int) {
        val prevTab = currentTab
        val changed = prevTab != index
        val dir = if (index >= prevTab) 1f else -1f
        currentTab = index
        if (isUiReady && changed && ::rootMain.isInitialized) {
            val tr = TransitionSet().apply {
                ordering = TransitionSet.ORDERING_TOGETHER
                addTransition(ChangeBounds())
                addTransition(Fade())
                duration = ColorOsMotion.TAB_DURATION_MS
                interpolator = ColorOsMotion.FLUID_INTERPOLATOR
            }
            TransitionManager.beginDelayedTransition(rootMain, tr)
        }
        val d = resources.displayMetrics.density
        for (i in tabIds.indices) {
            val selected = i == index
            val sec = findViewById<View>(secIds[i])
            sec.animate().cancel()
            sec.visibility = if (selected) View.VISIBLE else View.GONE
            if (selected && isUiReady && changed) {
                sec.alpha = 0.16f
                sec.translationX = dir * 20f * d
                sec.translationY = 6f * d
                sec.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .translationY(0f)
                    .setDuration(290L)
                    .setInterpolator(ColorOsMotion.FLUID_INTERPOLATOR)
                    .start()
            } else if (selected) {
                sec.alpha = 1f
                sec.translationX = 0f
                sec.translationY = 0f
            }
            val tab = findViewById<TextView>(tabIds[i])
            tab.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            tab.setTextColor(ContextCompat.getColor(this, if (selected) R.color.tab_text_selected else R.color.tab_text))
            if (selected && isUiReady && changed) {
                tab.scaleX = 0.94f
                tab.scaleY = 0.94f
                tab.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(250L)
                    .setInterpolator(ColorOsMotion.SPRING_INTERPOLATOR)
                    .start()
            }
        }
        if (::tabDockController.isInitialized) {
            tabDockController.setActive(index, animate = isUiReady && changed)
        }
        prefs.edit().putInt("last_tab_v2", index).apply()
        val isLunarTab = index == 0
        if (::previewWrapper.isInitialized) {
            previewWrapper.animate().cancel()
            previewWrapper.alpha = 1f
            previewWrapper.visibility = if (isLunarTab) View.GONE else View.VISIBLE
        }
        if (::tvSubtitle.isInitialized) tvSubtitle.visibility = if (isLunarTab) View.GONE else View.VISIBLE
        if (::llBottomActions.isInitialized) llBottomActions.visibility = if (isLunarTab) View.GONE else View.VISIBLE
        if (isUiReady && changed && ::scrollContent.isInitialized) scrollContent.scrollTo(0, 0)
        if (isLunarTab && ::lunarTabHelper.isInitialized) lunarTabHelper.refresh()
        if (!isLunarTab && ::previewRoot.isInitialized && ::spWidgetStyle.isInitialized) {
            updateLivePreview()
            if (isUiReady && index == 2) buildBackgroundGallery()
            if (isUiReady && index == 3 && ::llGallery.isInitialized) buildGallery()
        }
    }

    private fun syncSeekLabels() {
        tvClockSizeVal.text = "${sbClockSize.progress + 24}sp"
        tvTextScaleVal.text = "${sbTextScale.progress + 70}%"
        tvLunarScaleVal.text = "${sbLunarScale.progress + 70}%"
        tvBgAlphaVal.text = "${sbBgAlpha.progress}%"
        tvFrostVal.text = "${sbFrost.progress}%"
        tvSceneSizeVal.text = "${sbSceneSize.progress + 50}%"
        tvSceneShiftVal.text = "${sbSceneShift.progress - 80}dp"
        if (::tvSceneShiftYVal.isInitialized && ::sbSceneShiftY.isInitialized) {
            tvSceneShiftYVal.text = "+${sbSceneShiftY.progress}dp"
        }
        if (::tvColonSizeVal.isInitialized && ::sbColonSize.isInitialized) {
            tvColonSizeVal.text = "${sbColonSize.progress + 50}%"
        }
    }

    private fun applyCustomFontUri(uri: Uri, preferredName: String?) {
        try {
            val (outFile, displayName) = CustomFontStore.importFontFromUri(this, uri, preferredName)
            val tf = Typeface.createFromFile(outFile)
            prefs.edit()
                .putString("font_type", "CUSTOM")
                .putString(CustomFontStore.PREF_FONT_NAME, displayName)
                .apply()
            spFontType.setSelection(fontValues.indexOf("CUSTOM"))
            refreshCustomFontSample(tf, displayName)
            refreshFolderFontsUi()
            refreshInfoTexts()
            updateLivePreview()
            refreshWidgets()
            Toast.makeText(this, "Đã lưu & áp dụng phông chữ: $displayName", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi đọc file phông chữ: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshFolderFontsUi() {
        if (!::tvFontFolderStatus.isInitialized || !::btnChooseFolderFont.isInitialized) return
        val folderUri = CustomFontStore.getFolderUri(prefs)
        val folderName = prefs.getString(CustomFontStore.PREF_FOLDER_NAME, null)?.takeIf { it.isNotBlank() }
            ?: folderUri?.let { CustomFontStore.getFolderDisplayName(this, it) }
        if (folderUri == null) {
            tvFontFolderStatus.text = "Chưa chọn thư mục. Khi chọn thư mục, ứng dụng sẽ tự động quét các file .ttf / .otf trên máy."
            btnChooseFolderFont.visibility = View.GONE
            return
        }
        val count = folderFontEntries.size
        val activeName = prefs.getString(CustomFontStore.PREF_FONT_NAME, "").orEmpty()
        if (count == 0) {
            tvFontFolderStatus.text = "Thư mục \"$folderName\": chưa tìm thấy file .ttf / .otf."
            btnChooseFolderFont.visibility = View.GONE
        } else {
            val activeLabel = if (activeName.isNotBlank()) " · Đang dùng: $activeName" else ""
            tvFontFolderStatus.text = "Thư mục \"$folderName\": tự động nhận $count phông chữ$activeLabel"
            btnChooseFolderFont.text = "Chọn phông chữ trong thư mục ($count)"
            btnChooseFolderFont.visibility = View.VISIBLE
        }
    }

    private fun openFolderFontPicker() {
        if (folderFontEntries.isEmpty()) {
            val (entries, _) = CustomFontStore.syncAutoFromFolder(this, prefs, autoApplyFirstIfMissing = false)
            folderFontEntries = entries
            refreshFolderFontsUi()
        }
        if (folderFontEntries.isEmpty()) {
            Toast.makeText(this, "Chưa có file phông chữ .ttf/.otf trong thư mục đã chọn.", Toast.LENGTH_SHORT).show()
            return
        }
        val activeName = prefs.getString(CustomFontStore.PREF_FONT_NAME, "").orEmpty()
        val selIdx = folderFontEntries.indexOfFirst { it.displayName == activeName }.coerceAtLeast(0)
        EffectPickerSheet.show(
            context = this,
            title = "Chọn phông chữ / thư pháp từ thư mục",
            labels = folderFontEntries.map { it.displayName },
            selectedIndex = selIdx
        ) { pickedIdx ->
            val picked = folderFontEntries.getOrNull(pickedIdx) ?: return@show
            applyCustomFontUri(Uri.parse(picked.uriString), preferredName = picked.displayName)
        }
    }

    private fun refreshCustomFontSample(loadedTf: Typeface? = null, customNameOverride: String? = null) {
        if (!::tvCustomFontSample.isInitialized) return
        val selectedFont = fontValues.getOrNull(spFontType.selectedItemPosition) ?: "DEFAULT"
        if (selectedFont == "CUSTOM") {
            val customFile = CustomFontStore.customFontFile(this)
            if (customFile.exists() && customFile.length() > 100) {
                val tf = loadedTf ?: try { Typeface.createFromFile(customFile) } catch (_: Exception) { null }
                val name = customNameOverride ?: prefs.getString(CustomFontStore.PREF_FONT_NAME, CustomFontStore.CUSTOM_FONT_FILENAME) ?: CustomFontStore.CUSTOM_FONT_FILENAME
                if (tf != null) {
                    tvCustomFontSample.typeface = tf
                    tvCustomFontSample.text = "Đã lưu: $name\n12:45 · Tâm an vạn sự an · Lịch Âm"
                    tvCustomFontSample.visibility = View.VISIBLE
                    return
                }
            }
            tvCustomFontSample.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            tvCustomFontSample.text = "Chưa nạp file phông chữ thư pháp. Chọn 1 file hoặc thư mục .ttf / .otf ở trên."
            tvCustomFontSample.visibility = View.VISIBLE
            return
        }
        val tf = WidgetArtRenderer.loadCustomTypeface(this, selectedFont)
        val label = fontLabels.getOrNull(spFontType.selectedItemPosition) ?: "Mặc định"
        tvCustomFontSample.typeface = tf
        tvCustomFontSample.text = "Xem trước ($label)\n12:45 · Tâm an vạn sự an · Lịch Âm"
        tvCustomFontSample.visibility = View.VISIBLE
    }

    // ------------------------------------------------------------------ mẫu đồng hồ
    private fun applyClockPreset(position: Int) {
        // (cỡ chữ, định dạng, màu, nền, dấu hai chấm, bố cục)
        data class Preset(val size: Int, val format: String, val color: String, val bg: String, val colon: String, val layout: Int)
        val p = when (position) {
            1 -> Preset(46, "24", "AUTO", "NONE", "BLINK", 0)
            2 -> Preset(48, "24", "ACCENT", "GLASS", "BLINK", 0)
            3 -> Preset(54, "24", "GOLD", "NONE", "BLINK", 1)
            else -> Preset(38, "24", "ICE", "NONE", "BLINK", 2)
        }
        sbClockSize.progress = (p.size - 24).coerceIn(0, 36)
        spClockFormat.setSelection(clockFormatValues.indexOf(p.format).coerceAtLeast(0))
        customClockColorHex = null
        spClockColor.setSelection(clockColorValues.indexOf(p.color).coerceAtLeast(0))
        refreshColorPaletteDots()
        spClockBg.setSelection(clockBgValues.indexOf(p.bg).coerceAtLeast(0))
        if (::swClockBg.isInitialized) swClockBg.isChecked = p.bg == "GLASS"
        spClockColon.setSelection(clockColonValues.indexOf(p.colon).coerceAtLeast(0))
        spLayoutMode.setSelection(p.layout)
        syncSeekLabels()
        updateLivePreview()
    }

    private fun updateColorDotView(dot: View, tvVal: TextView, valueHex: String, autoLabel: String, fallbackColor: Int) {
        val d = resources.displayMetrics.density
        val isAuto = valueHex.equals("AUTO", true) || !valueHex.startsWith("#")
        val col = if (isAuto) fallbackColor else WidgetTheme.parseColorSafe(valueHex, fallbackColor)
        dot.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(col)
            setStroke((1.5f * d).toInt(), ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
        }
        tvVal.text = if (isAuto) autoLabel else valueHex.uppercase()
    }

    private fun refreshColorPaletteDots() {
        if (!::vDotTextColor.isInitialized) return
        updateColorDotView(vDotTextColor, tvValTextColor, selectedTextColorHex, "Tự động theo giao diện", android.graphics.Color.WHITE)
        updateColorDotView(vDotLunarStrip, tvValLunarStrip, selectedLunarStripColorHex, "Tự động theo nền kính", android.graphics.Color.argb(140, 226, 232, 240))
        updateColorDotView(vDotGlassBorder, tvValGlassBorder, selectedGlassBorderColorHex, "Tự động ánh kính trắng", android.graphics.Color.WHITE)
        updateColorDotView(vDotShadowColor, tvValShadowColor, selectedShadowColorHex, "#B3000000", android.graphics.Color.argb(179, 0, 0, 0))
        val cHex = customClockColorHex
        if (cHex != null) {
            updateColorDotView(vDotClockColor, tvValClockColor, cHex, cHex, android.graphics.Color.WHITE)
        } else {
            val presetMode = clockColorValues.getOrElse(spClockColor.selectedItemPosition) { "AUTO" }
            val previewCol = when (presetMode) {
                "ACCENT" -> WidgetTheme.parseColorSafe(accentValues[spAccentColor.selectedItemPosition], android.graphics.Color.parseColor("#FFD54F"))
                "GOLD" -> android.graphics.Color.parseColor("#FFD54F")
                "ICE" -> android.graphics.Color.parseColor("#7DD3FC")
                "ROSE" -> android.graphics.Color.parseColor("#FDA4AF")
                "MINT" -> android.graphics.Color.parseColor("#6EE7B7")
                else -> android.graphics.Color.WHITE
            }
            updateColorDotView(vDotClockColor, tvValClockColor, "AUTO", "Theo danh sách: ${clockColorLabels.getOrElse(spClockColor.selectedItemPosition) { "Mặc định" }}", previewCol)
        }
        rowPickShadowColor.alpha = if (swTextShadow.isChecked) 1f else 0.45f
    }

    private fun setupColorPaletteControls() {
        refreshColorPaletteDots()
        ColorOsMotion.bindTapGlow(rowPickTextColor, scaleDown = 0.98f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(rowPickLunarStrip, scaleDown = 0.98f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(rowPickGlassBorder, scaleDown = 0.98f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(rowPickShadowColor, scaleDown = 0.98f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(rowPickClockColor, scaleDown = 0.98f, delayForScroll = true)

        rowPickTextColor.setOnClickListener {
            ColorPaletteDialog.show(this, "Màu chữ lịch & nội dung", selectedTextColorHex, allowAuto = true, allowAlpha = false, defaultFallbackHex = "#FFFFFF") { picked ->
                selectedTextColorHex = picked
                prefs.edit().putString("text_color", picked).apply()
                refreshColorPaletteDots()
                updateLivePreview()
                if (currentTab == 3 && ::llGallery.isInitialized) buildGallery()
                refreshWidgets()
            }
        }
        rowPickLunarStrip.setOnClickListener {
            ColorPaletteDialog.show(this, "Màu dải lịch âm", selectedLunarStripColorHex, allowAuto = true, allowAlpha = false, defaultFallbackHex = "#1E293B") { picked ->
                selectedLunarStripColorHex = picked
                prefs.edit().putString("lunar_strip_color", picked).apply()
                refreshColorPaletteDots()
                updateLivePreview()
                if (currentTab == 3 && ::llGallery.isInitialized) buildGallery()
                refreshWidgets()
            }
        }
        rowPickGlassBorder.setOnClickListener {
            ColorPaletteDialog.show(this, "Màu kính viền nền", selectedGlassBorderColorHex, allowAuto = true, allowAlpha = false, defaultFallbackHex = "#FFFFFF") { picked ->
                selectedGlassBorderColorHex = picked
                prefs.edit().putString("glass_border_color", picked).apply()
                refreshColorPaletteDots()
                updateLivePreview()
                if (currentTab == 3 && ::llGallery.isInitialized) buildGallery()
                refreshWidgets()
            }
        }
        swTextShadow.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("text_shadow_enabled", isChecked).apply()
            refreshColorPaletteDots()
            updateLivePreview()
            refreshWidgets()
        }
        rowPickShadowColor.setOnClickListener {
            ColorPaletteDialog.show(this, "Màu viền & đổ bóng chữ", selectedShadowColorHex, allowAuto = false, allowAlpha = true, defaultFallbackHex = "#B3000000") { picked ->
                selectedShadowColorHex = picked
                if (!swTextShadow.isChecked) swTextShadow.isChecked = true
                prefs.edit().putString("text_shadow_color", picked).putBoolean("text_shadow_enabled", true).apply()
                refreshColorPaletteDots()
                updateLivePreview()
                refreshWidgets()
            }
        }
        rowPickClockColor.setOnClickListener {
            ColorPaletteDialog.show(this, "Màu chữ đồng hồ", customClockColorHex ?: "#FFFFFF", allowAuto = true, allowAlpha = false, defaultFallbackHex = "#FFFFFF") { picked ->
                customClockColorHex = if (picked.equals("AUTO", true)) null else picked
                val valueToSave = customClockColorHex ?: clockColorValues[spClockColor.selectedItemPosition]
                prefs.edit().putString("clock_color", valueToSave).apply()
                refreshColorPaletteDots()
                updateLivePreview()
                if (currentTab == 3 && ::llGallery.isInitialized) buildGallery()
                refreshWidgets()
            }
        }
    }

    // ------------------------------------------------------------------ nguồn thời tiết
    private fun flushKeyDraft() {
        if (WeatherSources.needsKey(shownKeySource)) {
            keyDraft[shownKeySource] = etWeatherKey.text.toString().trim()
        }
    }

    private fun showKeyFieldFor(sourceId: String) {
        val needs = WeatherSources.needsKey(sourceId)
        etWeatherKey.visibility = if (needs) View.VISIBLE else View.GONE
        if (needs) etWeatherKey.setText(keyDraft[sourceId] ?: "")
        tvWeatherKeyHint.text = when (sourceId) {
            WeatherSources.OWM -> "Lấy key miễn phí tại openweathermap.org (mục API keys). Key mới có thể cần khoảng 2 giờ để kích hoạt. Gói miễn phí dự báo 5 ngày."
            WeatherSources.WEATHER_API -> "Lấy key miễn phí tại weatherapi.com. Gói miễn phí dự báo 3 ngày, gói trả phí 7 ngày."
            WeatherSources.MET_NO -> "Dữ liệu của Viện Khí tượng Na Uy (yr.no), miễn phí, không cần key."
            else -> "Miễn phí, không cần key. Nếu nguồn bạn chọn bị lỗi, widget tự dùng Open-Meteo."
        }
    }

    private fun syncThemePills(autoBtn: TextView, lightBtn: TextView, darkBtn: TextView, mode: String) {
        val pairs = listOf(autoBtn to "AUTO", lightBtn to "LIGHT", darkBtn to "DARK")
        for ((btn, value) in pairs) {
            val active = value == mode
            btn.setBackgroundResource(if (active) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            btn.setTextColor(ContextCompat.getColor(this, if (active) R.color.tab_text_selected else R.color.tab_text))
        }
    }

    private fun applyThemeMode(mode: String) {
        val changed = selectedThemeMode != mode
        selectedThemeMode = mode
        syncThemePills(themePillAuto, themePillLight, themePillDark, mode)
        val styleCur = styleValues[spWidgetStyle.selectedItemPosition]
        val editor = prefs.edit().putString("widget_theme", mode)
        // Đồng bộ kiểu widget khi người dùng đổi Sáng/Tối/Tự động
        if (styleCur == "LIGHT" || styleCur == "DARK") {
            editor.putString("widget_style", "LIQUID")
            spWidgetStyle.setSelection(styleValues.indexOf("LIQUID").coerceAtLeast(0))
        }
        editor.apply()
        updateLivePreview()
        if (currentTab == 3 && ::llGallery.isInitialized) buildGallery()
        refreshWidgets()
        if (changed) {
            AppCompatDelegate.setDefaultNightMode(nightModeOf(mode))
        }
    }

    private fun refreshBattery() {
        if (!::tvBatteryInfo.isInitialized) return
        val b = PowerPolicy.batteryInfo(this)
        val state = if (b.charging) "⚡ đang sạc" else "đang dùng pin"
        val temp = if (b.tempC > 0f) String.format(Locale("vi"), "%.1f°C", b.tempC) else "--"
        tvBatteryInfo.text = "🔋 ${if (b.percent >= 0) b.percent else "--"}% · $state · 🌡️ Nhiệt độ pin: $temp" +
            (if (b.voltage > 0f) String.format(Locale("vi"), " · %.2fV", b.voltage) else "")
        if (::tvBatteryWarning.isInitialized) {
            if (b.percent in 0..20 && !b.charging) {
                tvBatteryWarning.visibility = View.VISIBLE
                tvBatteryWarning.text = "⚠️ Cảnh báo: Pin yếu (${b.percent}%). Vui lòng cắm sạc để duy trì hoạt động widget."
            } else {
                tvBatteryWarning.visibility = View.GONE
            }
        }
        val tempDeci = (b.tempC * 10f).toInt()
        val changed = b.percent != lastBatPct || b.charging != lastBatCharging || tempDeci != lastBatTempDeci
        lastBatPct = b.percent
        lastBatCharging = b.charging
        lastBatTempDeci = tempDeci
        if (isUiReady && changed) updateLivePreview()
    }

    private fun showGlassMenuDialog() {
        val dialog = android.app.Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_glass_menu)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            setDimAmount(0.65f)
            setWindowAnimations(R.style.GlassDialogAnim)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply { blurBehindRadius = 56 }
            }
            val dm = resources.displayMetrics
            val maxW = (420 * dm.density).toInt()
            val targetW = minOf((dm.widthPixels * 0.90f).toInt(), maxW)
            setLayout(targetW, android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        val mAuto = dialog.findViewById<TextView>(R.id.menu_theme_auto)
        val mLight = dialog.findViewById<TextView>(R.id.menu_theme_light)
        val mDark = dialog.findViewById<TextView>(R.id.menu_theme_dark)
        if (mAuto != null && mLight != null && mDark != null) {
            syncThemePills(mAuto, mLight, mDark, selectedThemeMode)
            mAuto.setOnClickListener {
                dialog.dismiss()
                applyThemeMode("AUTO")
            }
            mLight.setOnClickListener {
                dialog.dismiss()
                applyThemeMode("LIGHT")
            }
            mDark.setOnClickListener {
                dialog.dismiss()
                applyThemeMode("DARK")
            }
        }
        dialog.findViewById<View>(R.id.menu_btn_close)?.setOnClickListener {
            dialog.dismiss()
        }
        dialog.findViewById<View>(R.id.menu_item_sync)?.setOnClickListener {
            dialog.dismiss()
            triggerWeatherSync()
            Toast.makeText(this, "Đang cập nhật thời tiết...", Toast.LENGTH_SHORT).show()
        }
        dialog.findViewById<View>(R.id.menu_item_autostart)?.setOnClickListener {
            dialog.dismiss()
            openAutoStartSettings()
        }
        dialog.findViewById<View>(R.id.menu_item_battery_opt)?.setOnClickListener {
            dialog.dismiss()
            openBatteryOptimizationSettings()
        }
        dialog.findViewById<View>(R.id.menu_btn_fb)?.setOnClickListener {
            dialog.dismiss()
            openFacebook()
        }
        dialog.show()
    }

    private fun openAutoStartSettings() {
        val candidates = listOf(
            // Xiaomi / Redmi / POCO
            Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
            // OPPO / Realme / OnePlus (ColorOS)
            Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")),
            // Vivo
            Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
            Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")),
            // Huawei / Honor
            Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")),
            Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")),
            // Samsung
            Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity")),
            // Asus / Letv
            Intent().setComponent(ComponentName("com.asus.mobilemanager", "com.asus.mobilemanager.entry.FunctionActivity")),
            Intent().setComponent(ComponentName("com.letv.android.letvsafe", "com.letv.android.letvsafe.AutobootManageActivity"))
        )
        for (intent in candidates) {
            try {
                if (packageManager.resolveActivity(intent, 0) != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    return
                }
            } catch (_: Exception) {}
        }
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            Toast.makeText(this, "Mở Cài đặt ứng dụng → chọn Pin / Tự khởi chạy", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Không mở được cài đặt tự khởi chạy trên thiết bị này", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openBatteryOptimizationSettings() {
        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            Toast.makeText(this, "Chọn Lịch Âm Widget → Không hạn chế", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            } catch (_: Exception) {
                Toast.makeText(this, "Không mở được cài đặt tối ưu hoá pin", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Dự phòng dùng nền kính tùy chỉnh (không dùng ảnh mẫu xanh tĩnh). */
    private fun showGlassFallbackPreview(label: String, wDp: Int, hDp: Int, reason: String?) {
        val d = resources.displayMetrics.density
        previewRoot.visibility = View.GONE
        previewAlt.visibility = View.VISIBLE
        previewAlt.removeAllViews()
        previewWrapper.layoutParams = previewWrapper.layoutParams.apply { height = (hDp * d).toInt() }
        previewAlt.addView(buildGlassFallbackCard(label, wDp, hDp), FrameLayout.LayoutParams((wDp * d).toInt(), (hDp * d).toInt(), android.view.Gravity.CENTER))
        if (reason != null) Toast.makeText(this, "Không dựng được bản xem trước ($reason)", Toast.LENGTH_SHORT).show()
    }

    private fun buildGlassFallbackCard(label: String, wDp: Int, hDp: Int): View {
        val opts = currentOpts()
        val style = WidgetTheme.resolve(this, styleTheme(), "NONE", opts.bgColorHex, styleAlpha(), opts.textColorHex, opts.accentColorHex)
        val bmp = WidgetArtRenderer.drawLiquidGlassBaseBitmap(
            style.bgHex,
            style.bgAlpha,
            (wDp.toFloat() / hDp.coerceAtLeast(1)).coerceIn(0.55f, 4.5f),
            style.isLight,
            if (opts.widgetStyle == "CLEAR") 0 else opts.frost,
            opts.glassBorderColorHex
        )
        return FrameLayout(this).apply {
            addView(ImageView(context).apply {
                setImageBitmap(bmp)
                scaleType = ImageView.ScaleType.FIT_XY
            }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(TextView(context).apply {
                text = label
                textSize = 12f
                gravity = android.view.Gravity.CENTER
                setTextColor(style.mainColor)
                setPadding(16, 8, 16, 8)
            }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
    }

    private fun openFacebook() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("fb://facewebmodal/f?href=https://www.facebook.com/sharita22")))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://fb.com/sharita22")))
            } catch (e2: Exception) {
                Toast.makeText(this, "Không mở được Facebook: fb.com/sharita22", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun refreshWeatherStatus() {
        val used = prefs.getString("weather_source_used", null)
        val at = prefs.getLong("weather_updated_at", 0L)
        val err = prefs.getString("weather_error", "") ?: ""
        tvWeatherStatus.text = if (used == null || at == 0L) {
            "Chưa có dữ liệu. Bấm nút phía trên để cập nhật."
        } else {
            val time = SimpleDateFormat("HH:mm dd/MM", Locale.US).format(Date(at))
            "Nguồn đang dùng: ${WeatherSources.label(used)}\nCập nhật lúc $time" +
                if (err.isNotBlank()) "\n⚠ Nguồn đã chọn bị lỗi ($err) nên tạm dùng Open-Meteo." else ""
        }
    }

    // ------------------------------------------------------------------ thông tin hôm nay + ca dao
    private fun refreshInfoTexts() {
        val cal = Calendar.getInstance()
        val dd = cal.get(Calendar.DAY_OF_MONTH)
        val mm = cal.get(Calendar.MONTH) + 1
        val yy = cal.get(Calendar.YEAR)
        val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
        val moon = MoonPhase.compute()
        val lunar = LunarCalendar.getLunarInfo(dd, mm, yy).third
        val customToday = CustomEventStore.eventsOn(prefs, dd, mm, yy)
        val customNext = CustomEventStore.getNextCustomEvent(prefs, dd, mm, yy, 365)
        val sb = StringBuilder()
        sb.append("📅 $lunar\n🌙 ${moon.name} · ${(moon.illumination * 100).toInt()}% sáng · tuổi trăng ${String.format(Locale.US, "%.1f", moon.ageDays)} ngày")
        if (holiday.name.isNotEmpty()) sb.append("\n🎉 ${holiday.name}")
        if (customToday.isNotEmpty()) {
            for (ev in customToday) {
                sb.append("\n📌 ${ev.title}")
                if (ev.note.isNotBlank()) sb.append("\n   📝 ${ev.note}")
            }
        }
        if (customNext != null) {
            sb.append("\n⏳ Sự kiện của tôi: ${CustomEventStore.countdownTextForCustom(customNext.first, customNext.second)}")
        }
        tvTodayInfo.text = sb.toString()
        val mode = quoteValues[spQuoteMode.selectedItemPosition.coerceAtLeast(0)]
        val q = LunarCalendar.pickQuote(mode, holiday, dd, mm, yy)
        val customDetails = CustomEventStore.formatEventDetails(customToday)
        val selFont = fontValues.getOrNull(spFontType.selectedItemPosition) ?: "DEFAULT"
        tvQuotePreview.typeface = WidgetArtRenderer.loadCustomTypeface(this, selFont)
        tvQuotePreview.text = when {
            customDetails.isNotBlank() -> "📝 $customDetails"
            q.isEmpty() -> "Hôm nay không có ngày lễ hay ghi chú sự kiện."
            mode == "EVENT" -> q
            else -> "“$q”"
        }
    }

    // ------------------------------------------------------------------ lưu & xem trước
    private fun persistCurrentSettingsToPrefs(): String {
        flushKeyDraft()
        val selectedCityIdx = spCitySelect.selectedItemPosition
        val selectedCity = cityList[selectedCityIdx]
        val themeValue = selectedThemeMode
        val editor = prefs.edit()
            .putInt("clock_size", sbClockSize.progress + 24)
            .putInt("text_scale", sbTextScale.progress + 70)
            .putInt("bg_alpha", sbBgAlpha.progress)
            .putInt("frost", sbFrost.progress)
            .putInt("layout_mode", spLayoutMode.selectedItemPosition)
            .putString("font_type", fontValues[spFontType.selectedItemPosition])
            .putString("bg_color", bgValues[spBgColor.selectedItemPosition])
            .putString("text_color", selectedTextColorHex)
            .putString("accent_color", accentValues[spAccentColor.selectedItemPosition])
            .putString("lunar_strip_color", selectedLunarStripColorHex)
            .putString("glass_border_color", selectedGlassBorderColorHex)
            .putBoolean("text_shadow_enabled", if (::swTextShadow.isInitialized) swTextShadow.isChecked else true)
            .putString("text_shadow_color", selectedShadowColorHex)
            .putBoolean("enable_effects", swEnableEffects.isChecked)
            .putString("test_effect", effectValues[spTestEffect.selectedItemPosition])
            .putString("widget_theme", themeValue)
            .putString("clock_format", clockFormatValues[spClockFormat.selectedItemPosition])
            .putString("clock_color", customClockColorHex ?: clockColorValues[spClockColor.selectedItemPosition])
            .putString("clock_bg", clockBgValues[spClockBg.selectedItemPosition])
            .putString("clock_colon", clockColonValues[spClockColon.selectedItemPosition])
            .putInt("colon_size", sbColonSize.progress + 50)
            .putString("quote_mode", quoteValues[spQuoteMode.selectedItemPosition])
            .putString("widget_style", styleValues[spWidgetStyle.selectedItemPosition])
            .putString("countdown_mode", countdownValues[spCountdown.selectedItemPosition])
            .putBoolean("clock_date", swClockDate.isChecked)
            .putInt("lunar_scale", sbLunarScale.progress + 70)
            .putString("power_mode", powerValues[spPowerMode.selectedItemPosition])
            .putBoolean("scene_avoid", swSceneAvoid.isChecked)
            .putInt("scene_size", sbSceneSize.progress + 50)
            .putInt("scene_shift", sbSceneShift.progress - 80)
            .putInt("scene_shift_y", if (::sbSceneShiftY.isInitialized) sbSceneShiftY.progress else prefs.getInt("scene_shift_y", 0))
            .putString("weather_source", WeatherSources.ids[spWeatherSource.selectedItemPosition])
            .putString("owm_key", keyDraft[WeatherSources.OWM] ?: "")
            .putString("weatherapi_key", keyDraft[WeatherSources.WEATHER_API] ?: "")
            .putString("selected_widget_type", selectedType?.key ?: "")
            .putBoolean("glass_shimmer", if (::swGlassShimmer.isInitialized) swGlassShimmer.isChecked else true)
            .putBoolean("show_battery", if (::swShowBattery.isInitialized) swShowBattery.isChecked else true)
            .putInt("custom_bg_dim", if (::sbCustomBgDim.isInitialized) sbCustomBgDim.progress else prefs.getInt("custom_bg_dim", 12))
            .putBoolean("custom_bg_gps_dot", if (::swBgGpsDot.isInitialized) swBgGpsDot.isChecked else prefs.getBoolean("custom_bg_gps_dot", true))
            .putBoolean("custom_bg_hide_weather_fx", if (::swBgHideWeatherFx.isInitialized) swBgHideWeatherFx.isChecked else prefs.getBoolean("custom_bg_hide_weather_fx", false))

        val customName = customPlaceName
        if (customName != null) {
            editor.putString("location_mode", "MANUAL")
                .putString("manual_city_name", customName)
                .putFloat("manual_lat", customPlaceLat)
                .putFloat("manual_lon", customPlaceLon)
                .putString("last_city", "🏙️ $customName")
        } else if (selectedCityIdx == 0) {
            editor.putString("location_mode", "AUTO")
        } else {
            editor.putString("location_mode", "MANUAL")
                .putString("manual_city_name", selectedCity.name)
                .putFloat("manual_lat", selectedCity.lat)
                .putFloat("manual_lon", selectedCity.lon)
                .putString("last_city", "🏙️ ${selectedCity.name}")
        }
        editor.apply()
        return themeValue
    }

    private fun refreshSelectedPlaceLabel() {
        val d = resources.displayMetrics.density
        val customName = customPlaceName
        if (customName != null) {
            tvSelectedPlace.text = "Đang dùng: $customName  (chạm để về GPS)"
            tvSelectedPlace.setTextColor(ContextCompat.getColor(this, R.color.section_title))
            tvSelectedPlace.minimumHeight = (48 * d).toInt()
            tvSelectedPlace.gravity = android.view.Gravity.CENTER_VERTICAL
            tvSelectedPlace.setOnClickListener {
                customPlaceName = null
                lastCitySpinnerPos = 0
                spCitySelect.setSelection(0)
                prefs.edit().putString("location_mode", "AUTO").apply()
                refreshSelectedPlaceLabel()
                triggerWeatherSync(forceLocation = true)
                Toast.makeText(this, "Đã chuyển về định vị GPS tự động.", Toast.LENGTH_SHORT).show()
            }
        } else {
            val pos = spCitySelect.selectedItemPosition
            tvSelectedPlace.text = if (pos <= 0) "Đang dùng: GPS tự động" else "Đang dùng: ${cityList[pos].name}"
            tvSelectedPlace.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            tvSelectedPlace.minimumHeight = 0
            tvSelectedPlace.setOnClickListener(null)
        }
    }

    private fun runPlaceSearch() {
        val query = etPlaceSearch.text.toString().trim()
        if (query.length < 2) {
            tvPlaceSearchStatus.text = "Vui lòng nhập ít nhất 2 ký tự (VD: Củ Chi, Sa Pa, Ea Kar)."
            return
        }
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(etPlaceSearch.windowToken, 0)
        btnSearchPlace.isEnabled = false
        tvPlaceSearchStatus.text = "Đang tìm \"$query\"..."
        llPlaceResults.removeAllViews()
        Thread {
            val results = PlaceSearchHelper.searchVietnam(query)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                btnSearchPlace.isEnabled = true
                llPlaceResults.removeAllViews()
                if (results.isEmpty()) {
                    tvPlaceSearchStatus.text = "Không tìm thấy địa danh phù hợp. Thử thêm tên tỉnh/huyện (VD: Xã Phú An, Bến Cát)."
                    return@runOnUiThread
                }
                tvPlaceSearchStatus.text = "Tìm thấy ${results.size} địa điểm — chạm để chọn:"
                val d = resources.displayMetrics.density
                for (place in results) {
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setBackgroundResource(R.drawable.bg_glass_menu_item)
                        minimumHeight = (48 * d).toInt()
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
                        layoutParams = LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = (6 * d).toInt() }
                        isClickable = true
                        isFocusable = true
                        ColorOsMotion.bindTapGlow(this, scaleDown = 0.98f, delayForScroll = true)
                        addView(TextView(context).apply {
                            text = place.displayName
                            textSize = 13f
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                        })
                        if (place.detail.isNotEmpty() && !place.detail.equals(place.displayName, true)) {
                            addView(TextView(context).apply {
                                text = place.detail
                                textSize = 11f
                                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                            })
                        }
                        setOnClickListener {
                            customPlaceName = place.displayName
                            customPlaceLat = place.lat.toFloat()
                            customPlaceLon = place.lon.toFloat()
                            lastCitySpinnerPos = 0
                            spCitySelect.setSelection(0)
                            prefs.edit()
                                .putString("location_mode", "MANUAL")
                                .putString("manual_city_name", place.displayName)
                                .putFloat("manual_lat", customPlaceLat)
                                .putFloat("manual_lon", customPlaceLon)
                                .putString("last_city", "🏙️ ${place.displayName}")
                                .apply()
                            refreshSelectedPlaceLabel()
                            llPlaceResults.removeAllViews()
                            tvPlaceSearchStatus.text = "Đã chọn: ${place.displayName}. Đang tải thời tiết..."
                            triggerWeatherSync()
                            updateLivePreview()
                            refreshWidgets()
                            Toast.makeText(this@MainActivity, "Đang tải thời tiết ${place.displayName}...", Toast.LENGTH_SHORT).show()
                        }
                    }
                    llPlaceResults.addView(row)
                }
            }
        }.start()
    }

    private fun saveAll() {
        val themeValue = persistCurrentSettingsToPrefs()
        WeatherWorker.enqueue(this, forceLocation = false, showSpinner = false)
        refreshWidgets()
        Toast.makeText(this, "Đã lưu & cập nhật Lịch Âm Widget!", Toast.LENGTH_SHORT).show()
        // đổi sáng/tối cho cả ứng dụng (có thể tự khởi động lại màn hình này)
        AppCompatDelegate.setDefaultNightMode(nightModeOf(themeValue))
    }

    private fun styleKey() = styleValues[spWidgetStyle.selectedItemPosition]

    private fun styleTheme(): String = when (styleKey()) {
        "LIGHT" -> "LIGHT"
        "DARK", "CLEAR" -> "DARK"
        else -> selectedThemeMode
    }

    private fun styleAlpha(): Int = when (styleKey()) {
        "CLEAR" -> 10
        "LIGHT" -> maxOf(sbBgAlpha.progress, 55)
        else -> sbBgAlpha.progress
    }

    private fun currentOpts() = WidgetKit.Opts(
        widgetStyle = styleKey(),
        themeMode = selectedThemeMode,
        bgAlpha = sbBgAlpha.progress,
        frost = sbFrost.progress,
        bgColorHex = bgValues[spBgColor.selectedItemPosition],
        textColorHex = selectedTextColorHex,
        accentColorHex = accentValues[spAccentColor.selectedItemPosition],
        clockFormat = clockFormatValues[spClockFormat.selectedItemPosition],
        clockColor = customClockColorHex ?: clockColorValues[spClockColor.selectedItemPosition],
        clockDate = swClockDate.isChecked,
        lunarScale = sbLunarScale.progress + 70,
        countdownMode = countdownValues[spCountdown.selectedItemPosition],
        quoteMode = quoteValues[spQuoteMode.selectedItemPosition],
        enableEffects = swEnableEffects.isChecked,
        testEffect = effectValues[spTestEffect.selectedItemPosition],
        lunarStripColorHex = selectedLunarStripColorHex,
        glassBorderColorHex = selectedGlassBorderColorHex,
        textShadowEnabled = if (::swTextShadow.isInitialized) swTextShadow.isChecked else true,
        textShadowColorHex = selectedShadowColorHex
    )

    private fun currentPreviewConfig(
        animate: Boolean,
        previewWidthDp: Int,
        previewHeightDp: Int,
        overrideCity: String? = null
    ) = WidgetPreviewConfig(
        clockSize = (sbClockSize.progress + 24).toFloat(),
        textScale = (sbTextScale.progress + 70) / 100f,
        bgAlpha = styleAlpha(),
        bgColorHex = bgValues[spBgColor.selectedItemPosition],
        textColorHex = selectedTextColorHex,
        accentColorHex = accentValues[spAccentColor.selectedItemPosition],
        layoutMode = spLayoutMode.selectedItemPosition,
        fontType = fontValues[spFontType.selectedItemPosition],
        enableEffects = swEnableEffects.isChecked,
        testEffectMode = effectValues[spTestEffect.selectedItemPosition],
        overrideCity = overrideCity,
        widgetTheme = styleTheme(),
        frost = if (styleValues[spWidgetStyle.selectedItemPosition] == "CLEAR") 0 else sbFrost.progress,
        clockFormat = clockFormatValues[spClockFormat.selectedItemPosition],
        clockColor = customClockColorHex ?: clockColorValues[spClockColor.selectedItemPosition],
        clockBg = clockBgValues[spClockBg.selectedItemPosition],
        clockColon = clockColonValues[spClockColon.selectedItemPosition],
        colonSizePct = if (::sbColonSize.isInitialized) sbColonSize.progress + 50 else prefs.getInt("colon_size", 100),
        quoteMode = quoteValues[spQuoteMode.selectedItemPosition],
        animate = animate,
        countdownMode = countdownValues[spCountdown.selectedItemPosition],
        lunarScale = sbLunarScale.progress + 70,
        clockDate = swClockDate.isChecked,
        sceneAvoid = swSceneAvoid.isChecked,
        sceneSize = sbSceneSize.progress + 50,
        sceneShift = sbSceneShift.progress - 80,
        sceneShiftY = if (::sbSceneShiftY.isInitialized) sbSceneShiftY.progress else prefs.getInt("scene_shift_y", 0),
        previewWidthDp = previewWidthDp,
        previewHeightDp = previewHeightDp,
        glassShimmer = if (::swGlassShimmer.isInitialized) swGlassShimmer.isChecked else prefs.getBoolean("glass_shimmer", true),
        showBattery = if (::swShowBattery.isInitialized) swShowBattery.isChecked else prefs.getBoolean("show_battery", true),
        customBgHideWeatherFx = if (::swBgHideWeatherFx.isInitialized) swBgHideWeatherFx.isChecked else prefs.getBoolean("custom_bg_hide_weather_fx", false),
        lunarStripColorHex = selectedLunarStripColorHex,
        glassBorderColorHex = selectedGlassBorderColorHex,
        textShadowEnabled = if (::swTextShadow.isInitialized) swTextShadow.isChecked else true,
        textShadowColorHex = selectedShadowColorHex,
        powerMode = powerValues.getOrElse(spPowerMode.selectedItemPosition) { "AUTO" },
        alwaysAnimateVnMapDot = PowerPolicy.allowedFor(
            this,
            powerValues.getOrElse(spPowerMode.selectedItemPosition) { "AUTO" },
            ignoreForeground = true
        )
    )

    private fun buildLiveMainPreview(wDp: Int, hDp: Int, parent: android.view.ViewGroup): View {
        val root = layoutInflater.inflate(R.layout.widget_liquid, parent, false)
        WidgetPreviewHelper.renderPreview(this, root, currentPreviewConfig(animate = false, previewWidthDp = wDp, previewHeightDp = hDp))
        return root
    }

    /** Bản xem trước đầy đủ 100% khung cho widget vuốt/chuyển: hiển thị trọn vẹn trang Lật số hoặc Lịch tháng, bấm nút ⇅ để lật mượt. */
    private fun buildLiveSwipePreview(wDp: Int, hDp: Int, opts: WidgetKit.Opts): View {
        val d = resources.displayMetrics.density
        val root = FrameLayout(this).apply {
            clipChildren = true
            clipToPadding = true
        }
        val activeType = if (swipePreviewPage == 1) WType.MONTH else WType.FLIP
        val pageView = WidgetKit.build(
            context = this,
            type = activeType,
            widthDp = wDp,
            heightDp = hDp,
            o = opts,
            isSwipe = true
        ).apply(applicationContext, root)
        root.addView(
            pageView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        pageView.findViewById<View>(R.id.btn_swipe_toggle)?.setOnClickListener {
            swipePreviewPage = if (swipePreviewPage == 1) 0 else 1
            if (selectedType == WType.SWIPE) {
                renderAltPreview(WType.SWIPE)
                previewAlt.translationY = if (swipePreviewPage == 1) 18f * d else -18f * d
                previewAlt.alpha = 0.72f
                previewAlt.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(220L)
                    .setInterpolator(ColorOsMotion.FLUID_INTERPOLATOR)
                    .start()
            }
        }
        return root
    }

    /** Tỉ lệ khung hình thật của từng loại widget (width / height) để xem trước & ghim luôn đúng cỡ, không méo hay mất khung. */
    private fun previewAspectRatio(type: WType?): Float = when (type) {
        null -> 1.15f              // Lịch Âm & Thời tiết 4×3 (đủ chiều cao hiển thị toàn bộ không bị cắt)
        WType.SWIPE -> 1.24f       // Widget vuốt/chuyển full khung 4×3
        WType.BAR -> 4.00f         // 4×1 thanh ngang
        WType.DUAL -> 2.00f        // 4×2
        WType.SECONDS -> 2.00f     // 4×2
        WType.STATS -> 2.00f       // 4×2
        WType.FLIP -> 1.32f        // 4×3 lật số
        WType.MONTH -> 1.05f       // 4×4 lịch tháng
        WType.FLIPFC -> 1.10f      // 4×4 lật số + 7 ngày
        WType.LUNAR -> 1.00f       // 2×2 vuông
        WType.ICLOCK -> 1.00f      // 2×2 vuông
        WType.ICAL -> 1.00f        // 2×2 vuông
    }

    private fun previewSizeFor(type: WType?, maxWdp: Int, maxHdp: Int): Pair<Int, Int> {
        val safeMaxW = maxWdp.coerceAtLeast(160)
        val safeMaxH = maxHdp.coerceAtLeast(72)
        val ratio = previewAspectRatio(type)
        var w = if (type != null && type.cols == 2) {
            minOf(safeMaxW, 196)
        } else {
            safeMaxW
        }
        var h = (w / ratio).toInt()
        if (h > safeMaxH) {
            h = safeMaxH
            w = (h * ratio).toInt()
        }
        return w.coerceAtLeast(110) to h.coerceAtLeast(68)
    }

    private fun maxTopPreviewHeightDp(type: WType?): Int {
        val d = resources.displayMetrics.density
        val screenHdp = (resources.displayMetrics.heightPixels / d).toInt().coerceAtLeast(600)
        val cap = (screenHdp * 0.44f).toInt().coerceIn(260, 380)
        return if (type == null) cap else minOf(cap, 340)
    }

    private fun populateClockTextsForSnapshot(view: View) {
        val now = Date()
        fun walk(v: View) {
            if (v is android.widget.TextClock) {
                val pattern = (v.format24Hour ?: v.format12Hour ?: "HH:mm").toString()
                val formatted = try {
                    SimpleDateFormat(pattern, Locale.US).format(now)
                } catch (_: Exception) {
                    SimpleDateFormat("HH:mm", Locale.US).format(now)
                }
                v.text = formatted
            } else if (v is ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(view)
    }

    private fun animatePreviewWrapperHeight(targetHpx: Int) {
        val curH = previewWrapper.layoutParams.height
        if (curH == targetHpx || kotlin.math.abs(curH - targetHpx) <= 2) return
        previewHeightAnimator?.cancel()
        if (!isUiReady || curH <= 0) {
            previewWrapper.layoutParams = previewWrapper.layoutParams.also { it.height = targetHpx }
            previewWrapper.requestLayout()
            return
        }
        previewHeightAnimator = android.animation.ValueAnimator.ofInt(curH, targetHpx).apply {
            duration = 210L
            interpolator = ColorOsMotion.FLUID_INTERPOLATOR
            addUpdateListener { anim ->
                val v = anim.animatedValue as Int
                if (previewWrapper.layoutParams.height != v) {
                    previewWrapper.layoutParams = previewWrapper.layoutParams.also { it.height = v }
                    previewWrapper.requestLayout()
                }
            }
            start()
        }
    }

    /** Xem trước một kiểu widget khác (dùng đúng RemoteViews như widget thật, giữ đúng tỉ lệ khung lưới). */
    private fun renderAltPreview(t: WType) {
        val d = resources.displayMetrics.density
        val maxWdp = previewWidthDp()
        val (wDp, hDp) = previewSizeFor(t, maxWdp, maxTopPreviewHeightDp(t))
        val targetHpx = (hDp * d).toInt().coerceAtLeast((92 * d).toInt())
        val typeChanged = lastRenderedAltType != t || previewAlt.visibility != View.VISIBLE
        lastRenderedAltType = t
        previewRoot.animate().cancel()
        previewRoot.visibility = View.GONE
        previewAlt.animate().cancel()
        previewAlt.visibility = View.VISIBLE
        animatePreviewWrapperHeight(targetHpx)
        previewAlt.removeAllViews()
        try {
            val v = if (t == WType.SWIPE) {
                buildLiveSwipePreview(wDp, hDp, currentOpts())
            } else {
                WidgetKit.build(this, t, wDp, hDp, currentOpts()).apply(applicationContext, previewAlt)
            }
            previewAlt.addView(v, FrameLayout.LayoutParams((wDp * d).toInt(), (hDp * d).toInt(), android.view.Gravity.CENTER))
            if (isUiReady && typeChanged) {
                previewAlt.alpha = 0.88f
                previewAlt.animate().alpha(1f).setDuration(180L).setInterpolator(ColorOsMotion.FLUID_INTERPOLATOR).start()
            } else {
                previewAlt.alpha = 1f
            }
            if (previewWrapper.width == 0 && !didPostInitialPreview) {
                didPostInitialPreview = true
                previewWrapper.post {
                    didPostInitialPreview = false
                    if (!isFinishing && !isDestroyed && selectedType == t) renderAltPreview(t)
                }
            }
        } catch (e: Throwable) {
            android.util.Log.e("WidgetPreview", "renderAltPreview failed for ${t.key}", e)
            showGlassFallbackPreview(t.label, wDp, hDp, e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
        }
    }

    private fun showPinDialog(name: String, size: String, desc: String, cls: Class<*>, type: WType? = null) {
        val d = resources.displayMetrics.density
        val dialogMaxWdp = ((resources.displayMetrics.widthPixels / d) - 72f).toInt().coerceIn(220, 340)
        val (wDp, hDp) = previewSizeFor(type, minOf(previewWidthDp(), dialogMaxWdp), 268)
        val container = FrameLayout(this).apply {
            setPadding((16 * d).toInt(), (10 * d).toInt(), (16 * d).toInt(), (4 * d).toInt())
        }
        val previewView: View = try {
            val v = when (type) {
                null -> buildLiveMainPreview(wDp, hDp, container)
                WType.SWIPE -> buildLiveSwipePreview(wDp, hDp, currentOpts())
                else -> WidgetKit.build(this, type, wDp, hDp, currentOpts()).apply(applicationContext, container)
            }
            container.addView(v, FrameLayout.LayoutParams((wDp * d).toInt(), (hDp * d).toInt(), android.view.Gravity.CENTER))
            container
        } catch (e: Throwable) {
            android.util.Log.e("WidgetPreview", "showPinDialog preview failed for ${type?.key ?: "main"}", e)
            container.addView(buildGlassFallbackCard("$name ($size)", wDp, hDp), FrameLayout.LayoutParams((wDp * d).toInt(), (hDp * d).toInt(), android.view.Gravity.CENTER))
            container
        }
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Ghim: $name ($size)")
            .setMessage(desc)
            .setView(previewView)
            .setPositiveButton("Ghim vào màn hình") { _, _ -> requestPin(cls, type) }
            .setNegativeButton("Đóng", null)
            .create()
        dialog.window?.apply {
            setBackgroundDrawableResource(R.drawable.bg_glass_menu_sheet)
            setDimAmount(0.65f)
            setWindowAnimations(R.style.GlassDialogAnim)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply { blurBehindRadius = 56 }
            }
        }
        dialog.show()
    }

    private fun buildPinPreviewRemoteViews(type: WType?): android.widget.RemoteViews? {
        return try {
            if (type != null) {
                val (wDp, hDp) = previewSizeFor(type, 300, 260)
                val targetType = if (type == WType.SWIPE) {
                    if (swipePreviewPage == 1) WType.MONTH else WType.FLIP
                } else type
                return WidgetKit.build(
                    context = this,
                    type = targetType,
                    widthDp = wDp,
                    heightDp = hDp,
                    o = currentOpts(),
                    compactPreview = true,
                    isSwipe = type == WType.SWIPE
                )
            }
            val d = resources.displayMetrics.density
            val (wDp, hDp) = previewSizeFor(type, 300, 260)
            val host = FrameLayout(this)
            val view: View = buildLiveMainPreview(wDp, hDp, host)
            val rawW = (wDp * d).toInt().coerceAtLeast(1)
            val rawH = (hDp * d).toInt().coerceAtLeast(1)
            view.measure(
                View.MeasureSpec.makeMeasureSpec(rawW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(rawH, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, rawW, rawH)
            populateClockTextsForSnapshot(view)

            // Giới hạn dưới ngưỡng Binder IPC (~300 KB ARGB_8888) để hệ thống luôn chấp nhận bản xem trước trực tiếp
            val maxPixels = 75_000f
            val scale = sqrt(maxPixels / (rawW.toFloat() * rawH.toFloat())).coerceAtMost(1f)
            val outW = (rawW * scale).toInt().coerceAtLeast(1)
            val outH = (rawH * scale).toInt().coerceAtLeast(1)
            val bmp = android.graphics.Bitmap.createBitmap(outW, outH, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.scale(scale, scale)
            view.draw(canvas)

            android.widget.RemoteViews(packageName, R.layout.widget_pin_preview).apply {
                setImageViewBitmap(R.id.iv_pin_preview, bmp)
            }
        } catch (e: Throwable) {
            android.util.Log.e("WidgetPin", "buildPinPreviewRemoteViews failed for ${type?.key ?: "main"}", e)
            null
        }
    }

    private fun requestPin(cls: Class<*>, type: WType? = selectedType) {
        selectedType = type
        updatePinButtonLabel()
        persistCurrentSettingsToPrefs()
        WidgetUpdater.updateAll(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(AppWidgetManager::class.java)
            if (mgr.isRequestPinAppWidgetSupported) {
                val extras = buildPinPreviewRemoteViews(type)?.let { previewRv ->
                    Bundle().apply {
                        putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewRv)
                    }
                }
                mgr.requestPinAppWidget(ComponentName(this, cls), extras, null)
            } else {
                Toast.makeText(this, "Launcher không hỗ trợ ghim tự động, hãy thêm widget từ màn hình chính.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildGalleryThumbnail(type: WType?, label: String, thumbWdp: Int): View {
        val cacheKey = "${type?.key ?: "main"}_${styleKey()}_${selectedThemeMode}_${spBgColor.selectedItemPosition}_${spAccentColor.selectedItemPosition}_${spFontType.selectedItemPosition}_${sbBgAlpha.progress / 10}_${sbFrost.progress / 10}"
        val d = resources.displayMetrics.density
        val thumbWpx = (thumbWdp * d).toInt()
        val (fullWdp, fullHdp) = previewSizeFor(type, 320, 276)
        val (_, targetHdpRaw) = previewSizeFor(type, thumbWdp, 118)
        val targetHdp = targetHdpRaw.coerceIn(38, 118)
        val thumbHpx = (targetHdp * d).toInt()

        fun wrapThumbBitmap(bmp: android.graphics.Bitmap): FrameLayout =
            FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(thumbWpx, thumbHpx)
                addView(
                    ImageView(this@MainActivity).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageBitmap(bmp)
                        contentDescription = label
                    }
                )
            }

        val cachedBmp = thumbnailCache[cacheKey]
        if (cachedBmp != null && !cachedBmp.isRecycled) {
            return wrapThumbBitmap(cachedBmp)
        }

        val opts = currentOpts()
        val host = FrameLayout(this)
        try {
            val child: View = when (type) {
                null -> buildLiveMainPreview(fullWdp, fullHdp, host)
                WType.SWIPE -> buildLiveSwipePreview(fullWdp, fullHdp, opts)
                else -> WidgetKit.build(this, type, fullWdp, fullHdp, opts).apply(applicationContext, host)
            }
            val rawW = (fullWdp * d).toInt().coerceAtLeast(1)
            val rawH = (fullHdp * d).toInt().coerceAtLeast(1)
            child.measure(
                View.MeasureSpec.makeMeasureSpec(rawW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(rawH, View.MeasureSpec.EXACTLY)
            )
            child.layout(0, 0, rawW, rawH)
            populateClockTextsForSnapshot(child)

            val scale = minOf(thumbWpx.toFloat() / rawW, thumbHpx.toFloat() / rawH)
            val outW = (rawW * scale).toInt().coerceAtLeast(1)
            val outH = (rawH * scale).toInt().coerceAtLeast(1)
            val bmp = android.graphics.Bitmap.createBitmap(outW, outH, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.scale(scale, scale)
            child.draw(canvas)

            thumbnailCache[cacheKey] = bmp
            return wrapThumbBitmap(bmp)
        } catch (e: Throwable) {
            android.util.Log.e("WidgetPreview", "buildGalleryThumbnail failed for ${type?.key ?: "main"}", e)
            return buildGlassFallbackCard(label, thumbWdp, targetHdp).apply {
                layoutParams = LinearLayout.LayoutParams(thumbWpx, thumbHpx)
            }
        }
    }

    private fun buildGallery() {
        llGallery.removeAllViews()
        val d = resources.displayMetrics.density
        val entries = ArrayList<Triple<WType?, Triple<String, String, String>, Class<*>>>()
        entries.add(Triple(null, Triple("Lịch Âm & Thời tiết", "4×3", "Giờ, ngày âm dương, thời tiết, lễ hội, cảnh Tết và hiệu ứng thời tiết"),
            LiquidWidgetProvider::class.java))
        for (t in WType.values()) entries.add(Triple(t, Triple(t.label, t.sizeText, t.desc), t.providerClass))
        for ((type, info, providerCls) in entries) {
            val card = LinearLayout(this).apply {
                tag = type?.key ?: ""
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding((10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                    .apply { bottomMargin = (10 * d).toInt() }
            }
            val thumb = buildGalleryThumbnail(type, info.first, 132)
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = (10 * d).toInt(); marginEnd = (6 * d).toInt() }
            }
            val titleTv = TextView(this).apply {
                tag = info.first
                text = info.first
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            col.addView(titleTv)
            col.addView(TextView(this).apply {
                text = "${info.second} · ${info.third}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.text_tertiary))
            })
            val plus = Button(this).apply {
                text = "+"
                textSize = 20f
                setTextColor(android.graphics.Color.WHITE)
                setBackgroundResource(R.drawable.bg_btn_primary)
                layoutParams = LinearLayout.LayoutParams((48 * d).toInt(), (48 * d).toInt())
                ColorOsMotion.bindTapGlow(this, scaleDown = 0.92f, delayForScroll = true)
                setOnClickListener {
                    selectedType = type
                    prefs.edit().putString("selected_widget_type", type?.key ?: "").apply()
                    updatePinButtonLabel()
                    updateLivePreview()
                    syncGallerySelection()
                    showPinDialog(info.first, info.second, info.third, providerCls, type)
                }
            }
            card.addView(thumb); card.addView(col); card.addView(plus)
            ColorOsMotion.bindTapGlow(card, scaleDown = 0.98f, delayForScroll = true)
            card.setOnClickListener {
                selectedType = type
                prefs.edit().putString("selected_widget_type", type?.key ?: "").apply()
                updatePinButtonLabel()
                updateLivePreview()
                syncGallerySelection()
                Toast.makeText(this, "Đang xem mẫu: ${info.first}", Toast.LENGTH_SHORT).show()
            }
            llGallery.addView(card)
        }
        syncGallerySelection()
    }

    private fun syncGallerySelection() {
        if (!::llGallery.isInitialized) return
        val curKey = selectedType?.key ?: ""
        for (i in 0 until llGallery.childCount) {
            val card = llGallery.getChildAt(i) as? LinearLayout ?: continue
            val isCurrent = (card.tag as? String ?: "") == curKey
            card.setBackgroundResource(if (isCurrent) R.drawable.bg_glass_card else R.drawable.bg_gallery_item_normal)
            val col = card.getChildAt(1) as? LinearLayout ?: continue
            val titleTv = col.getChildAt(0) as? TextView ?: continue
            val baseLabel = titleTv.tag as? String ?: titleTv.text.toString().removeSuffix(" ✓")
            titleTv.text = if (isCurrent) "$baseLabel ✓" else baseLabel
            titleTv.setTextColor(ContextCompat.getColor(this, if (isCurrent) R.color.section_title else R.color.text_primary))
        }
    }

    private fun updateLivePreview() {
        val t = selectedType
        if (t != null) {
            renderAltPreview(t)
            return
        }
        lastRenderedAltType = null
        val d = resources.displayMetrics.density
        val wDp = previewWidthDp()
        val (_, hDp) = previewSizeFor(null, wDp, maxTopPreviewHeightDp(null))
        val targetHpx = (hDp.coerceAtLeast(308) * d).toInt()
        previewAlt.animate().cancel()
        previewAlt.visibility = View.GONE
        previewRoot.visibility = View.VISIBLE
        animatePreviewWrapperHeight(targetHpx)
        val cityIdx = spCitySelect.selectedItemPosition
        val overrideCity = if (cityIdx == 0) null else "🏙️ ${cityList[cityIdx].name}"

        val cfg = currentPreviewConfig(
            // Xem trước chỉ chạy hiệu ứng khi mở mục Hiệu ứng trong tab Tùy chỉnh (đỡ tốn pin); vẫn cho xem thử khi app mở
            animate = currentTab == 1 && expandedCustIndex == 3 && PowerPolicy.allowedFor(this, powerValues[spPowerMode.selectedItemPosition], ignoreForeground = true),
            previewWidthDp = wDp,
            previewHeightDp = hDp,
            overrideCity = overrideCity
        )
        try {
            WidgetPreviewHelper.renderPreview(this, previewRoot, cfg)
        } catch (e: Throwable) {
            android.util.Log.e("WidgetPreview", "updateLivePreview failed", e)
            showGlassFallbackPreview("Lịch Âm & Thời tiết", wDp, hDp, e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
        }
    }

    private fun previewWidthDp(): Int {
        val d = resources.displayMetrics.density
        val w = if (previewWrapper.width > 0) previewWrapper.width / d
        else if (previewRoot.width > 0) previewRoot.width / d
        else resources.displayMetrics.widthPixels / d - 28f
        return w.toInt().coerceAtLeast(220)
    }

    private fun applySyncSpinnerUi(syncing: Boolean) {
        if (!::pbSyncWeatherSpin.isInitialized || !::btnSyncWeather.isInitialized) return
        pbSyncWeatherSpin.visibility = if (syncing) View.VISIBLE else View.GONE
        btnSyncWeather.text = if (syncing) {
            "Đang cập nhật thời tiết..."
        } else {
            "Lấy định vị GPS / Cập nhật thời tiết ngay"
        }
        if (syncing) {
            btnSyncWeather.animate().cancel()
            btnSyncWeather.scaleX = 0.965f
            btnSyncWeather.scaleY = 0.965f
            btnSyncWeather.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240L)
                .setInterpolator(ColorOsMotion.SPRING_INTERPOLATOR)
                .start()
        }
        if (::previewRoot.isInitialized) {
            previewRoot.findViewById<View>(R.id.frame_refresh_btn)?.setBackgroundResource(
                if (syncing) R.drawable.bg_refresh_pill_active else R.drawable.bg_glass_pill
            )
        }
    }

    private fun observeWeatherSync() {
        wasWeatherSyncingUi = WeatherWorker.isSyncing(prefs)
        applySyncSpinnerUi(wasWeatherSyncingUi)
        WorkManager.getInstance(this)
            .getWorkInfosForUniqueWorkLiveData(WeatherWorker.UNIQUE_NAME)
            .observe(this) { infos ->
                val active = infos.any { it.state == WorkInfo.State.RUNNING } || WeatherWorker.isSyncing(prefs)
                if (active == wasWeatherSyncingUi) return@observe
                wasWeatherSyncingUi = active
                applySyncSpinnerUi(active)
                if (active) {
                    tvWeatherStatus.text = "Đang tải dữ liệu..."
                    if (isUiReady) updateLivePreview()
                } else {
                    syncTimeoutRunnable?.let { syncHandler.removeCallbacks(it) }
                    refreshWeatherStatus()
                    if (isUiReady) {
                        updateLivePreview()
                    }
                }
            }
    }

    private fun triggerWeatherSync(forceLocation: Boolean = false) {
        wasWeatherSyncingUi = true
        applySyncSpinnerUi(true)
        WeatherWorker.enqueue(this, forceLocation = forceLocation, showSpinner = true)
        updateLivePreview()
        syncTimeoutRunnable?.let { syncHandler.removeCallbacks(it) }
        syncTimeoutRunnable = Runnable {
            if (wasWeatherSyncingUi && !WeatherWorker.isSyncing(prefs)) {
                wasWeatherSyncingUi = false
                applySyncSpinnerUi(false)
                refreshWeatherStatus()
                updateLivePreview()
            }
        }.also { syncHandler.postDelayed(it, 12_500L) }
    }

    private fun refreshWidgets() {
        val intent = Intent(this, LiquidWidgetProvider::class.java).apply {
            action = "com.custom.liquidwidget.PLAY_EFFECT"
        }
        sendBroadcast(intent)
        WidgetUpdater.updateAll(this)
    }

    /** Chặn popup Spinner mặc định trên toàn bộ ô chọn trong ScrollView để vuốt cuộn không bao giờ mở nhầm menu. */
    private fun installSafeEffectPicker() {
        ColorOsMotion.installSafePicker(spCitySelect, "Chọn tỉnh / thành phố")
        ColorOsMotion.installSafePicker(spLayoutMode, "Chọn bố cục đồng hồ")
        ColorOsMotion.installSafePicker(spFontType, "Chọn kiểu phông chữ")
        ColorOsMotion.installSafePicker(spBgColor, "Chọn tông màu nền kính")
        ColorOsMotion.installSafePicker(spAccentColor, "Chọn màu nhấn Âm lịch & Hôm nay")
        ColorOsMotion.installSafePicker(spClockPreset, "Chọn mẫu đồng hồ nhanh")
        ColorOsMotion.installSafePicker(spClockFormat, "Chọn định dạng giờ")
        ColorOsMotion.installSafePicker(spClockColor, "Chọn màu chữ đồng hồ")
        ColorOsMotion.installSafePicker(spClockBg, "Chọn nền đồng hồ")
        ColorOsMotion.installSafePicker(spClockColon, "Chọn kiểu dấu hai chấm")
        ColorOsMotion.installSafePicker(spQuoteMode, "Chọn chế độ câu ca dao / lời hay")
        ColorOsMotion.installSafePicker(spWeatherSource, "Chọn nguồn dữ liệu thời tiết")
        ColorOsMotion.installSafePicker(spPowerMode, "Chọn chế độ tiết kiệm pin")
        ColorOsMotion.installSafePicker(spWidgetStyle, "Chọn kiểu widget")
        ColorOsMotion.installSafePicker(spCountdown, "Chọn chế độ đếm ngược")
        ColorOsMotion.installSafePicker(spTestEffect, "Chọn hiệu ứng lễ & thời tiết") { pickedIdx ->
            spTestEffect.setSelection(pickedIdx)
            prefs.edit().putString("test_effect", effectValues[pickedIdx]).apply()
            updateLivePreview()
            if (currentTab == 3 && ::llGallery.isInitialized) buildGallery()
            refreshWidgets()
        }
    }

    private fun setupBackgroundTab() {
        val dimPct = prefs.getInt("custom_bg_dim", 12).coerceIn(0, 80)
        sbCustomBgDim.progress = dimPct
        tvCustomBgDimVal.text = "${dimPct}%"
        swBgGpsDot.isChecked = prefs.getBoolean("custom_bg_gps_dot", true)
        swBgHideWeatherFx.isChecked = prefs.getBoolean("custom_bg_hide_weather_fx", false)

        sbCustomBgDim.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                tvCustomBgDimVal.text = "${progress}%"
                if (fromUser) {
                    prefs.edit().putInt("custom_bg_dim", progress).apply()
                    updateLivePreview()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {
                refreshWidgets()
            }
        })

        swBgGpsDot.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("custom_bg_gps_dot", isChecked).apply()
            bgThumbCache.remove("VN_MAP_NIGHT")
            bgThumbCache.remove("VN_MAP_DAY")
            if (currentTab == 2) buildBackgroundGallery()
            updateLivePreview()
            refreshWidgets()
        }

        swBgHideWeatherFx.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("custom_bg_hide_weather_fx", isChecked).apply()
            updateLivePreview()
            refreshWidgets()
        }

        btnPickCustomBg.setOnClickListener {
            pickBgLauncher.launch(
                androidx.activity.result.PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        btnResetCustomBg.setOnClickListener {
            prefs.edit().putString("custom_bg_mode", BackgroundPresets.MODE_DEFAULT).apply()
            refreshBgStatus()
            buildBackgroundGallery()
            updateLivePreview()
            refreshWidgets()
            Toast.makeText(this, "Đã chuyển về nền Kính lỏng mặc định", Toast.LENGTH_SHORT).show()
        }

        refreshBgStatus()
    }

    private fun refreshBgStatus() {
        if (!::tvCustomBgStatus.isInitialized) return
        val mode = prefs.getString("custom_bg_mode", BackgroundPresets.MODE_DEFAULT) ?: BackgroundPresets.MODE_DEFAULT
        val presetId = prefs.getString("custom_bg_preset", "VN_MAP_NIGHT") ?: "VN_MAP_NIGHT"
        val label = when (mode) {
            BackgroundPresets.MODE_GALLERY -> "Ảnh riêng từ thiết bị"
            BackgroundPresets.MODE_PRESET -> BackgroundPresets.PRESETS.firstOrNull { it.id == presetId }?.title ?: "Mẫu có sẵn"
            else -> "Kính lỏng mặc định"
        }
        tvCustomBgStatus.text = "Đang dùng: $label"
    }

    private fun buildBackgroundGallery() {
        if (!::llBgPresets.isInitialized) return
        llBgPresets.removeAllViews()
        refreshBgStatus()

        val activeMode = prefs.getString("custom_bg_mode", BackgroundPresets.MODE_DEFAULT) ?: BackgroundPresets.MODE_DEFAULT
        val activePreset = prefs.getString("custom_bg_preset", "VN_MAP_NIGHT") ?: "VN_MAP_NIGHT"
        val d = resources.displayMetrics.density
        val presets = BackgroundPresets.PRESETS
        val gap = (8 * d).toInt()
        val thumbH = (96 * d).toInt()

        var i = 0
        while (i < presets.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = gap }
            }
            for (col in 0..1) {
                val idx = i + col
                if (idx >= presets.size) {
                    row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply {
                        if (col == 0) marginEnd = gap / 2 else marginStart = gap / 2
                    })
                    continue
                }
                val p = presets[idx]
                val isSelected = if (p.id == BackgroundPresets.MODE_DEFAULT) {
                    activeMode == BackgroundPresets.MODE_DEFAULT
                } else {
                    activeMode == BackgroundPresets.MODE_PRESET && activePreset == p.id
                }
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundResource(if (isSelected) R.drawable.bg_tab_selected else R.drawable.bg_glass_menu_item)
                    setPadding((6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt(), (8 * d).toInt())
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (col == 0) marginEnd = gap / 2 else marginStart = gap / 2
                    }
                    ColorOsMotion.bindTapGlow(this, scaleDown = 0.97f, delayForScroll = true)

                    val iv = ImageView(context).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        contentDescription = p.title
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, thumbH)
                        clipToOutline = true
                        setBackgroundResource(R.drawable.bg_glass_clip_mask)
                    }
                    val cached = bgThumbCache[p.id]
                    if (cached != null && !cached.isRecycled) {
                        iv.setImageBitmap(cached)
                    } else {
                        Thread {
                            val bmp = BackgroundPresets.renderThumbnail(this@MainActivity, prefs, p)
                            runOnUiThread {
                                if (!isFinishing && !isDestroyed) {
                                    bgThumbCache[p.id] = bmp
                                    iv.setImageBitmap(bmp)
                                }
                            }
                        }.start()
                    }
                    addView(iv)

                    addView(TextView(context).apply {
                        text = if (isSelected) "✓ ${p.title}" else p.title
                        textSize = 11.5f
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(ContextCompat.getColor(context, if (isSelected) R.color.section_title else R.color.text_primary))
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setPadding((2 * d).toInt(), (6 * d).toInt(), (2 * d).toInt(), 0)
                    })
                    addView(TextView(context).apply {
                        text = p.subtitle
                        textSize = 9.5f
                        setTextColor(ContextCompat.getColor(context, R.color.text_tertiary))
                        maxLines = 2
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setPadding((2 * d).toInt(), (1 * d).toInt(), (2 * d).toInt(), 0)
                    })

                    setOnClickListener {
                        val ed = prefs.edit()
                        if (p.id == BackgroundPresets.MODE_DEFAULT) {
                            ed.putString("custom_bg_mode", BackgroundPresets.MODE_DEFAULT)
                        } else {
                            ed.putString("custom_bg_mode", BackgroundPresets.MODE_PRESET)
                                .putString("custom_bg_preset", p.id)
                        }
                        ed.apply()
                        refreshBgStatus()
                        buildBackgroundGallery()
                        updateLivePreview()
                        refreshWidgets()
                    }
                }
                row.addView(card)
            }
            llBgPresets.addView(row)
            i += 2
        }
    }
}
