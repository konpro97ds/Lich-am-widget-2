package com.custom.liquidwidget

import android.app.Dialog
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

/** Điều khiển tab Lịch âm: lịch tháng tương tác, chi tiết ngày đã chọn, và quản lý sự kiện Âm/Dương tùy sửa. */
class LunarTabHelper(
    private val activity: AppCompatActivity,
    private val prefs: SharedPreferences,
    private val onEventsChanged: () -> Unit
) {
    private val dowLabels = arrayOf("Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
    private val dowShort = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

    private lateinit var tvMonthTitle: TextView
    private lateinit var tvMonthSubtitle: TextView
    private lateinit var llCalendarGrid: LinearLayout
    private lateinit var tvSelectedSolar: TextView
    private lateinit var tvSelectedLunar: TextView
    private lateinit var tvSelectedExtra: TextView
    private lateinit var llSelectedEvents: LinearLayout
    private lateinit var llAllEvents: LinearLayout
    private lateinit var filterAll: TextView
    private lateinit var filterLunar: TextView
    private lateinit var filterSolar: TextView
    private lateinit var pillJumpSolar: TextView
    private lateinit var pillJumpLunar: TextView
    private lateinit var etJumpDate: EditText
    private lateinit var cbJumpLeap: CheckBox
    private lateinit var tvJumpResult: TextView
    private lateinit var hdrKdToggle: View
    private lateinit var tvKdArrow: TextView
    private lateinit var llKdBody: View
    private lateinit var tvKdDayBanner: TextView
    private lateinit var etKdBirthDay: EditText
    private lateinit var etKdBirthMonth: EditText
    private lateinit var etKdBirthYear: EditText
    private lateinit var spKdBirthHour: Spinner
    private lateinit var pillKdSolar: TextView
    private lateinit var pillKdLunar: TextView
    private lateinit var pillKdMale: TextView
    private lateinit var pillKdFemale: TextView
    private lateinit var llKdTopics: LinearLayout
    private lateinit var etKdQuestion: EditText
    private lateinit var btnKdConsult: Button
    private lateinit var tvKdVerdict: TextView
    private lateinit var tvKdDayInfo: TextView
    private lateinit var tvKdBatuInfo: TextView
    private lateinit var tvKdHexagram: TextView
    private lateinit var tvKdGood: TextView
    private lateinit var tvKdAvoid: TextView

    private var shownYear = 2026
    private var shownMonth = 1 // 1..12
    private var selectedYear = 2026
    private var selectedMonth = 1
    private var selectedDay = 1
    private var eventFilter = "ALL" // ALL | LUNAR | SOLAR
    private var jumpIsLunar = false
    private var kdBirthIsLunar = false
    private var kdMale = true
    private var kdExpanded = true

    fun bind(root: View) {
        val today = Calendar.getInstance()
        shownYear = today.get(Calendar.YEAR)
        shownMonth = today.get(Calendar.MONTH) + 1
        selectedYear = shownYear
        selectedMonth = shownMonth
        selectedDay = today.get(Calendar.DAY_OF_MONTH)

        tvMonthTitle = root.findViewById(R.id.tv_lc_month_title)
        tvMonthSubtitle = root.findViewById(R.id.tv_lc_month_subtitle)
        llCalendarGrid = root.findViewById(R.id.ll_lc_grid)
        tvSelectedSolar = root.findViewById(R.id.tv_lc_selected_solar)
        tvSelectedLunar = root.findViewById(R.id.tv_lc_selected_lunar)
        tvSelectedExtra = root.findViewById(R.id.tv_lc_selected_extra)
        llSelectedEvents = root.findViewById(R.id.ll_lc_selected_events)
        llAllEvents = root.findViewById(R.id.ll_lc_all_events)
        filterAll = root.findViewById(R.id.pill_lc_filter_all)
        filterLunar = root.findViewById(R.id.pill_lc_filter_lunar)
        filterSolar = root.findViewById(R.id.pill_lc_filter_solar)
        pillJumpSolar = root.findViewById(R.id.pill_lc_jump_solar)
        pillJumpLunar = root.findViewById(R.id.pill_lc_jump_lunar)
        etJumpDate = root.findViewById(R.id.et_lc_jump_date)
        cbJumpLeap = root.findViewById(R.id.cb_lc_jump_leap)
        tvJumpResult = root.findViewById(R.id.tv_lc_jump_result)

        pillJumpSolar.setOnClickListener { jumpIsLunar = false; syncJumpModePills() }
        pillJumpLunar.setOnClickListener { jumpIsLunar = true; syncJumpModePills() }
        ColorOsMotion.bindTapGlow(pillJumpSolar, scaleDown = 0.96f, delayForScroll = true)
        ColorOsMotion.bindTapGlow(pillJumpLunar, scaleDown = 0.96f, delayForScroll = true)
        val btnJumpGo = root.findViewById<View>(R.id.btn_lc_jump_go)
        ColorOsMotion.bindTapGlow(btnJumpGo, scaleDown = 0.95f, delayForScroll = true)
        btnJumpGo.setOnClickListener { performQuickDateJump() }
        etJumpDate.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                performQuickDateJump()
                true
            } else false
        }
        syncJumpModePills()

        val btnPrev = root.findViewById<View>(R.id.btn_lc_prev)
        val btnNext = root.findViewById<View>(R.id.btn_lc_next)
        val btnToday = root.findViewById<View>(R.id.btn_lc_today)
        val btnAddDay = root.findViewById<View>(R.id.btn_lc_add_on_day)
        val btnAddEv = root.findViewById<View>(R.id.btn_lc_add_event)
        listOf(btnPrev, btnNext, btnToday, btnAddDay, btnAddEv, filterAll, filterLunar, filterSolar).forEach {
            ColorOsMotion.bindTapGlow(it, scaleDown = 0.95f, delayForScroll = true)
        }
        bindKinhDichSection(root)
        btnPrev.setOnClickListener { shiftMonth(-1) }
        btnNext.setOnClickListener { shiftMonth(1) }
        btnToday.setOnClickListener { jumpToday() }
        btnAddDay.setOnClickListener {
            showEventDialog(existing = null, defaultSolar = Triple(selectedDay, selectedMonth, selectedYear))
        }
        btnAddEv.setOnClickListener {
            showEventDialog(existing = null, defaultSolar = Triple(selectedDay, selectedMonth, selectedYear))
        }

        filterAll.setOnClickListener { eventFilter = "ALL"; syncFilterPills(); renderEventsList() }
        filterLunar.setOnClickListener { eventFilter = "LUNAR"; syncFilterPills(); renderEventsList() }
        filterSolar.setOnClickListener { eventFilter = "SOLAR"; syncFilterPills(); renderEventsList() }

        refresh()
    }

    private fun syncJumpModePills() {
        pillJumpSolar.setBackgroundResource(if (!jumpIsLunar) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
        pillJumpSolar.setTextColor(ContextCompat.getColor(activity, if (!jumpIsLunar) R.color.tab_text_selected else R.color.tab_text))
        pillJumpLunar.setBackgroundResource(if (jumpIsLunar) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
        pillJumpLunar.setTextColor(ContextCompat.getColor(activity, if (jumpIsLunar) R.color.tab_text_selected else R.color.tab_text))
        cbJumpLeap.visibility = if (jumpIsLunar) View.VISIBLE else View.GONE
        etJumpDate.hint = if (jumpIsLunar) "VD âm: 15/08/2026 hoặc 15/08" else "VD dương: 19/12/2026 hoặc 19/12"
    }

    private fun performQuickDateJump() {
        val raw = etJumpDate.text.toString().trim()
        val parts = raw.split('/', '-', '.', ' ').filter { it.isNotBlank() }
        if (parts.size !in 2..3) {
            tvJumpResult.text = "⚠ Định dạng chưa đúng. Hãy nhập DD/MM/YYYY hoặc DD/MM (VD: 15/08/2026)."
            return
        }
        val n0 = parts[0].toIntOrNull()
        val n1 = parts[1].toIntOrNull()
        val n2 = if (parts.size == 3) parts[2].toIntOrNull() else shownYear
        if (n0 == null || n1 == null || n2 == null) {
            tvJumpResult.text = "⚠ Vui lòng chỉ nhập số (VD: 19/12/2026)."
            return
        }
        val day: Int
        val month: Int
        val year: Int
        if (parts.size == 3 && parts[0].length == 4) {
            year = n0; month = n1; day = n2
        } else {
            day = n0; month = n1; year = n2
        }
        if (year !in 1900..2100 || month !in 1..12 || day !in 1..31) {
            tvJumpResult.text = "⚠ Ngày tháng không hợp lệ (năm hỗ trợ 1900–2100)."
            return
        }

        val targetSolar: Triple<Int, Int, Int>
        if (jumpIsLunar) {
            val isLeap = if (cbJumpLeap.isChecked) 1 else 0
            val s = LunarCalendar.convertLunar2Solar(day, month, year, isLeap, 7.0)
            if (s[0] == 0) {
                tvJumpResult.text = if (isLeap == 1) {
                    "⚠ Năm $year không có tháng nhuận $month Âm lịch."
                } else {
                    "⚠ Ngày $day/$month/$year Âm lịch không tồn tại."
                }
                return
            }
            targetSolar = Triple(s[0], s[1], s[2])
        } else {
            if (!isValidSolarDate(day, month, year)) {
                tvJumpResult.text = "⚠ Ngày $day/$month/$year Dương lịch không tồn tại."
                return
            }
            targetSolar = Triple(day, month, year)
        }

        selectedDay = targetSolar.first
        selectedMonth = targetSolar.second
        selectedYear = targetSolar.third
        shownMonth = selectedMonth
        shownYear = selectedYear
        renderCalendar()
        renderSelectedDay()
        animateCalendarChange(1)

        val lunarText = LunarCalendar.getLunarInfo(selectedDay, selectedMonth, selectedYear).third
        val c = Calendar.getInstance().apply { set(selectedYear, selectedMonth - 1, selectedDay) }
        val dow = dowLabels[c.get(Calendar.DAY_OF_WEEK) - 1]
        tvJumpResult.text = String.format(
            Locale.US,
            "→ %s, %02d/%02d/%d · %s",
            dow, selectedDay, selectedMonth, selectedYear, lunarText
        )
        val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(etJumpDate.windowToken, 0)
    }

    fun refresh() {
        if (!::llCalendarGrid.isInitialized) return
        syncFilterPills()
        renderCalendar()
        renderSelectedDay()
        renderEventsList()
    }

    private fun animateCalendarChange(direction: Int) {
        val d = activity.resources.displayMetrics.density
        llCalendarGrid.animate().cancel()
        llCalendarGrid.translationX = direction * 26f * d
        llCalendarGrid.alpha = 0.22f
        llCalendarGrid.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(280L)
            .setInterpolator(ColorOsMotion.FLUID_INTERPOLATOR)
            .start()
    }

    private fun shiftMonth(delta: Int) {
        val c = Calendar.getInstance().apply {
            set(shownYear, shownMonth - 1, 1)
            add(Calendar.MONTH, delta)
        }
        shownYear = c.get(Calendar.YEAR)
        shownMonth = c.get(Calendar.MONTH) + 1
        renderCalendar()
        animateCalendarChange(if (delta >= 0) 1 else -1)
    }

    private fun jumpToday() {
        val t = Calendar.getInstance()
        val prevKey = shownYear * 12 + shownMonth
        shownYear = t.get(Calendar.YEAR)
        shownMonth = t.get(Calendar.MONTH) + 1
        selectedYear = shownYear
        selectedMonth = shownMonth
        selectedDay = t.get(Calendar.DAY_OF_MONTH)
        renderCalendar()
        renderSelectedDay()
        val newKey = shownYear * 12 + shownMonth
        if (newKey != prevKey) animateCalendarChange(if (newKey > prevKey) 1 else -1)
    }

    private fun syncFilterPills() {
        val pairs = listOf(filterAll to "ALL", filterLunar to "LUNAR", filterSolar to "SOLAR")
        for ((tv, value) in pairs) {
            val active = eventFilter == value
            tv.setBackgroundResource(if (active) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            tv.setTextColor(ContextCompat.getColor(activity, if (active) R.color.tab_text_selected else R.color.tab_text))
        }
    }

    private fun renderCalendar() {
        val d = activity.resources.displayMetrics.density
        val allEvents = CustomEventStore.load(prefs)
        val today = Calendar.getInstance()
        val tY = today.get(Calendar.YEAR)
        val tM = today.get(Calendar.MONTH) + 1
        val tD = today.get(Calendar.DAY_OF_MONTH)

        val lunarMid = LunarCalendar.getLunarInfo(15, shownMonth, shownYear)
        tvMonthTitle.text = "Tháng $shownMonth / $shownYear"
        tvMonthSubtitle.text = "Âm lịch: tháng ${lunarMid.second} · ${lunarMid.third.substringAfter("· ", lunarMid.third)}"

        llCalendarGrid.removeAllViews()

        val textPrimary = ContextCompat.getColor(activity, R.color.text_primary)
        val textSecondary = ContextCompat.getColor(activity, R.color.text_secondary)
        val textTertiary = ContextCompat.getColor(activity, R.color.text_tertiary)
        val lunarRed = ContextCompat.getColor(activity, R.color.lunar_red)
        val sectionTitle = ContextCompat.getColor(activity, R.color.section_title)
        val dotCustom = ContextCompat.getColor(activity, R.color.calendar_dot_custom)
        val dotHoliday = ContextCompat.getColor(activity, R.color.calendar_dot_holiday)
        val selectedBg = ContextCompat.getColor(activity, R.color.day_selected_bg)
        val selectedStroke = ContextCompat.getColor(activity, R.color.day_selected_stroke)

        // Header weekdays T2..CN
        val headerRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { bottomMargin = (4 * d).toInt() }
        }
        for (i in 0 until 7) {
            headerRow.addView(TextView(activity).apply {
                text = dowShort[i]
                textSize = 11.5f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(if (i == 6) lunarRed else textSecondary)
                layoutParams = LinearLayout.LayoutParams(0, (24 * d).toInt(), 1f)
            })
        }
        llCalendarGrid.addView(headerRow)

        val firstOfMonth = Calendar.getInstance().apply { set(shownYear, shownMonth - 1, 1) }
        val offsetDays = (firstOfMonth.get(Calendar.DAY_OF_WEEK) + 5) % 7 // T2 = 0
        val start = (firstOfMonth.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offsetDays) }

        for (rowIdx in 0 until 6) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            for (colIdx in 0 until 7) {
                val c = start.clone() as Calendar
                val day = c.get(Calendar.DAY_OF_MONTH)
                val month = c.get(Calendar.MONTH) + 1
                val year = c.get(Calendar.YEAR)
                val inMonth = month == shownMonth
                val isToday = day == tD && month == tM && year == tY
                val isSelected = day == selectedDay && month == selectedMonth && year == selectedYear
                val isSunday = colIdx == 6
                val lunar = LunarCalendar.convertSolar2Lunar(day, month, year, 7.0)
                val lDay = lunar[0]
                val lMonth = lunar[1]
                val lLeap = lunar[3] == 1
                val holiday = LunarCalendar.getVietnameseHoliday(day, month, year)
                val hasHoliday = holiday.name.isNotEmpty()
                val dayEvents = CustomEventStore.eventsOn(allEvents, day, month, year)
                val hasCustom = dayEvents.isNotEmpty()

                val cell = LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    minimumHeight = (48 * d).toInt()
                    setPadding((2 * d).toInt(), (4 * d).toInt(), (2 * d).toInt(), (4 * d).toInt())
                    layoutParams = LinearLayout.LayoutParams(0, (50 * d).toInt(), 1f).apply {
                        setMargins((1 * d).toInt(), (1 * d).toInt(), (1 * d).toInt(), (1 * d).toInt())
                    }
                    when {
                        isToday -> {
                            background = GradientDrawable().apply {
                                shape = GradientDrawable.RECTANGLE
                                cornerRadius = 10 * d
                                setColor(ContextCompat.getColor(activity, R.color.tab_selected_bg))
                                if (isSelected) setStroke((1.5f * d).toInt(), sectionTitle)
                            }
                        }
                        isSelected -> {
                            background = GradientDrawable().apply {
                                shape = GradientDrawable.RECTANGLE
                                cornerRadius = 10 * d
                                setColor(selectedBg)
                                setStroke((1.2f * d).toInt(), selectedStroke)
                            }
                        }
                    }
                    alpha = if (inMonth) 1f else 0.36f
                    contentDescription = "Ngày $day/$month/$year, âm lịch $lDay/$lMonth"
                    ColorOsMotion.bindTapGlow(this, scaleDown = 0.92f, delayForScroll = true)
                    setOnClickListener {
                        selectedDay = day
                        selectedMonth = month
                        selectedYear = year
                        if (!inMonth) {
                            shownMonth = month
                            shownYear = year
                        }
                        renderCalendar()
                        renderSelectedDay()
                    }
                }

                val solarColor = when {
                    isToday -> Color.WHITE
                    isSunday || hasHoliday -> lunarRed
                    else -> textPrimary
                }
                cell.addView(TextView(activity).apply {
                    text = day.toString()
                    textSize = 13.5f
                    typeface = Typeface.DEFAULT_BOLD
                    includeFontPadding = false
                    gravity = Gravity.CENTER
                    setTextColor(solarColor)
                })

                val lunarLabel = when {
                    lDay == 1 -> if (lLeap) "1/${lMonth}N" else "1/$lMonth"
                    else -> lDay.toString()
                }
                val lunarColor = when {
                    isToday -> Color.argb(230, 255, 255, 255)
                    lDay == 1 || lDay == 15 -> sectionTitle
                    else -> textTertiary
                }
                cell.addView(TextView(activity).apply {
                    text = lunarLabel
                    textSize = 9.5f
                    includeFontPadding = false
                    gravity = Gravity.CENTER
                    setTextColor(lunarColor)
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        .apply { topMargin = (1 * d).toInt() }
                })

                val dots = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (6 * d).toInt())
                        .apply { topMargin = (2 * d).toInt() }
                }
                if (hasCustom) {
                    dots.addView(View(activity).apply {
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(if (isToday) Color.parseColor("#FDE047") else dotCustom)
                        }
                        layoutParams = LinearLayout.LayoutParams((5 * d).toInt(), (5 * d).toInt()).apply {
                            if (hasHoliday) marginEnd = (2 * d).toInt()
                        }
                    })
                }
                if (hasHoliday) {
                    dots.addView(View(activity).apply {
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(if (isToday) Color.WHITE else dotHoliday)
                        }
                        layoutParams = LinearLayout.LayoutParams((4 * d).toInt(), (4 * d).toInt())
                    })
                }
                cell.addView(dots)

                row.addView(cell)
                start.add(Calendar.DAY_OF_MONTH, 1)
            }
            llCalendarGrid.addView(row)
        }
    }

    private fun renderSelectedDay() {
        val d = activity.resources.displayMetrics.density
        val c = Calendar.getInstance().apply { set(selectedYear, selectedMonth - 1, selectedDay) }
        val dow = dowLabels[c.get(Calendar.DAY_OF_WEEK) - 1]
        val lunarInfo = LunarCalendar.getLunarInfo(selectedDay, selectedMonth, selectedYear)
        val holiday = LunarCalendar.getVietnameseHoliday(selectedDay, selectedMonth, selectedYear)
        val folk = LunarCalendar.getFolkBuddhistObservance(selectedDay, selectedMonth, selectedYear)
        val gcalKey = String.format(Locale.US, "gcal_vn_%04d%02d%02d", selectedYear, selectedMonth, selectedDay)
        val gcal = prefs.getString(gcalKey, null)?.trim().orEmpty()
        val moon = MoonPhase.compute(c.timeInMillis)

        tvSelectedSolar.text = String.format(Locale.US, "%s, %02d/%02d/%d", dow, selectedDay, selectedMonth, selectedYear)
        tvSelectedLunar.text = "🌙 ${lunarInfo.third}"

        val extras = mutableListOf<String>()
        if (holiday.name.isNotEmpty()) extras += holiday.name
        if (gcal.isNotEmpty() && !gcal.equals(holiday.name, true)) extras += "📅 $gcal"
        if (folk.isNotEmpty() && !holiday.name.contains(folk.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim(), true)) extras += folk
        extras += "${moon.name} · ${(moon.illumination * 100).toInt()}% sáng"
        tvSelectedExtra.text = extras.joinToString("\n")

        llSelectedEvents.removeAllViews()
        val dayEvents = CustomEventStore.eventsOn(prefs, selectedDay, selectedMonth, selectedYear)
        if (dayEvents.isEmpty()) {
            llSelectedEvents.addView(TextView(activity).apply {
                text = "Chưa có sự kiện tự tạo trong ngày này."
                textSize = 11.5f
                setTextColor(ContextCompat.getColor(activity, R.color.text_tertiary))
                setPadding(0, (4 * d).toInt(), 0, (4 * d).toInt())
            })
        } else {
            for (ev in dayEvents) {
                llSelectedEvents.addView(buildEventRow(ev, compact = true))
            }
        }
        renderKinhDich(saveInputs = false)
    }

    private fun bindKinhDichSection(root: View) {
        val d = activity.resources.displayMetrics.density
        hdrKdToggle = root.findViewById(R.id.hdr_kd_toggle)
        tvKdArrow = root.findViewById(R.id.tv_kd_arrow)
        llKdBody = root.findViewById(R.id.ll_kd_body)
        tvKdDayBanner = root.findViewById(R.id.tv_kd_day_banner)
        etKdBirthDay = root.findViewById(R.id.et_kd_birth_day)
        etKdBirthMonth = root.findViewById(R.id.et_kd_birth_month)
        etKdBirthYear = root.findViewById(R.id.et_kd_birth_year)
        spKdBirthHour = root.findViewById(R.id.sp_kd_birth_hour)
        pillKdSolar = root.findViewById(R.id.pill_kd_solar)
        pillKdLunar = root.findViewById(R.id.pill_kd_lunar)
        pillKdMale = root.findViewById(R.id.pill_kd_male)
        pillKdFemale = root.findViewById(R.id.pill_kd_female)
        llKdTopics = root.findViewById(R.id.ll_kd_topics)
        etKdQuestion = root.findViewById(R.id.et_kd_question)
        btnKdConsult = root.findViewById(R.id.btn_kd_consult)
        tvKdVerdict = root.findViewById(R.id.tv_kd_verdict)
        tvKdDayInfo = root.findViewById(R.id.tv_kd_day_info)
        tvKdBatuInfo = root.findViewById(R.id.tv_kd_batu_info)
        tvKdHexagram = root.findViewById(R.id.tv_kd_hexagram)
        tvKdGood = root.findViewById(R.id.tv_kd_good)
        tvKdAvoid = root.findViewById(R.id.tv_kd_avoid)

        kdBirthIsLunar = prefs.getBoolean("kd_birth_is_lunar", false)
        kdMale = prefs.getBoolean("kd_gender_male", true)
        kdExpanded = prefs.getBoolean("kd_expanded", true)
        etKdBirthDay.setText(prefs.getInt("kd_birth_day", 15).toString())
        etKdBirthMonth.setText(prefs.getInt("kd_birth_month", 8).toString())
        etKdBirthYear.setText(prefs.getInt("kd_birth_year", 1995).toString())
        etKdQuestion.setText(prefs.getString("kd_question", "Khai trương, cầu tài, công việc trong ngày") ?: "")

        spKdBirthHour.adapter = ArrayAdapter(activity, R.layout.spinner_glass_item, KinhDichEngine.HOUR_LABELS.toList()).apply {
            setDropDownViewResource(R.layout.spinner_glass_dropdown_item)
        }
        spKdBirthHour.setPopupBackgroundResource(R.drawable.bg_glass_popup)
        spKdBirthHour.setSelection(prefs.getInt("kd_birth_hour", 4).coerceIn(0, 11))
        ColorOsMotion.installSafePicker(spKdBirthHour, "Chọn giờ sinh (12 chi)")

        fun syncKdExpand() {
            llKdBody.visibility = if (kdExpanded) View.VISIBLE else View.GONE
            tvKdArrow.text = if (kdExpanded) "▾" else "▸"
        }
        syncKdExpand()
        ColorOsMotion.bindTapGlow(hdrKdToggle, scaleDown = 0.98f, delayForScroll = true)
        hdrKdToggle.setOnClickListener {
            kdExpanded = !kdExpanded
            prefs.edit().putBoolean("kd_expanded", kdExpanded).apply()
            syncKdExpand()
        }

        fun syncKdPills() {
            pillKdSolar.setBackgroundResource(if (!kdBirthIsLunar) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            pillKdSolar.setTextColor(ContextCompat.getColor(activity, if (!kdBirthIsLunar) R.color.tab_text_selected else R.color.tab_text))
            pillKdLunar.setBackgroundResource(if (kdBirthIsLunar) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            pillKdLunar.setTextColor(ContextCompat.getColor(activity, if (kdBirthIsLunar) R.color.tab_text_selected else R.color.tab_text))

            pillKdMale.setBackgroundResource(if (kdMale) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            pillKdMale.setTextColor(ContextCompat.getColor(activity, if (kdMale) R.color.tab_text_selected else R.color.tab_text))
            pillKdFemale.setBackgroundResource(if (!kdMale) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            pillKdFemale.setTextColor(ContextCompat.getColor(activity, if (!kdMale) R.color.tab_text_selected else R.color.tab_text))
        }
        syncKdPills()

        pillKdSolar.setOnClickListener { kdBirthIsLunar = false; syncKdPills(); renderKinhDich(saveInputs = true) }
        pillKdLunar.setOnClickListener { kdBirthIsLunar = true; syncKdPills(); renderKinhDich(saveInputs = true) }
        pillKdMale.setOnClickListener { kdMale = true; syncKdPills(); renderKinhDich(saveInputs = true) }
        pillKdFemale.setOnClickListener { kdMale = false; syncKdPills(); renderKinhDich(saveInputs = true) }

        val topics = listOf(
            "Cầu tài / Kinh doanh",
            "Ký kết / Công việc",
            "Xuất hành / Đi xa",
            "Cưới hỏi / Gia đạo",
            "Xây dựng / Nhập trạch",
            "Hỏi việc chung"
        )
        llKdTopics.removeAllViews()
        for (t in topics) {
            val chip = TextView(activity).apply {
                text = t
                textSize = 11.5f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(activity, R.color.tab_text))
                setBackgroundResource(R.drawable.bg_tab_normal)
                setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
                minHeight = (48 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (48 * d).toInt()).apply {
                    marginEnd = (6 * d).toInt()
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Chọn chủ đề $t"
                ColorOsMotion.bindTapGlow(this, scaleDown = 0.95f, delayForScroll = true)
                setOnClickListener {
                    etKdQuestion.setText(t)
                    etKdQuestion.setSelection(t.length)
                    renderKinhDich(saveInputs = true)
                }
            }
            llKdTopics.addView(chip)
        }

        ColorOsMotion.bindTapGlow(btnKdConsult, scaleDown = 0.96f, delayForScroll = true)
        btnKdConsult.setOnClickListener {
            val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(etKdQuestion.windowToken, 0)
            renderKinhDich(saveInputs = true)
        }
        etKdQuestion.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_SEARCH) {
                renderKinhDich(saveInputs = true)
                true
            } else false
        }
        spKdBirthHour.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                renderKinhDich(saveInputs = true)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun renderKinhDich(saveInputs: Boolean) {
        if (!::tvKdVerdict.isInitialized) return
        val bDay = (etKdBirthDay.text.toString().toIntOrNull() ?: 15).coerceIn(1, 31)
        val bMonth = (etKdBirthMonth.text.toString().toIntOrNull() ?: 8).coerceIn(1, 12)
        val bYear = (etKdBirthYear.text.toString().toIntOrNull() ?: 1995).coerceIn(1920, 2060)
        val bHour = spKdBirthHour.selectedItemPosition.coerceIn(0, 11)
        val question = etKdQuestion.text.toString().trim().ifEmpty { "Hỏi vận trình công việc trong ngày" }

        if (saveInputs) {
            prefs.edit()
                .putInt("kd_birth_day", bDay)
                .putInt("kd_birth_month", bMonth)
                .putInt("kd_birth_year", bYear)
                .putInt("kd_birth_hour", bHour)
                .putBoolean("kd_birth_is_lunar", kdBirthIsLunar)
                .putBoolean("kd_gender_male", kdMale)
                .putString("kd_question", question)
                .apply()
        }

        val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val res = KinhDichEngine.consult(
            targetDay = selectedDay,
            targetMonth = selectedMonth,
            targetYear = selectedYear,
            currentHour = nowHour,
            profile = KinhDichEngine.BirthProfile(bDay, bMonth, bYear, bHour, kdBirthIsLunar, kdMale),
            questionRaw = question
        )
        val dd = res.dayDetails
        val bt = res.baTu
        val hdTag = if (dd.isHoangDao) "🌟 Ngày Hoàng Đạo (${dd.starName})" else "☁ Ngày Hắc Đạo (${dd.starName})"
        val trucTag = if (dd.trucGood) "Trực ${dd.trucName} (Tốt)" else "Trực ${dd.trucName} (Cần thận trọng)"

        tvKdDayBanner.text = String.format(
            Locale.US,
            "📅 %02d/%02d/%d · Ngày %s · %s · %s",
            selectedDay, selectedMonth, selectedYear, dd.canChiDay, hdTag, trucTag
        )
        tvKdVerdict.text = "☯ ${res.verdictTitle}"
        tvKdDayInfo.text = buildString {
            append("🗓 Ngày gì: ${dd.canChiDay} (Nạp âm: ${dd.napAm} · Hành ${dd.dayElement.viName})\n")
            append("• $hdTag · $trucTag\n")
            append("• Giờ Hoàng Đạo: ${dd.hoangDaoHours.joinToString(", ")}\n")
            append("• Tuổi xung trong ngày: ${dd.conflictAges}")
        }
        tvKdBatuInfo.text = buildString {
            append("🪪 Bát Tự bản thân (${if (kdMale) "Nam" else "Nữ"} · ${bt.solarDateLabel} / ${bt.lunarDateLabel}):\n")
            append("• Tứ Trụ: Năm ${bt.yearPillar.text} · Tháng ${bt.monthPillar.text} · Ngày ${bt.dayPillar.text} · Giờ ${bt.hourPillar.text}\n")
            append("• Mệnh Nạp Âm: ${bt.menhNapAm} (${bt.menhElement.viName}) · Dụng Thần: ${bt.usefulElement.viName}\n")
            append("${res.baTuCompatibility}")
        }
        tvKdHexagram.text = buildString {
            append("🔮 Quẻ Kinh Dịch: ${res.mainHexagram.hanName} (Quẻ #${res.mainHexagram.number})\n")
            append("• Động Hào ${res.movingLine} → Biến Quẻ: ${res.changedHexagram.hanName} (#${res.changedHexagram.number})\n")
            append("• Thể: ${res.theTrigramName} · Dụng: ${res.dungTrigramName} → ${res.theDungRelation}\n")
            append("• Luận giải: ${res.mainReading}\n")
            append("• Trợ vận: ${res.luckyTips}")
        }
        tvKdGood.text = "✅ Hợp việc gì (Nên làm):\n• ${res.goodActions.joinToString("\n• ")}"
        tvKdAvoid.text = "⛔ Kiêng việc gì (Nên tránh):\n• ${res.avoidActions.joinToString("\n• ")}"
    }

    private fun renderEventsList() {
        val d = activity.resources.displayMetrics.density
        llAllEvents.removeAllViews()
        val all = CustomEventStore.load(prefs)
        val filtered = when (eventFilter) {
            "LUNAR" -> all.filter { it.isLunar }
            "SOLAR" -> all.filter { !it.isLunar }
            else -> all
        }
        if (filtered.isEmpty()) {
            val emptyMsg = when (eventFilter) {
                "LUNAR" -> "Chưa có sự kiện Âm lịch nào. Bấm \"+ Thêm\" để tạo."
                "SOLAR" -> "Chưa có sự kiện Dương lịch nào. Bấm \"+ Thêm\" để tạo."
                else -> "Chưa có sự kiện nào. Bạn có thể hẹn giỗ chạp, sinh nhật hoặc nhắc việc theo Lịch âm hoặc Lịch dương."
            }
            llAllEvents.addView(TextView(activity).apply {
                text = emptyMsg
                textSize = 12f
                setTextColor(ContextCompat.getColor(activity, R.color.text_tertiary))
                setPadding((4 * d).toInt(), (8 * d).toInt(), (4 * d).toInt(), (8 * d).toInt())
            })
            return
        }
        for (ev in filtered) {
            llAllEvents.addView(buildEventRow(ev, compact = false))
        }
    }

    private fun buildEventRow(ev: CustomEventStore.CustomEvent, compact: Boolean): View {
        val d = activity.resources.displayMetrics.density
        val today = Calendar.getInstance()
        val daysLeft = CustomEventStore.nextOccurrenceDays(
            ev,
            today.get(Calendar.DAY_OF_MONTH),
            today.get(Calendar.MONTH) + 1,
            today.get(Calendar.YEAR)
        )
        val countdownStr = when (daysLeft) {
            null -> "Đã qua"
            0 -> "Hôm nay"
            1 -> "Ngày mai"
            else -> "Còn $daysLeft ngày"
        }

        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_glass_menu_item)
            setPadding((10 * d).toInt(), (6 * d).toInt(), (4 * d).toInt(), (6 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = (6 * d).toInt() }
            minimumHeight = (48 * d).toInt()
            ColorOsMotion.bindTapGlow(this, scaleDown = 0.98f, delayForScroll = true)
            setOnClickListener { showEventDialog(existing = ev) }
        }

        val badge = TextView(activity).apply {
            text = if (ev.isLunar) "ÂL" else "DL"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(activity, if (ev.isLunar) R.color.event_lunar_fg else R.color.event_solar_fg))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 8 * d
                setColor(ContextCompat.getColor(activity, if (ev.isLunar) R.color.event_lunar_bg else R.color.event_solar_bg))
            }
            layoutParams = LinearLayout.LayoutParams((36 * d).toInt(), (30 * d).toInt()).apply {
                marginEnd = (10 * d).toInt()
            }
        }
        row.addView(badge)

        val col = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(TextView(activity).apply {
            text = ev.title
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(activity, R.color.text_primary))
        })
        val subText = if (compact) {
            CustomEventStore.formatDateBadge(ev) + if (ev.note.isNotEmpty()) "\n${ev.note}" else ""
        } else {
            "${CustomEventStore.formatDateBadge(ev)} · $countdownStr" + if (ev.note.isNotEmpty()) "\n${ev.note}" else ""
        }
        col.addView(TextView(activity).apply {
            text = subText
            textSize = 11.2f
            setTextColor(ContextCompat.getColor(activity, R.color.text_secondary))
        })
        row.addView(col)

        val delBtn = TextView(activity).apply {
            text = "✕"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            contentDescription = "Xóa sự kiện ${ev.title}"
            setTextColor(ContextCompat.getColor(activity, R.color.lunar_red))
            layoutParams = LinearLayout.LayoutParams((48 * d).toInt(), (48 * d).toInt())
            ColorOsMotion.bindTapGlow(this, scaleDown = 0.90f, delayForScroll = true)
            setOnClickListener { confirmDelete(ev) }
        }
        row.addView(delBtn)
        return row
    }

    private fun confirmDelete(ev: CustomEventStore.CustomEvent) {
        AlertDialog.Builder(activity)
            .setTitle("Xóa sự kiện?")
            .setMessage("Xóa \"${ev.title}\" (${CustomEventStore.formatDateBadge(ev)})?")
            .setPositiveButton("Xóa") { _, _ ->
                CustomEventStore.delete(prefs, ev.id)
                refresh()
                onEventsChanged()
                Toast.makeText(activity, "Đã xóa sự kiện", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    fun showEventDialog(existing: CustomEventStore.CustomEvent?, defaultSolar: Triple<Int, Int, Int>? = null) {
        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = activity.layoutInflater.inflate(R.layout.dialog_custom_event, null)
        dialog.setContentView(view)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.65f)
            setWindowAnimations(R.style.GlassDialogAnim)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply { blurBehindRadius = 56 }
            }
            val dm = activity.resources.displayMetrics
            val maxW = (440 * dm.density).toInt()
            setLayout(minOf((dm.widthPixels * 0.92f).toInt(), maxW), ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        val tvTitle = view.findViewById<TextView>(R.id.tv_ev_dialog_title)
        val etTitle = view.findViewById<EditText>(R.id.et_ev_title)
        val pillLunar = view.findViewById<TextView>(R.id.pill_ev_lunar)
        val pillSolar = view.findViewById<TextView>(R.id.pill_ev_solar)
        val spDay = view.findViewById<Spinner>(R.id.sp_ev_day)
        val spMonth = view.findViewById<Spinner>(R.id.sp_ev_month)
        val swRepeat = view.findViewById<Switch>(R.id.sw_ev_repeat)
        val llYearRow = view.findViewById<View>(R.id.ll_ev_year_row)
        val spYear = view.findViewById<Spinner>(R.id.sp_ev_year)
        val swLeap = view.findViewById<Switch>(R.id.sw_ev_leap)
        val tvEquiv = view.findViewById<TextView>(R.id.tv_ev_equiv)
        val etNote = view.findViewById<EditText>(R.id.et_ev_note)
        val btnDelete = view.findViewById<Button>(R.id.btn_ev_delete)
        val btnCancel = view.findViewById<Button>(R.id.btn_ev_cancel)
        val btnSave = view.findViewById<Button>(R.id.btn_ev_save)

        fun glassAdapter(items: List<String>) =
            ArrayAdapter(activity, R.layout.spinner_glass_item, items).apply {
                setDropDownViewResource(R.layout.spinner_glass_dropdown_item)
            }
        listOf(spDay, spMonth, spYear).forEach { it.setPopupBackgroundResource(R.drawable.bg_glass_popup) }

        tvTitle.text = if (existing == null) "Thêm sự kiện" else "Sửa sự kiện"
        val curCal = Calendar.getInstance()
        val refYear = defaultSolar?.third ?: curCal.get(Calendar.YEAR)
        val years = (2020..2050).toList()
        spMonth.adapter = glassAdapter((1..12).map { "Tháng $it" })
        spYear.adapter = glassAdapter(years.map { "$it" })

        var isLunar = existing?.isLunar ?: true
        var initDay: Int
        var initMonth: Int
        var initYear: Int
        var initLeap: Boolean

        if (existing != null) {
            etTitle.setText(existing.title)
            etNote.setText(existing.note)
            initDay = existing.day
            initMonth = existing.month
            initYear = if (existing.year > 0) existing.year else refYear
            initLeap = existing.isLeapMonth
            swRepeat.isChecked = existing.year == 0
            btnDelete.visibility = View.VISIBLE
        } else {
            val sD = defaultSolar?.first ?: curCal.get(Calendar.DAY_OF_MONTH)
            val sM = defaultSolar?.second ?: (curCal.get(Calendar.MONTH) + 1)
            val sY = defaultSolar?.third ?: curCal.get(Calendar.YEAR)
            val l = LunarCalendar.convertSolar2Lunar(sD, sM, sY, 7.0)
            initDay = l[0]
            initMonth = l[1]
            initYear = l[2]
            initLeap = l[3] == 1
            swRepeat.isChecked = true
            btnDelete.visibility = View.GONE
        }

        fun updateDayAdapter(keepDay: Int) {
            val maxDay = if (isLunar) 30 else 31
            spDay.adapter = glassAdapter((1..maxDay).map { "$it" })
            spDay.setSelection((keepDay - 1).coerceIn(0, maxDay - 1))
        }

        fun updateEquiv() {
            val dVal = spDay.selectedItemPosition + 1
            val mVal = spMonth.selectedItemPosition + 1
            val yVal = if (swRepeat.isChecked) refYear else years.getOrElse(spYear.selectedItemPosition) { refYear }
            val probe = CustomEventStore.CustomEvent(
                title = "",
                isLunar = isLunar,
                day = dVal,
                month = mVal,
                year = if (swRepeat.isChecked) 0 else yVal,
                isLeapMonth = isLunar && swLeap.isChecked
            )
            tvEquiv.text = CustomEventStore.formatEquivalent(probe, yVal)
        }

        fun syncTypePills() {
            pillLunar.setBackgroundResource(if (isLunar) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            pillLunar.setTextColor(ContextCompat.getColor(activity, if (isLunar) R.color.tab_text_selected else R.color.tab_text))
            pillSolar.setBackgroundResource(if (!isLunar) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            pillSolar.setTextColor(ContextCompat.getColor(activity, if (!isLunar) R.color.tab_text_selected else R.color.tab_text))
            swLeap.visibility = if (isLunar) View.VISIBLE else View.GONE
        }

        updateDayAdapter(initDay)
        spMonth.setSelection((initMonth - 1).coerceIn(0, 11))
        spYear.setSelection(years.indexOf(initYear).coerceAtLeast(0))
        swLeap.isChecked = initLeap
        llYearRow.visibility = if (swRepeat.isChecked) View.GONE else View.VISIBLE
        syncTypePills()
        updateEquiv()

        pillLunar.setOnClickListener {
            if (isLunar) return@setOnClickListener
            val curD = spDay.selectedItemPosition + 1
            val curM = spMonth.selectedItemPosition + 1
            val curY = years.getOrElse(spYear.selectedItemPosition) { refYear }
            val l = LunarCalendar.convertSolar2Lunar(curD, curM, curY, 7.0)
            isLunar = true
            updateDayAdapter(l[0])
            spMonth.setSelection((l[1] - 1).coerceIn(0, 11))
            spYear.setSelection(years.indexOf(l[2]).coerceAtLeast(0))
            swLeap.isChecked = l[3] == 1
            syncTypePills()
            updateEquiv()
        }

        pillSolar.setOnClickListener {
            if (!isLunar) return@setOnClickListener
            val curD = spDay.selectedItemPosition + 1
            val curM = spMonth.selectedItemPosition + 1
            val curY = years.getOrElse(spYear.selectedItemPosition) { refYear }
            val s = LunarCalendar.convertLunar2Solar(curD, curM, curY, if (swLeap.isChecked) 1 else 0, 7.0)
            isLunar = false
            if (s[0] > 0) {
                updateDayAdapter(s[0])
                spMonth.setSelection((s[1] - 1).coerceIn(0, 11))
                spYear.setSelection(years.indexOf(s[2]).coerceAtLeast(0))
            } else {
                updateDayAdapter(curD)
            }
            swLeap.isChecked = false
            syncTypePills()
            updateEquiv()
        }

        val spinnerListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) = updateEquiv()
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spDay.onItemSelectedListener = spinnerListener
        spMonth.onItemSelectedListener = spinnerListener
        spYear.onItemSelectedListener = spinnerListener
        swRepeat.setOnCheckedChangeListener { _, checked ->
            llYearRow.visibility = if (checked) View.GONE else View.VISIBLE
            updateEquiv()
        }
        swLeap.setOnCheckedChangeListener { _, _ -> updateEquiv() }

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnDelete.setOnClickListener {
            if (existing != null) {
                dialog.dismiss()
                confirmDelete(existing)
            }
        }
        btnSave.setOnClickListener {
            val title = etTitle.text.toString().trim()
            if (title.isEmpty()) {
                etTitle.error = "Vui lòng nhập tên sự kiện"
                return@setOnClickListener
            }
            val day = spDay.selectedItemPosition + 1
            val month = spMonth.selectedItemPosition + 1
            val year = if (swRepeat.isChecked) 0 else years.getOrElse(spYear.selectedItemPosition) { refYear }
            val leap = isLunar && swLeap.isChecked
            if (!isLunar && year > 0 && !isValidSolarDate(day, month, year)) {
                Toast.makeText(activity, "Ngày dương không hợp lệ (tháng $month/$year).", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (isLunar && leap && year > 0) {
                val test = LunarCalendar.convertLunar2Solar(day, month, year, 1, 7.0)
                if (test[0] == 0) {
                    Toast.makeText(activity, "Năm $year không có tháng nhuận $month ÂL.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }
            val saved = CustomEventStore.CustomEvent(
                id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                title = title,
                isLunar = isLunar,
                day = day,
                month = month,
                year = year,
                isLeapMonth = leap,
                note = etNote.text.toString().trim()
            )
            CustomEventStore.upsert(prefs, saved)
            dialog.dismiss()
            refresh()
            onEventsChanged()
            Toast.makeText(activity, if (existing == null) "Đã thêm sự kiện!" else "Đã cập nhật sự kiện!", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun isValidSolarDate(day: Int, month: Int, year: Int): Boolean {
        val c = Calendar.getInstance().apply {
            isLenient = false
            set(year, month - 1, day)
        }
        return try {
            c.timeInMillis
            true
        } catch (_: Exception) {
            false
        }
    }
}
