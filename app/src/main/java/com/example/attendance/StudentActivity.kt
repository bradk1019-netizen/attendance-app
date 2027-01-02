package com.example.attendance
import android.content.Context
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class StudentActivity : AppCompatActivity() {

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

    private lateinit var loginScreen: LinearLayout
    private lateinit var dashboardScreen: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var headerName: TextView
    private lateinit var headerSub: TextView
    private lateinit var tabHome: TextView
    private lateinit var tabFees: TextView
    private lateinit var tabMe: TextView
    private lateinit var rollInput: TextInputEditText
    private lateinit var mobInput: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var headerDot: TextView
	
	private var online = false
    private var studentJson: JSONObject? = null
    private var timetable: JSONArray? = null
    private var activeTab = 0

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

        // ---------------- LOGIN ----------------
        loginScreen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dp(), 24.dp(), 24.dp(), 24.dp())
        }

        val loginCard = card().apply { setPadding(22.dp(), 26.dp(), 22.dp(), 26.dp()) }

        loginCard.addView(TextView(this).apply {
            text = "Student Portal"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        })

        loginCard.addView(TextView(this).apply {
            text = "Enter Password"
            textSize = 13f
            setTextColor(textSub)
            setPadding(0, 4.dp(), 0, 18.dp())
        })

        val rollLayout = TextInputLayout(this).apply {
            hint = "Roll Number"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setHintTextColor(ColorStateList.valueOf(textSub))
            setBoxStrokeColorStateList(ColorStateList.valueOf(textSub))
        }
        rollInput = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(textMain)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setText(prefs.getString("student_roll", ""))
        }
        rollLayout.addView(rollInput)

        val mobLayout = TextInputLayout(this).apply {
            hint = "Password"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setHintTextColor(ColorStateList.valueOf(textSub))
            setBoxStrokeColorStateList(ColorStateList.valueOf(textSub))
        }
        mobInput = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(textMain)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setText(prefs.getString("student_pass", ""))
        }
        mobLayout.addView(mobInput)

        btnLogin = MaterialButton(this).apply {
            text = "Login"
            textSize = 15f
            setBackgroundColor(btnBg)
            setTextColor(Color.WHITE)
        }

        loginCard.addView(rollLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        loginCard.addView(mobLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18.dp() })
        loginCard.addView(btnLogin, LinearLayout.LayoutParams(-1, 52.dp()))
        loginScreen.addView(loginCard, LinearLayout.LayoutParams(-1, -2))

        // ---------------- DASHBOARD ----------------
        dashboardScreen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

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
            gravity = Gravity.CENTER_VERTICAL
            setPadding(6.dp(), 6.dp(), 6.dp(), 6.dp())
            background = glass(50f)
        }
        tabHome = navTab("Home")
        tabFees = navTab("Fees")
        tabMe = navTab("Me")
        bottomNav.addView(tabHome, LinearLayout.LayoutParams(0, 44.dp(), 1f))
        bottomNav.addView(tabFees, LinearLayout.LayoutParams(0, 44.dp(), 1f))
        bottomNav.addView(tabMe, LinearLayout.LayoutParams(0, 44.dp(), 1f))

		dashboardScreen.addView(topBar, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = 16.dp(); marginEnd = 16.dp(); topMargin = 10.dp()
        })
        dashboardScreen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        dashboardScreen.addView(bottomNav, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = 16.dp(); marginEnd = 16.dp(); bottomMargin = 14.dp()
        })

        root.addView(loginScreen)
        root.addView(dashboardScreen)
        setContentView(root)

        // ---------------- ACTIONS ----------------
        btnLogin.setOnClickListener {
            val roll = rollInput.text.toString().trim()
            val mob  = mobInput.text.toString().trim()

            if (roll.isEmpty() || mob.isEmpty()) {
                Toast.makeText(this, "Enter roll number and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            btnLogin.text = "Signing in..."

            fetch(roll, mob) { j ->
                btnLogin.isEnabled = true
                btnLogin.text = "Login"

                if (j != null && j.optBoolean("ok")) {
                    prefs.edit()
                        .putString("student_roll", roll)
                        .putString("student_pass", mob)
                        .putString("student_$roll", j.toString())
                        .apply()

                    studentJson = j
                    showDashboard()
                } else {
                    val cached = prefs.getString("student_$roll", null)

                    if (cached != null) {
                        studentJson = JSONObject(cached)
                        showDashboard()
                        Toast.makeText(this, "Offline - saved data", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, j?.optString("error") ?: "Server se connect nahi hua", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        btnRefresh.setOnClickListener { refreshNow() }

        btnLogout.setOnClickListener {
            dashboardScreen.visibility = View.GONE
            loginScreen.visibility = View.VISIBLE
            mobInput.setText("")
        }

        tabHome.setOnClickListener { activeTab = 0; render() }
        tabFees.setOnClickListener { activeTab = 1; render() }
        tabMe.setOnClickListener   { activeTab = 2; render() }

        val lastRoll = prefs.getString("student_roll", "") ?: ""
        val cached = if (lastRoll.isEmpty()) null else prefs.getString("student_$lastRoll", null)

        if (cached != null) {
            studentJson = JSONObject(cached)
            showDashboard()
            refreshNow()
        }

        startPing()
    }

    // ---------------- glass helpers ----------------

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

    private fun dotRow(on: Boolean, label: String, value: String, blink: Boolean = false): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, 7.dp(), 0, 7.dp())

        val dot = TextView(this@StudentActivity).apply {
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

        addView(TextView(this@StudentActivity).apply {
            text = label
            textSize = 14f
            setTextColor(textSub)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        addView(TextView(this@StudentActivity).apply {
            text = value
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        })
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

    private fun row(label: String, value: String): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 11.dp(), 0, 11.dp())

            addView(TextView(this@StudentActivity).apply {
                text = label
                textSize = 14f
                setTextColor(textSub)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
            addView(TextView(this@StudentActivity).apply {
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

    private fun maskRow(label: String, value: String): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 11.dp(), 0, 11.dp())
        }

        row.addView(TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(textSub)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        val clean = value.trim()
        val masked = if (clean.length <= 4) clean else "X".repeat(clean.length - 4) + clean.takeLast(4)

        val valTv = TextView(this).apply {
            text = masked
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        }

        var visible = false

        val eye = TextView(this).apply {
            text = "\uD83D\uDC41"
            textSize = 16f
            setTextColor(textSub)
            setPadding(10.dp(), 0, 0, 0)
            setOnClickListener {
                visible = !visible
                valTv.text = if (visible) clean else masked
            }
        }

        row.addView(valTv)
        row.addView(eye)
        wrap.addView(row)
        wrap.addView(View(this).apply { setBackgroundColor(divider) },
            LinearLayout.LayoutParams(-1, 1.dp()))
        return wrap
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

    private fun nowHHMM(): String {
        val c = java.util.Calendar.getInstance()
        return "%02d:%02d".format(c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE))
    }

    // ---------------- network ----------------

    private fun fetch(roll: String, mob: String, done: (JSONObject?) -> Unit) {
        Thread {
            var result: JSONObject? = null

            try {
                val body = FormBody.Builder().add("roll", roll).add("password", mob).build()
                val req = Request.Builder().url("$baseUrl/api/student").post(body).build()

                val client = OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()

                client.newCall(req).execute().use { res ->
                    val s = res.body?.string()
                    if (s != null && s.isNotEmpty()) { result = JSONObject(s); online = true }
                }
            } catch (e: Exception) {
                result = null
                online = false
            }

            runOnUiThread { done(result) }
        }.start()
    }

    private fun loadTimetable(batch: String) {
        if (batch.isEmpty()) return
        val day  = todayCode()
        val roll = prefs.getString("student_roll", "") ?: ""

        Thread {
            try {
                val req = Request.Builder()
                    .url("$baseUrl/api/timetable?day=$day&batch=$batch&roll=$roll")
                    .build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""
                    if (s.isEmpty()) return@use

                    val j = JSONObject(s)
                    prefs.edit().putString("student_timetable", s).apply()
                    runOnUiThread {
                        timetable = j.optJSONArray("classes")
                        if (activeTab == 0) render()
                    }
                }
            } catch (e: Exception) {
                val cachedT = prefs.getString("student_timetable", null)
                if (cachedT != null) {
                    runOnUiThread {
                        timetable = JSONObject(cachedT).optJSONArray("classes")
                        if (activeTab == 0) render()
                    }
                }
            }
        }.start()
    }

    private fun refreshNow() {
        val roll = prefs.getString("student_roll", "") ?: ""
        val mob  = prefs.getString("student_pass", "") ?: ""
        if (roll.isEmpty() || mob.isEmpty()) return

        fetch(roll, mob) { j ->
            if (j != null && j.optBoolean("ok")) {
                prefs.edit().putString("student_$roll", j.toString()).apply()
                studentJson = j
                render()
                loadTimetable(j.optString("batch", ""))
            }
        }
    }

    private fun sendRequest() {
        val roll = prefs.getString("student_roll", "") ?: ""
        val mob  = prefs.getString("student_pass", "") ?: ""
        if (roll.isEmpty() || mob.isEmpty()) return

        Thread {
            try {
                val body = FormBody.Builder()
                    .add("roll", roll)
                    .add("password", mob)
                    .add("lat", "")
                    .add("lon", "")
                    .build()

                val req = Request.Builder().url("$baseUrl/api/student/request").post(body).build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val r = JSONObject(res.body?.string() ?: "{}")

                    runOnUiThread {
                        if (r.optBoolean("ok")) {
                            Toast.makeText(this,
                                if (r.optBoolean("already")) "Already requested" else "Request sent",
                                Toast.LENGTH_SHORT).show()
                            refreshNow()
                        } else {
                            Toast.makeText(this, r.optString("error"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun showDashboard() {
        loginScreen.visibility = View.GONE
        dashboardScreen.visibility = View.VISIBLE
        render()
        loadTimetable(studentJson?.optString("batch", "") ?: "")
        headerDot.setTextColor(Color.parseColor(if (online) "#22C55E" else "#F59E0B"))
    }

    // ---------------- render ----------------

    private fun render() {
        val j = studentJson ?: return

        headerName.text = j.optString("name", "Student")
        headerSub.text = "${j.optString("course", "")} • Sem ${j.optString("semester", "")}"

        val tabs = listOf(tabHome, tabFees, tabMe)
        tabs.forEachIndexed { i, t ->
            val on = i == activeTab
            t.setTextColor(if (on) accent else textSub)
            t.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
            t.background = if (on) glassHighlight(50f) else null
        }

        content.removeAllViews()

        when (activeTab) {
            0 -> renderHome(j)
            1 -> renderFees(j)
            2 -> renderMe(j)
        }
    }

    private fun renderHome(j: JSONObject) {
        val pct = j.optDouble("percentage", 0.0)
        val status = j.optString("status", "NONE")

        val c1 = card()
        c1.addView(title("Attendance"))
        c1.addView(row("Today", "${j.optInt("today")} / 5"))
        c1.addView(row("Overall", "${j.optInt("attendance")} / ${j.optInt("totalClasses")}"))
        c1.addView(row("Percentage", "%.1f%%".format(pct)))
        c1.addView(row("Request", status))

        val pending = status == "PENDING"
        val btnReq = MaterialButton(this).apply {
            text = if (pending) "Request Sent - wait" else "Request Attendance"
            isEnabled = !pending
            setBackgroundColor(if (pending) Color.parseColor("#94A3B8") else btnBg)
            setTextColor(Color.WHITE)
            setOnClickListener { sendRequest() }
        }
        c1.addView(btnReq, LinearLayout.LayoutParams(-1, 48.dp()).apply { topMargin = 10.dp() })

        content.addView(c1, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })

        val c2 = card()
        c2.addView(title("Student"))
        c2.addView(row("Roll", j.optString("roll", "-")))
        c2.addView(row("Batch", "${j.optString("batch", "")} / ${j.optString("batchRoll", "")}"))
        content.addView(c2, LinearLayout.LayoutParams(-1, -2))

        val tc = card()
        tc.addView(title("Today's Classes"))

        var clsShown = 0
        val cls = timetable
        if (cls != null) {
            for (i in 0 until cls.length()) {
                val c = cls.getJSONObject(i)

                val now = nowHHMM()
                val running = now >= c.optString("start") && now < c.optString("end")
                val present = c.optBoolean("present", false)

                tc.addView(dotRow(present, "${c.optString("start")} - ${c.optString("end")}",
                    "${c.optString("subject")} • ${c.optString("teacher")}", blink = running))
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

        content.addView(tc, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12.dp() })
    }

    private fun renderFees(j: JSONObject) {
        val c = card()
        c.addView(title("Fees"))
        c.addView(row("Total", "₹${"%.0f".format(j.optDouble("fees"))}"))
        c.addView(row("Paid", "₹${"%.0f".format(j.optDouble("paid"))}"))
        c.addView(row("Due", "₹${"%.0f".format(j.optDouble("due"))}"))
        c.addView(row("Backlog Due", "₹${"%.0f".format(j.optDouble("backlogDue"))}"))
        c.addView(row("Backlog Paid", "₹${"%.0f".format(j.optDouble("backlogPaid"))}"))
        content.addView(c, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })

        val tx = j.optJSONArray("transactions")
        val c2 = card()
        c2.addView(title("Transactions (${tx?.length() ?: 0})"))

        if (tx == null || tx.length() == 0) {
            c2.addView(TextView(this).apply {
                text = "No payments yet"
                textSize = 13f
                setTextColor(textSub)
            })
        } else {
            for (i in tx.length() - 1 downTo 0) {
                val t = tx.getJSONObject(i)

                val tc = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(14.dp(), 12.dp(), 14.dp(), 12.dp())
                    background = glass(16f)
                }

                tc.addView(TextView(this).apply {
                    text = "₹${"%.0f".format(t.optDouble("amount"))}  •  ${t.optString("status")}"
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(textMain)
                })

                tc.addView(row("Account", t.optString("account", "-")))
                tc.addView(row("Method", t.optString("method", "-")))
                tc.addView(row("Platform", t.optString("platform", "-")))
                tc.addView(row("Transaction ID", t.optString("txid", "-")))
                tc.addView(row("Fee Type", t.optString("feeType", "-")))
                tc.addView(row("Date", "${t.optString("date")}  ${t.optString("time")}"))

                c2.addView(tc, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10.dp() })
            }
        }
        content.addView(c2, LinearLayout.LayoutParams(-1, -2))
    }

    private fun showEditDialog() {
        val fields = listOf("mobile", "email", "address", "father", "mother", "gender")
        val labels = listOf("Mobile", "Email", "Address", "Father", "Mother", "Gender")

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
                setStroke(1.dp(), Color.parseColor(if (dark) "#73C4A7FF" else "#FFFFFFFF"))
            }
        }

        container.addView(TextView(this).apply {
            text = "Edit Profile"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        })

        container.addView(TextView(this).apply {
            text = "Select a detail to update and submit for approval"
            textSize = 12.5f
            setTextColor(textSub)
            setPadding(0, 4.dp(), 0, 18.dp())
        })

        container.addView(TextView(this).apply {
            text = "SELECT FIELD"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textSub)
            setPadding(0, 0, 0, 6.dp())
        })

        val spinWrap = FrameLayout(this).apply {
            setPadding(12.dp(), 4.dp(), 12.dp(), 4.dp())
            background = glass(16f)
        }
        val spin = Spinner(this).apply {
            adapter = object : ArrayAdapter<String>(
                this@StudentActivity,
                android.R.layout.simple_spinner_dropdown_item,
                labels
            ) {
                override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.setTextColor(textMain)
                    v.textSize = 14.5f
                    v.setTypeface(null, Typeface.BOLD)
                    return v
                }
            }
        }
        spinWrap.addView(spin, FrameLayout.LayoutParams(-1, 44.dp()))
        container.addView(spinWrap, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14.dp() })

        container.addView(TextView(this).apply {
            text = "NEW VALUE"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textSub)
            setPadding(0, 0, 0, 6.dp())
        })

        val input = EditText(this).apply {
            hint = "Enter new value"
            textSize = 15f
            setTextColor(textMain)
            setHintTextColor(textSub)
            setPadding(16.dp(), 14.dp(), 16.dp(), 14.dp())
            background = glass(16f)
            setOnFocusChangeListener { _, hasFocus ->
                background = if (hasFocus) glassHighlight(16f) else glass(16f)
            }
        }
        container.addView(input, LinearLayout.LayoutParams(-1, -2))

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
        val btnSend = glassBtn("Send Request") {
            val value = input.text.toString().trim()
            if (value.isEmpty()) {
                input.background = GradientDrawable().apply {
                    cornerRadius = 16.dp().toFloat()
                    setColor(Color.parseColor(if (dark) "#33EF4444" else "#26EF4444"))
                    setStroke(2, Color.parseColor("#EF4444"))
                }
                shake(input)
                return@glassBtn
            }
            sendEditRequest(fields[spin.selectedItemPosition], value)
            dialog.dismiss()
        }

        btnRow.addView(btnCancel, LinearLayout.LayoutParams(0, 48.dp(), 1f).apply { marginEnd = 8.dp() })
        btnRow.addView(btnSend, LinearLayout.LayoutParams(0, 48.dp(), 1.2f))
        container.addView(btnRow)

        dialog.show()
        input.requestFocus()
    }

    private fun sendEditRequest(field: String, value: String) {
        if (value.isEmpty()) {
            Toast.makeText(this, "Enter new value", Toast.LENGTH_SHORT).show()
            return
        }

        val uid = studentJson?.optInt("uid", 0) ?: 0
        val mob = prefs.getString("student_pass", "") ?: ""

        Thread {
            try {
                val body = FormBody.Builder()
                    .add("uid", uid.toString())
                    .add("password", mob)
                    .add("field", field).add("value", value)
                    .build()

                val req = Request.Builder().url("$baseUrl/api/student/edit-request").post(body).build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""
                    if (s.isEmpty()) return@use

                    val j = JSONObject(s)
                    runOnUiThread {
                        if (j.optBoolean("ok")) {
                            Toast.makeText(this, "Request sent", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, j.optString("error"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun renderMe(j: JSONObject) {
        val c = card()
        c.addView(title("Profile"))
        c.addView(row("UID", j.optString("uid", "-")))
        c.addView(maskRow("Mobile", j.optString("mob", "-")))
        c.addView(row("Email", j.optString("email", "-")))
        c.addView(row("Gender", j.optString("gender", "-")))
        c.addView(row("Father", j.optString("father", "-")))
        c.addView(row("Mother", j.optString("mother", "-")))
        c.addView(row("Address", j.optString("address", "-")))
        c.addView(maskRow("Aadhaar", j.optString("aadhaar", "-")))
        content.addView(c, LinearLayout.LayoutParams(-1, -2))

        content.addView(glassBtn("Edit Profile") { showEditDialog() },
            LinearLayout.LayoutParams(-1, 50.dp()).apply { topMargin = 12.dp() })

        content.addView(glassBtn2("Change Password") { showPasswordDialog() },
            LinearLayout.LayoutParams(-1, 52.dp()).apply { topMargin = 10.dp() })
	}

    // ---------------- change password ----------------

    private fun showPasswordDialog() {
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
                setStroke(1.dp(), Color.parseColor(if (dark) "#73C4A7FF" else "#FFFFFFFF"))
            }
        }

        container.addView(TextView(this).apply {
            text = "Change Password"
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
            val oldPass = getOld()
            val newPass = getNew()

            setOldErr(oldPass.length < 4)
            setNewErr(newPass.length < 4)
            if (oldPass.length < 4 || newPass.length < 4) return@glassBtn

            Thread {
                try {
                    val body = FormBody.Builder()
                        .add("roll", prefs.getString("student_roll", "") ?: "")
                        .add("old", oldPass)
                        .add("new", newPass)
                        .build()

                    val req = Request.Builder().url("$baseUrl/api/student/change-password").post(body).build()

                    OkHttpClient().newCall(req).execute().use { res ->
                        val j = JSONObject(res.body?.string() ?: "{}")
                        runOnUiThread {
                            if (j.optBoolean("ok")) {
                                prefs.edit().putString("student_pass", newPass).apply()
                                Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show()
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

    override fun onBackPressed() {
        if (dashboardScreen.visibility == View.VISIBLE) {
            dashboardScreen.visibility = View.GONE
            loginScreen.visibility = View.VISIBLE
        } else {
            super.onBackPressed()
        }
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
            val targetRadius = if (hasFocus) 0f else 65f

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