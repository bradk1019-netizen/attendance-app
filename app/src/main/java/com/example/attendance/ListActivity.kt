package com.example.attendance

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.text.InputType
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import org.json.JSONArray

class ListActivity : AppCompatActivity() {

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private val baseUrl = "https://desktop-9mp00ru.tail9646dc.ts.net"

    private lateinit var prefs: SharedPreferences
    private var dark = false

    // ---------------- theme colours (charcoal-purple + lavender glass) ----------------

    private val bgTop    get() = Color.parseColor(if (dark) "#09080E" else "#F6F2FF")
    private val bgMid    get() = Color.parseColor(if (dark) "#0F0C1B" else "#EEE8FD")
    private val bgBot    get() = Color.parseColor(if (dark) "#141024" else "#E6DDFC")

    private val cardBg   get() = Color.parseColor(if (dark) "#B8241D3B" else "#D9FFFFFF")
    private val stroke   get() = Color.parseColor(if (dark) "#40C4A7FF" else "#E6FFFFFF")
    private val divider  get() = Color.parseColor(if (dark) "#1FC4A7FF" else "#1A5B3CC4")

    private val textMain get() = Color.parseColor(if (dark) "#F4F1FF" else "#161129")
    private val textSub  get() = Color.parseColor(if (dark) "#A89EC9" else "#585075")
    private val accent   get() = Color.parseColor(if (dark) "#C4A7FF" else "#5B3CC4")
    private val btnBg    get() = Color.parseColor(if (dark) "#C4A7FF" else "#5B3CC4")

    // ---------------- views ----------------

    private lateinit var content: LinearLayout
    private lateinit var tabAttendance: TextView
    private lateinit var tabProfile: TextView
    private lateinit var headerName: TextView
    private lateinit var headerSub: TextView
    private lateinit var headerDot: TextView
    private var online = false

    private val checks = mutableListOf<Pair<Int, CheckBox>>()
    private var activeTab = 0
    private var studentsJson: JSONObject? = null
    private var timetable: JSONArray? = null

    private var selCourse = "ALL"
    private var selSem = "ALL"
    private var selBatch = "ALL"
    private var onlyMarked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        dark = prefs.getString("dark", "0") == "1"

        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(bgTop, bgMid, bgBot)
            )
        }
        ambientOrbs(root)

        val screen = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(14.dp(), 10.dp(), 14.dp(), 10.dp())
            background = glass(24f)
        }

        val textBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        headerName = TextView(this).apply {
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        }
        headerDot = TextView(this).apply {
            text = "\u25CF"
            textSize = 11f
            setTextColor(Color.parseColor("#F59E0B")) //yellow
            setPadding(8.dp(), 0, 0, 0)
        }
        headerSub = TextView(this).apply {
            textSize = 11f
            setTextColor(textSub)
        }

        val nameRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(headerName)
            addView(headerDot)
        }

        textBlock.addView(nameRow)
        textBlock.addView(headerSub)

        val btnTheme = TextView(this).apply {
            text = if (dark) "\u2600" else "\uD83C\uDF19"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = glassHighlight(18f)
            layoutParams = LinearLayout.LayoutParams(36.dp(), 36.dp())
            setOnClickListener {
                prefs.edit().putString("dark", if (dark) "0" else "1").apply()
                recreate()
            }
        }
        val btnRefresh = TextView(this).apply {
            text = "Refresh"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(accent)
            setPadding(10.dp(), 8.dp(), 10.dp(), 8.dp())
        }
        val btnLogout = TextView(this).apply {
            text = "Logout"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#DC2626"))
            setPadding(10.dp(), 8.dp(), 10.dp(), 8.dp())
        }

        topBar.addView(textBlock)
        topBar.addView(btnTheme)
        topBar.addView(btnRefresh)
        topBar.addView(btnLogout)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 10.dp(), 16.dp(), 20.dp())
        }
        val scroll = ScrollView(this).apply { addView(content) }

        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(10.dp(), 8.dp(), 10.dp(), 8.dp())
            background = glass(50f)
        }
        tabAttendance = navTab("Attendance")
        tabProfile = navTab("Profile")
        bottomNav.addView(tabAttendance, LinearLayout.LayoutParams(0, 44.dp(), 1f))
        bottomNav.addView(tabProfile, LinearLayout.LayoutParams(0, 44.dp(), 1f))

        screen.addView(topBar, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = 16.dp(); marginEnd = 16.dp(); topMargin = 10.dp()
        })
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        screen.addView(bottomNav, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = 16.dp(); marginEnd = 16.dp(); bottomMargin = 14.dp()
        })

        root.addView(screen)
        setContentView(root)

        btnRefresh.setOnClickListener { loadList(); loadTimetable() }
        btnLogout.setOnClickListener {
            prefs.edit().remove("token").apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        tabAttendance.setOnClickListener { activeTab = 0; render() }
        tabProfile.setOnClickListener { activeTab = 1; render() }

        render()
        loadList()
        loadTimetable()
        startPing()
    }

    // ---------------- helpers ----------------

    private fun glass(radius: Float): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(
            Color.parseColor(if (dark) "#B8241D3B" else "#D9FFFFFF"),
            Color.parseColor(if (dark) "#8C171326" else "#8CFFFFFF")
        )
    ).apply {
        cornerRadius = radius * resources.displayMetrics.density
        setStroke(1.dp(), stroke)
    }

    private fun glassHighlight(radius: Float): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(
            Color.parseColor(if (dark) "#CC362D59" else "#FAFFFFFF"),
            Color.parseColor(if (dark) "#99241D3B" else "#D9F2ECFF")
        )
    ).apply {
        cornerRadius = radius * resources.displayMetrics.density
        setStroke(1.dp(), Color.parseColor(if (dark) "#73C4A7FF" else "#FFFFFFFF"))
    }

    private fun ambientOrbs(root: FrameLayout) {
        val layer = FrameLayout(this)
        val orbCol = Color.parseColor(if (dark) "#337C5CE0" else "#55D8C8FA")

        fun orb(sizeDp: Int, xDp: Int, yDp: Int) {
            val v = View(this)
            v.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(orbCol)
            }
            val lp = FrameLayout.LayoutParams(sizeDp.dp(), sizeDp.dp())
            lp.leftMargin = xDp.dp()
            lp.topMargin = yDp.dp()
            layer.addView(v, lp)
        }

        orb(260, 10, 40)
        orb(220, 190, 240)
        orb(300, 40, 500)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            layer.setRenderEffect(
                android.graphics.RenderEffect.createBlurEffect(65f, 65f, android.graphics.Shader.TileMode.CLAMP)
            )
        }

        root.addView(layer, FrameLayout.LayoutParams(-1, -1))
    }

    private fun navTab(label: String): TextView = TextView(this).apply {
        text = label
        textSize = 13.5f
        gravity = Gravity.CENTER
        setPadding(0, 10.dp(), 0, 10.dp())
        setTextColor(textSub)
    }

    private fun title(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 16f
        setTypeface(null, Typeface.BOLD)
        setTextColor(textMain)
        setPadding(0, 0, 0, 8.dp())
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(18.dp(), 16.dp(), 18.dp(), 16.dp())
        background = glass(24f)
        elevation = 0f
    }

    private fun glassBtn(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor(if (dark) "#161129" else "#FFFFFF"))
        gravity = Gravity.CENTER
        setPadding(0, 14.dp(), 0, 14.dp())
        elevation = 0f
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.parseColor(if (dark) "#D4BCFF" else "#6E4EE0"),
                Color.parseColor(if (dark) "#B392F7" else "#5B3CC4")
            )
        ).apply {
            cornerRadius = 25.dp().toFloat()
            setStroke(1.dp(), Color.parseColor(if (dark) "#73C4A7FF" else "#E6FFFFFF"))
        }
        setOnClickListener { onClick() }
    }

    private fun glassBtn2(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTypeface(null, Typeface.BOLD)
        setTextColor(accent)
        gravity = Gravity.CENTER
        setPadding(0, 14.dp(), 0, 14.dp())
        elevation = 0f
        background = glass(25f)
        setOnClickListener { onClick() }
    }

    private fun digitBoxes(count: Int): Triple<LinearLayout, () -> String, (Boolean) -> Unit> {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val boxes = mutableListOf<EditText>()
        var masked = true

        for (i in 0 until count) {
            val b = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                gravity = Gravity.CENTER
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textMain)
                setHintTextColor(textSub)
                hint = "•"
                maxLines = 1
                isCursorVisible = false
                filters = arrayOf(android.text.InputFilter.LengthFilter(1))
                background = glass(16f)
                setPadding(0, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, 54.dp(), 1f).apply {
                    marginEnd = 8.dp()
                }
            }

            b.setOnFocusChangeListener { _, hasFocus ->
                b.background = if (hasFocus) glassHighlight(16f) else glass(16f)
                b.animate().scaleX(if (hasFocus) 1.05f else 1f)
                    .scaleY(if (hasFocus) 1.05f else 1f).setDuration(140).start()
            }

            b.addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    if (s != null && s.length == 1 && i < count - 1) {
                        boxes[i + 1].requestFocus()
                    }
                }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {}
            })

            b.setOnKeyListener { _, keyCode, event ->
                if (keyCode == android.view.KeyEvent.KEYCODE_DEL &&
                    event.action == android.view.KeyEvent.ACTION_DOWN &&
                    b.text.isEmpty() && i > 0) {
                    boxes[i - 1].requestFocus()
                    boxes[i - 1].setText("")
                    true
                } else false
            }

            boxes.add(b)
            wrap.addView(b)
        }

        val eyeBtn = TextView(this).apply {
            text = "\uD83D\uDC41"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = glass(16f)
            setOnClickListener {
                masked = !masked
                alpha = if (masked) 0.7f else 1f
                boxes.forEach { box ->
                    box.inputType = if (masked) {
                        InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                    } else {
                        InputType.TYPE_CLASS_NUMBER
                    }
                    box.setSelection(box.text.length)
                }
            }
        }
        wrap.addView(eyeBtn, LinearLayout.LayoutParams(44.dp(), 54.dp()))

        val setError: (Boolean) -> Unit = { isError ->
            boxes.forEach { box ->
                box.background = if (isError) {
                    GradientDrawable().apply {
                        cornerRadius = 16.dp().toFloat()
                        setColor(Color.parseColor(if (dark) "#33EF4444" else "#26EF4444"))
                        setStroke(1.5f.toInt().dp().coerceAtLeast(2), Color.parseColor("#EF4444"))
                    }
                } else if (box.hasFocus()) glassHighlight(16f) else glass(16f)
            }
            if (isError) shake(wrap)
        }

        return Triple(wrap, { boxes.joinToString("") { it.text.toString() } }, setError)
    }

    private fun shake(v: View) {
        val a = android.view.animation.TranslateAnimation(-12f, 12f, 0f, 0f)
        a.duration = 60
        a.repeatCount = 3
        a.repeatMode = android.view.animation.Animation.REVERSE
        v.startAnimation(a)
    }

    private fun tile(label: String, value: String, selected: Boolean, onClick: (() -> Unit)? = null): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10.dp(), 16.dp(), 10.dp(), 16.dp())
            elevation = 0f

            val topCol = if (selected) Color.parseColor(if (dark) "#D4BCFF" else "#6E4EE0")
                         else Color.parseColor(if (dark) "#B8241D3B" else "#D9FFFFFF")
            val botCol = if (selected) Color.parseColor(if (dark) "#B392F7" else "#5B3CC4")
                         else Color.parseColor(if (dark) "#8C171326" else "#8CFFFFFF")

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(topCol, botCol)
            ).apply {
                cornerRadius = 24.dp().toFloat()
                setStroke(1.dp(), if (selected) Color.parseColor(if (dark) "#73C4A7FF" else "#E6FFFFFF") else stroke)
            }

            addView(View(this@ListActivity).apply {
                background = GradientDrawable().apply {
                    cornerRadius = 10.dp().toFloat()
                    setColor(Color.parseColor(if (selected) "#33FFFFFF" else "#66FFFFFF"))
                }
            }, LinearLayout.LayoutParams(-1, 3.dp()).apply { bottomMargin = 8.dp() })

            addView(TextView(this@ListActivity).apply {
                text = value
                textSize = 22f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (selected) Color.WHITE else textMain)
            })
            addView(TextView(this@ListActivity).apply {
                text = label
                textSize = 11.5f
                setTextColor(if (selected) Color.WHITE else textSub)
                gravity = Gravity.CENTER
            })

            if (onClick != null) setOnClickListener { onClick() }
    }

    private fun nowHHMM(): String {
        val c = java.util.Calendar.getInstance()
        return "%02d:%02d".format(c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE))
    }

    private fun dotRow(on: Boolean, label: String, value: String, blink: Boolean = false): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, 7.dp(), 0, 7.dp())

        val dot = TextView(this@ListActivity).apply {
            text = "\u25CF"
            textSize = 12f
            setTextColor(Color.parseColor(if (on) "#22C55E" else "#EF4444"))
            setPadding(0, 0, 8.dp(), 0)
        }
        addView(dot)

        if (blink) {
            val anim = android.animation.ObjectAnimator.ofFloat(dot, "alpha", 1f, 0.15f)
            anim.duration = 550
            anim.repeatCount = android.animation.ValueAnimator.INFINITE
            anim.repeatMode = android.animation.ValueAnimator.REVERSE
            anim.start()
        }

        addView(TextView(this@ListActivity).apply {
            text = label
            textSize = 14f
            setTextColor(textSub)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        addView(TextView(this@ListActivity).apply {
            text = value
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        })
    }

    private fun row(label: String, value: String): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 11.dp(), 0, 11.dp())

            addView(TextView(this@ListActivity).apply {
                text = label
                textSize = 14f
                setTextColor(textSub)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
            addView(TextView(this@ListActivity).apply {
                text = if (value.isBlank()) "\u2014" else value
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textMain)
            })
        }

        wrap.addView(r)
        wrap.addView(View(this).apply { setBackgroundColor(divider) },
            LinearLayout.LayoutParams(-1, 1.dp()))

        return wrap
    }

    private fun spinner(items: List<String>, selected: String, onChange: (String) -> Unit): Spinner = Spinner(this).apply {
            adapter = object : ArrayAdapter<String>(this@ListActivity,
                android.R.layout.simple_spinner_item, items) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.setTextColor(textMain)
                    v.textSize = 14f
                    return v
                }
            }
            setSelection(items.indexOf(selected).coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                    onChange(items[pos])
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
	}
		
    private fun todayCode(): String {
        val c = java.util.Calendar.getInstance()
        return when (c.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.MONDAY -> "MON"
            java.util.Calendar.TUESDAY -> "TUE"
            java.util.Calendar.WEDNESDAY -> "WED"
            java.util.Calendar.THURSDAY -> "THU"
            java.util.Calendar.FRIDAY -> "FRI"
            java.util.Calendar.SATURDAY -> "SAT"
            else -> "SUN"
        }
    }

    private fun loadTimetable() {
        val day = todayCode()

        Thread {
            try {
                val req = Request.Builder().url("$baseUrl/api/timetable?day=$day").build()
                OkHttpClient().newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""
                    if (s.isEmpty()) return@use

                    val j = JSONObject(s)
                    prefs.edit().putString("teacher_timetable", s).apply()
                    runOnUiThread {
                        timetable = j.optJSONArray("classes")
                        if (activeTab == 0) render()
                    }
                }
            } catch (e: Exception) {
                val cached = prefs.getString("teacher_timetable", null)
                if (cached != null) {
                    runOnUiThread {
                        timetable = JSONObject(cached).optJSONArray("classes")
                        if (activeTab == 0) render()
                    }
                }
            }
        }.start()
    }

    // ---------------- render ----------------

    private fun render() {
        val tj = prefs.getString("teacher_json", null)
        if (tj != null) {
            val t = JSONObject(tj)
            headerName.text = t.optString("name", "Teacher")
            headerSub.text = "ID ${t.optString("tid", "")} • ${t.optString("type", "")}"
        }

        headerDot.setTextColor(Color.parseColor(if (online) "#22C55E" else "#F59E0B"))

        val tabs = listOf(tabAttendance, tabProfile)
        tabs.forEachIndexed { i, t ->
            val on = i == activeTab
            t.setTextColor(if (on) accent else textSub)
            t.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
            t.background = if (on) glassHighlight(50f) else null
        }

        content.removeAllViews()

        if (activeTab == 0) renderAttendance() else renderProfile()
    }

    private fun renderAttendance() {
        val tidNum = prefs.getString("tid", "")?.toIntOrNull() ?: 0
        val tc = card()
        tc.addView(title("Today's Classes"))

        var clsShown = 0
        val cls = timetable
        if (cls != null) {
            for (i in 0 until cls.length()) {
                val c = cls.getJSONObject(i)
                if (c.optInt("teacherId") != tidNum) continue

                val now = nowHHMM()
                val running = now >= c.optString("start") && now < c.optString("end")
				
                tc.addView(dotRow(running, "${c.optString("start")} - ${c.optString("end")}",
                    "${c.optString("batch")} • ${c.optString("subject")}", blink = running))
                clsShown++
            }
        }

        if (clsShown == 0) {
            tc.addView(TextView(this).apply {
                text = "No class today"
                textSize = 13f
                setTextColor(textSub)
            })
        }

        content.addView(tc, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10.dp() })

        val filterCard = card()
        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        filterRow.addView(spinner(listOf("ALL", "BCA", "BBA", "MCA", "MBA"), selCourse) {
            if (it != selCourse) { selCourse = it; loadList() }
        }, LinearLayout.LayoutParams(0, -2, 1f))

        filterRow.addView(spinner(listOf("ALL", "1", "2", "3", "4", "5", "6", "7", "8"), selSem) {
            if (it != selSem) { selSem = it; loadList() }
        }, LinearLayout.LayoutParams(0, -2, 1f))

        filterRow.addView(spinner(listOf("ALL", "1.1", "1.2", "2.1", "2.2", "2.3", "SM/NR", "3.1", "3.2"), selBatch) {
            if (it != selBatch) { selBatch = it; loadList() }
        }, LinearLayout.LayoutParams(0, -2, 1f))

        filterCard.addView(filterRow)
        content.addView(filterCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10.dp() })

        val arr = studentsJson?.optJSONArray("students")
        var total = 0
        var marked = 0
        var requests = 0

        if (arr != null) {
            total = arr.length()
            for (i in 0 until arr.length()) {
                val s = arr.getJSONObject(i)
                if (s.optInt("cnt") > 0) marked++
                if (s.optBoolean("pending")) requests++
            }
        }

        val tileRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        tileRow.addView(tile("Total", total.toString(), !onlyMarked) {
            if (onlyMarked) { onlyMarked = false; render() }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 8.dp() })

        tileRow.addView(tile("Marked Today", marked.toString(), onlyMarked) {
            onlyMarked = !onlyMarked
            render()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 8.dp() })

        tileRow.addView(tile("Requests", requests.toString(), false) {
            startActivity(Intent(this, RequestsActivity::class.java))
        }, LinearLayout.LayoutParams(0, -2, 1f))

        content.addView(tileRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })

        checks.clear()
        val listCard = card()
        listCard.addView(title(if (onlyMarked) "Marked Today" else "Students"))

        var shownCount = 0

        if (arr != null) {
            for (i in 0 until arr.length()) {
                val s = arr.getJSONObject(i)
                if (onlyMarked && s.optInt("cnt") == 0) continue

                val roll = s.optInt("roll")
                val done = s.optBoolean("done")

                val cb = CheckBox(this).apply {
                    text = "${s.optInt("batchRoll")}  ${s.optString("name")}   ${s.optInt("cnt")}/5"
                    isEnabled = !done
                    setTextColor(if (done) textSub else textMain)
                    setTextSize(14f)
                }
                listCard.addView(cb)
                checks.add(roll to cb)
                shownCount++
            }
        }

        if (shownCount == 0) {
            listCard.addView(TextView(this).apply {
                text = "No students"
                textSize = 13f
                setTextColor(textSub)
            })
        }

        content.addView(listCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })

        content.addView(glassBtn2("Mark Last Class") { copyLastClass() },
            LinearLayout.LayoutParams(-1, 50.dp()))
			
        content.addView(glassBtn("Mark Present") { markSelected() },
            LinearLayout.LayoutParams(-1, 50.dp()).apply { topMargin = 10.dp() })
    }

    private fun renderProfile() {
        val tj = prefs.getString("teacher_json", null)
        if (tj == null) {
            content.addView(card().apply { addView(title("No profile data")) })
            return
        }

        val t = JSONObject(tj)

        val c = card()
        c.addView(title("Profile"))
        c.addView(row("Teacher ID", t.optString("tid", "-")))
        c.addView(row("Name", t.optString("name", "-")))
        c.addView(row("Mobile", t.optString("mobile", "-")))
        c.addView(row("Email", t.optString("email", "-")))
        c.addView(row("Gender", t.optString("gender", "-")))
        c.addView(row("Type", t.optString("type", "-")))
        c.addView(row("Subjects", t.optString("subjects", "-")))
        c.addView(row("Attendance", t.optString("attendance", "0")))
        c.addView(row("Salary", "₹${"%.0f".format(t.optDouble("salary", 0.0))}"))

        content.addView(c, LinearLayout.LayoutParams(-1, -2))

        content.addView(glassBtn("Change PIN") { showPinDialog() },
            LinearLayout.LayoutParams(-1, 50.dp()).apply { topMargin = 12.dp() })
    }

    // ---------------- change PIN ----------------

    private fun showPinDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22.dp(), 22.dp(), 22.dp(), 20.dp())
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor(if (dark) "#F21C172E" else "#FAFFFFFF"),
                    Color.parseColor(if (dark) "#F2120E1F" else "#F2F4EEFF")
                )
            ).apply {
                cornerRadius = 26.dp().toFloat()
                setStroke(1.dp(), Color.parseColor(if (dark) "#66C4A7FF" else "#FFFFFFFF"))
            }
        }

        container.addView(TextView(this).apply {
            text = "Change PIN"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        })

        container.addView(TextView(this).apply {
            text = "Enter your current 4-digit PIN and choose a new one"
            textSize = 12.5f
            setTextColor(textSub)
            setPadding(0, 4.dp(), 0, 18.dp())
        })

        val (oldRow, getOld, setOldErr) = digitBoxes(4)
        val (newRow, getNew, setNewErr) = digitBoxes(4)

        container.addView(TextView(this).apply {
            text = "CURRENT PIN"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textSub)
            setPadding(0, 0, 0, 8.dp())
        })
        container.addView(oldRow)

        container.addView(TextView(this).apply {
            text = "NEW PIN"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textSub)
            setPadding(0, 16.dp(), 0, 8.dp())
        })
        container.addView(newRow)

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(container)
            .create()

        dialog.window?.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        )

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 22.dp(), 0, 0)
        }

        val btnCancel = glassBtn2("Cancel") { dialog.dismiss() }
        val btnSave = glassBtn("Update PIN") {
            val oldPin = getOld()
            val newPin = getNew()

            setOldErr(oldPin.length < 4)
            setNewErr(newPin.length < 4)
            if (oldPin.length < 4 || newPin.length < 4) return@glassBtn

            Thread {
                try {
                    val body = FormBody.Builder()
                        .add("tid", prefs.getString("tid", "") ?: "")
                        .add("pin", prefs.getString("token", "") ?: "")
                        .add("oldpin", oldPin)
                        .add("newpin", newPin)
                        .build()

                    val req = Request.Builder().url("$baseUrl/api/teacher/change-pin").post(body).build()

                    OkHttpClient().newCall(req).execute().use { res ->
                        val j = JSONObject(res.body?.string() ?: "{}")
                        runOnUiThread {
                            if (j.optBoolean("ok")) {
                                Toast.makeText(this, "PIN updated", Toast.LENGTH_SHORT).show()
                                dialog.dismiss()
                            } else {
                                setOldErr(true)
                                Toast.makeText(this, j.optString("error"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                }
            }.start()
        }

        btnRow.addView(btnCancel, LinearLayout.LayoutParams(0, 48.dp(), 1f).apply { marginEnd = 8.dp() })
        btnRow.addView(btnSave, LinearLayout.LayoutParams(0, 48.dp(), 1.2f))
        container.addView(btnRow)

        dialog.show()
        oldRow.getChildAt(0)?.requestFocus()
    }

    // ---------------- network ----------------

    private fun loadList() {
        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""

        Thread {
            try {
                val body = FormBody.Builder()
                    .add("tid", tid).add("pin", token)
                    .add("course", selCourse).add("sem", selSem).add("batch", selBatch)
                    .build()

                val req = Request.Builder().url("$baseUrl/api/list").post(body).build()

                val client = OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()

                client.newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""

                    if (s.isNotEmpty()) {
                        val j = JSONObject(s)
                        runOnUiThread {
                            online = true

                            if (j.optBoolean("ok")) {
                                prefs.edit().putString("teacher_students", j.toString()).apply()
                                studentsJson = j
                                if (activeTab == 0) render()
                            } else {
                                Toast.makeText(this, j.optString("error"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                online = false
                runOnUiThread {
                    val cached = prefs.getString("teacher_students", null)
                    if (cached != null) {
                        studentsJson = JSONObject(cached)
                        render()
                    }
                    Toast.makeText(this, "Offline - saved data", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun copyLastClass() {
        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""

        Thread {
            try {
                val req = Request.Builder()
                    .url("$baseUrl/api/last-class?tid=$tid&pin=$token")
                    .build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""
                    if (s.isEmpty()) return@use

                    val j = JSONObject(s)
                    val rolls = j.optJSONArray("rolls")

                    if (rolls == null || rolls.length() == 0) {
                        runOnUiThread { Toast.makeText(this, "Last class me koi present nahi", Toast.LENGTH_SHORT).show() }
                        return@use
                    }

                    val b = FormBody.Builder().add("tid", tid).add("pin", token)
                    for (i in 0 until rolls.length()) b.add("r", rolls.optInt(i).toString())

                    val req2 = Request.Builder().url("$baseUrl/api/mark").post(b.build()).build()

                    OkHttpClient().newCall(req2).execute().use { res2 ->
                        val s2 = res2.body?.string() ?: ""
                        if (s2.isEmpty()) return@use

                        val j2 = JSONObject(s2)
                        runOnUiThread {
                            Toast.makeText(this, "Marked ${j2.optInt("marked")}, blocked ${j2.optInt("blocked")}", Toast.LENGTH_LONG).show()
                            loadList()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun markSelected() {
        val picked = checks.filter { it.second.isChecked }.map { it.first }

        if (picked.isEmpty()) {
            Toast.makeText(this, "Select students", Toast.LENGTH_SHORT).show()
            return
        }

        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""

        Thread {
            try {
                val b = FormBody.Builder().add("tid", tid).add("pin", token)
                picked.forEach { b.add("r", it.toString()) }

                val req = Request.Builder().url("$baseUrl/api/mark").post(b.build()).build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""
                    if (s.isEmpty()) return@use

                    val j = JSONObject(s)
                    runOnUiThread {
                        Toast.makeText(this, "Marked ${j.optInt("marked")}, blocked ${j.optInt("blocked")}", Toast.LENGTH_LONG).show()
                        loadList()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val pingRunnable = object : Runnable {
        override fun run() {
            pingServer()
            handler.postDelayed(this, 10000)
        }
    }

    private fun startPing() {
        handler.removeCallbacks(pingRunnable)
        handler.post(pingRunnable)
    }

    private fun pingServer() {
        Thread {
            try {
                val req = Request.Builder().url("$baseUrl/api/ping").build()
                OkHttpClient().newCall(req).execute().use { res ->
                    val ok = res.code == 200
                    runOnUiThread {
                        if (online != ok) {
                            online = ok
                            headerDot.setTextColor(Color.parseColor(if (online) "#22C55E" else "#F59E0B"))
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (online) {
                        online = false
                        headerDot.setTextColor(Color.parseColor("#F59E0B"))
                    }
                }
            }
        }.start()
    }

    private var currentBlurRadius = 0f
    private var blurAnimator: android.animation.ValueAnimator? = null

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val rootView = window.decorView.findViewById<View>(android.R.id.content) ?: return
            val targetRadius = if (hasFocus) 0f else 45f

            blurAnimator?.cancel()
            blurAnimator = android.animation.ValueAnimator.ofFloat(currentBlurRadius, targetRadius).apply {
                duration = if (hasFocus) 200L else 280L
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener { anim ->
                    val r = anim.animatedValue as Float
                    currentBlurRadius = r
                    rootView.setRenderEffect(
                        if (r <= 0.5f) null
                        else android.graphics.RenderEffect.createBlurEffect(
                            r, r, android.graphics.Shader.TileMode.CLAMP
                        )
                    )
                }
                start()
            }
        }
    }

    override fun onDestroy() {
        blurAnimator?.cancel()
        handler.removeCallbacks(pingRunnable)
        super.onDestroy()
    }
}