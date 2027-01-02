package com.example.attendance

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class LoginActivity : AppCompatActivity() {

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private val baseUrl = "https://desktop-9mp00ru.tail9646dc.ts.net"

    private var isTeacher = true
    private var dark = false

    // ---------------- theme colours (charcoal-purple + lavender glassglass) ----------------
    private val stroke   get() = Color.parseColor(if (dark) "#40C4A7FF" else "#E6FFFFFF")
    private val textMain get() = Color.parseColor(if (dark) "#F4F1FF" else "#161129")
    private val textSub  get() = Color.parseColor(if (dark) "#A89EC9" else "#585075")
    private val accent   get() = Color.parseColor(if (dark) "#C4A7FF" else "#5B3CC4")
    private val bgTop    get() = Color.parseColor(if (dark) "#09080E" else "#F6F2FF")
    private val bgMid    get() = Color.parseColor(if (dark) "#0F0C1B" else "#EEE8FD")
    private val bgBot    get() = Color.parseColor(if (dark) "#141024" else "#E6DDFC")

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

    private fun primaryPill(radius: Float): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(
            Color.parseColor(if (dark) "#D4BCFF" else "#6E4EE0"),
            Color.parseColor(if (dark) "#B392F7" else "#5B3CC4")
        )
    ).apply {
        cornerRadius = radius * resources.displayMetrics.density
        setStroke(1.dp(), Color.parseColor(if (dark) "#73C4A7FF" else "#E6FFFFFF"))
    }

    private fun glassBtn(text: String, onClick: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor(if (dark) "#161129" else "#FFFFFF"))
        gravity = Gravity.CENTER
        setPadding(0, 14.dp(), 0, 14.dp())
        elevation = 0f
        background = primaryPill(50f)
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
        background = glass(50f)
        setOnClickListener { onClick() }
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

    private fun digitBoxes(count: Int, showEye: Boolean = true): Triple<LinearLayout, () -> String, (Boolean) -> Unit> {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val boxes = mutableListOf<EditText>()
        var masked = showEye

        for (i in 0 until count) {
            val b = EditText(this).apply {
                inputType = if (showEye) {
                    InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                } else {
                    InputType.TYPE_CLASS_NUMBER
                }
                gravity = Gravity.CENTER
                textSize = if (count > 4) 17f else 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textMain)
                setHintTextColor(textSub)
                hint = "•"
                maxLines = 1
                isCursorVisible = false
                filters = arrayOf(android.text.InputFilter.LengthFilter(1))
                background = glass(14f)
                setPadding(0, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, 52.dp(), 1f).apply {
                    marginEnd = if (i == count - 1 && !showEye) 0 else 6.dp()
                }
            }

            b.setOnFocusChangeListener { _, hasFocus ->
                b.background = if (hasFocus) glassHighlight(14f) else glass(14f)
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

        if (showEye) {
            val eyeBtn = TextView(this).apply {
                text = "\uD83D\uDC41"
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(accent)
                background = glass(14f)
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
            wrap.addView(eyeBtn, LinearLayout.LayoutParams(42.dp(), 52.dp()))
        }

        val setError: (Boolean) -> Unit = { isError ->
            boxes.forEach { box ->
                box.background = if (isError) {
                    GradientDrawable().apply {
                        cornerRadius = 14.dp().toFloat()
                        setColor(Color.parseColor(if (dark) "#33EF4444" else "#26EF4444"))
                        setStroke(2, Color.parseColor("#EF4444"))
                    }
                } else if (box.hasFocus()) glassHighlight(14f) else glass(14f)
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        dark = prefs.getString("dark", "0") == "1"

        val token = prefs.getString("token", "") ?: ""
        val teacherJson = prefs.getString("teacher_json", null)

        if (token.isNotEmpty() && teacherJson != null) {
            startActivity(Intent(this, ListActivity::class.java))
            finish()
            return
        }

        val roll0 = prefs.getString("student_roll", "") ?: ""
        val cached0 = if (roll0.isEmpty()) null else prefs.getString("student_$roll0", null)

        if (cached0 != null) {
            startActivity(Intent(this, StudentActivity::class.java))
            finish()
            return
        }

        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(bgTop, bgMid, bgBot)
            )
        }

        ambientOrbs(root)

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dp(), 24.dp(), 24.dp(), 24.dp())
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22.dp(), 26.dp(), 22.dp(), 26.dp())
            elevation = 0f
            background = glass(24f)
        }

        // title row + theme button
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        titleRow.addView(TextView(this).apply {
            text = "Arcade"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        titleRow.addView(TextView(this).apply {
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
        })

        card.addView(titleRow)

        card.addView(TextView(this).apply {
            text = "Teacher | Student"
            textSize = 13f
            setTextColor(textSub)
            setPadding(0, 4.dp(), 0, 18.dp())
        })

        val btnTeacher = TextView(this).apply {
            text = "Teacher"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 11.dp(), 0, 11.dp())
        }
        val btnStudent = TextView(this).apply {
            text = "Student"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 11.dp(), 0, 11.dp())
        }

        val roleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(5.dp(), 5.dp(), 5.dp(), 5.dp())
            background = glass(50f)
            addView(btnTeacher, LinearLayout.LayoutParams(0, -2, 1f))
            addView(btnStudent, LinearLayout.LayoutParams(0, -2, 1f))
        }

        fun styleRole() {
            val selText = if (dark) Color.parseColor("#161129") else Color.WHITE

            btnTeacher.background = if (isTeacher) primaryPill(50f) else null
            btnTeacher.setTextColor(if (isTeacher) selText else textSub)
            btnTeacher.setTypeface(null, if (isTeacher) Typeface.BOLD else Typeface.NORMAL)

            btnStudent.background = if (!isTeacher) primaryPill(50f) else null
            btnStudent.setTextColor(if (!isTeacher) selText else textSub)
            btnStudent.setTypeface(null, if (!isTeacher) Typeface.BOLD else Typeface.NORMAL)
        }
        styleRole()

        fun styledInput(hintText: String): TextInputLayout = TextInputLayout(this).apply {
            hint = hintText
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(16.dp().toFloat(), 16.dp().toFloat(), 16.dp().toFloat(), 16.dp().toFloat())
            boxBackgroundColor = Color.parseColor(if (dark) "#4009080E" else "#80FFFFFF")
            setHintTextColor(ColorStateList.valueOf(textSub))
            defaultHintTextColor = ColorStateList.valueOf(textSub)
            setBoxStrokeColorStateList(ColorStateList.valueOf(Color.parseColor(if (dark) "#55C4A7FF" else "#995B3CC4")))
        }

        val tidLayout = styledInput("Teacher ID")
        val tid = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(textMain)
        }
        tidLayout.addView(tid)

        val pinLabel = TextView(this).apply {
            text = "4-DIGIT PIN"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textSub)
            setPadding(2.dp(), 2.dp(), 0, 6.dp())
        }
        val (pinRow, getPin, setPinErr) = digitBoxes(4)

        val rollLayout = styledInput("Roll Number")
        val roll = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(textMain)
            setText(prefs.getString("student_roll", ""))
        }
        rollLayout.addView(roll)

        val mobLayout = styledInput("Password")
        val mob = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(textMain)
        }
        mobLayout.addView(mob)

        val btnLogin = glassBtn("Sign In") {}

        val tvForgot = TextView(this).apply {
            text = "Forgot password?"
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(accent)
            setPadding(0, 16.dp(), 0, 0)
            gravity = Gravity.CENTER
            setOnClickListener { showForgotDialog() }
        }

        card.addView(roleRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20.dp() })
        card.addView(tidLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(pinLabel)
        card.addView(pinRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18.dp() })
        card.addView(rollLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(mobLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18.dp() })
        card.addView(btnLogin, LinearLayout.LayoutParams(-1, 52.dp()))
        card.addView(tvForgot)

        screen.addView(card, LinearLayout.LayoutParams(-1, -2))
        root.addView(screen)
        setContentView(root)

        fun applyRole() {
            tidLayout.visibility  = if (isTeacher) View.VISIBLE else View.GONE
            pinLabel.visibility   = if (isTeacher) View.VISIBLE else View.GONE
            pinRow.visibility     = if (isTeacher) View.VISIBLE else View.GONE
            rollLayout.visibility = if (isTeacher) View.GONE    else View.VISIBLE
            mobLayout.visibility  = if (isTeacher) View.GONE    else View.VISIBLE
            tvForgot.visibility   = if (isTeacher) View.GONE    else View.VISIBLE
            styleRole()
        }

        applyRole()

        btnTeacher.setOnClickListener { isTeacher = true;  applyRole() }
        btnStudent.setOnClickListener { isTeacher = false; applyRole() }

        btnLogin.setOnClickListener {
            if (isTeacher) {
                val pinStr = getPin()
                setPinErr(pinStr.length < 4)
                if (pinStr.length < 4) return@setOnClickListener

                val body = FormBody.Builder()
                    .add("tid", tid.text.toString())
                    .add("pin", pinStr)
                    .build()

                Thread {
                    try {
                        val req = Request.Builder().url("$baseUrl/api/login").post(body).build()
                        OkHttpClient().newCall(req).execute().use { res ->
                            val s = res.body?.string() ?: ""
                            if (s.isEmpty()) return@use

                            val j = JSONObject(s)
                            runOnUiThread {
                                if (j.optBoolean("ok")) {
                                    prefs.edit()
                                        .putString("url", baseUrl)
                                        .putString("tid", tid.text.toString())
                                        .putString("teacher_json", j.toString())
                                        .putString("token", j.getString("token"))
                                        .apply()
                                    startActivity(Intent(this, ListActivity::class.java))
                                } else {
                                    Toast.makeText(this, j.optString("error"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                    }
                }.start()
            } else {
                val rollStr = roll.text.toString().trim()
                val passStr = mob.text.toString().trim()

                val body = FormBody.Builder().add("roll", rollStr).add("password", passStr).build()

                Thread {
                    try {
                        val req = Request.Builder().url("$baseUrl/api/student").post(body).build()
                        OkHttpClient().newCall(req).execute().use { res ->
                            val s = res.body?.string() ?: ""
                            if (s.isEmpty()) return@use

                            val j = JSONObject(s)
                            runOnUiThread {
                                if (j.optBoolean("ok")) {
                                    prefs.edit()
                                        .putString("student_roll", rollStr)
                                        .putString("student_pass", passStr)
                                        .putString("student_$rollStr", j.toString())
                                        .apply()
                                    startActivity(Intent(this, StudentActivity::class.java))
                                } else {
                                    Toast.makeText(this, j.optString("error"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        val cached = prefs.getString("student_$rollStr", null)
                        runOnUiThread {
                            if (cached != null) {
                                prefs.edit().putString("student_roll", rollStr).apply()
                                startActivity(Intent(this, StudentActivity::class.java))
                            } else {
                                Toast.makeText(this, "Offline - no saved data", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }.start()
            }
        }
	}

    // ---------------- forgot password ----------------

    private fun modalCard(): LinearLayout = LinearLayout(this).apply {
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

    private fun showForgotDialog() {
        val container = modalCard()

        container.addView(TextView(this).apply {
            text = "Forgot Password"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        })

        container.addView(TextView(this).apply {
            text = "Enter your registered email to receive a 6-digit OTP"
            textSize = 12.5f
            setTextColor(textSub)
            setPadding(0, 4.dp(), 0, 18.dp())
        })

        val emailIn = EditText(this).apply {
            hint = "Registered email"
            inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            textSize = 15f
            setTextColor(textMain)
            setHintTextColor(textSub)
            setPadding(16.dp(), 14.dp(), 16.dp(), 14.dp())
            background = glass(16f)
            setOnFocusChangeListener { _, hasFocus ->
                background = if (hasFocus) glassHighlight(16f) else glass(16f)
            }
        }
        container.addView(emailIn, LinearLayout.LayoutParams(-1, -2))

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
        val btnSend = glassBtn("Send OTP") {
            val email = emailIn.text.toString().trim()
            if (email.isEmpty()) {
                emailIn.background = GradientDrawable().apply {
                    cornerRadius = 16.dp().toFloat()
                    setColor(Color.parseColor(if (dark) "#33EF4444" else "#26EF4444"))
                    setStroke(2, Color.parseColor("#EF4444"))
                }
                shake(emailIn)
                return@glassBtn
            }

            Thread {
                try {
                    val body = FormBody.Builder().add("email", email).build()
                    val req = Request.Builder().url("$baseUrl/api/student/forgot").post(body).build()

                    OkHttpClient().newCall(req).execute().use { res ->
                        val j = JSONObject(res.body?.string() ?: "{}")
                        runOnUiThread {
                            if (j.optBoolean("ok")) {
                                Toast.makeText(this, "OTP sent to email", Toast.LENGTH_SHORT).show()
                                dialog.dismiss()
                                showResetDialog(email)
                            } else {
                                shake(emailIn)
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
        btnRow.addView(btnSend, LinearLayout.LayoutParams(0, 48.dp(), 1.2f))
        container.addView(btnRow)

        dialog.show()
        emailIn.requestFocus()
    }

    private fun showResetDialog(email: String) {
        val container = modalCard()

        container.addView(TextView(this).apply {
            text = "Reset Password"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
        })

        container.addView(TextView(this).apply {
            text = "Enter the 6-digit OTP sent to $email"
            textSize = 12.5f
            setTextColor(textSub)
            setPadding(0, 4.dp(), 0, 18.dp())
        })

        val (otpRow, getOtp, setOtpErr) = digitBoxes(6, showEye = false)
        val (passRow, getPass, setPassErr) = digitBoxes(4, showEye = true)

        container.addView(TextView(this).apply {
            text = "6-DIGIT OTP"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textSub)
            setPadding(0, 0, 0, 8.dp())
        })
        container.addView(otpRow)

        container.addView(TextView(this).apply {
            text = "NEW 4-DIGIT PASSWORD"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textSub)
            setPadding(0, 16.dp(), 0, 8.dp())
        })
        container.addView(passRow)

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
        val btnReset = glassBtn("Reset") {
            val otp  = getOtp()
            val pass = getPass()

            setOtpErr(otp.length < 6)
            setPassErr(pass.length < 4)
            if (otp.length < 6 || pass.length < 4) return@glassBtn

            Thread {
                try {
                    val body = FormBody.Builder()
                        .add("email", email).add("otp", otp).add("password", pass)
                        .build()
                    val req = Request.Builder().url("$baseUrl/api/student/reset-password").post(body).build()

                    OkHttpClient().newCall(req).execute().use { res ->
                        val j = JSONObject(res.body?.string() ?: "{}")
                        runOnUiThread {
                            if (j.optBoolean("ok")) {
                                Toast.makeText(this, "Password updated", Toast.LENGTH_SHORT).show()
                                dialog.dismiss()
                            } else {
                                setOtpErr(true)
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
        btnRow.addView(btnReset, LinearLayout.LayoutParams(0, 48.dp(), 1.2f))
        container.addView(btnRow)

        dialog.show()
        otpRow.getChildAt(0)?.requestFocus()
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
        super.onDestroy()
    }
}

