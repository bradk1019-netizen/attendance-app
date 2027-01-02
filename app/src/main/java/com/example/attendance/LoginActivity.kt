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
import com.google.android.material.button.MaterialButton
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

    private fun digitBoxes(count: Int): Pair<LinearLayout, () -> String> {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val boxes = mutableListOf<EditText>()

        for (i in 0 until count) {
            val b = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                gravity = Gravity.CENTER
                textSize = 22f
                setTextColor(textMain)
                setHintTextColor(textSub)
                maxLines = 1
                filters = arrayOf(android.text.InputFilter.LengthFilter(1))
                background = glass(14f)
                setPadding(0, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, 52.dp(), 1f).apply {
                    marginStart = 6.dp(); marginEnd = 6.dp()
                }
            }

            b.addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) {
                    if (s != null && s.length == 1 && i < count - 1)
                        boxes[i + 1].requestFocus()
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
            row.addView(b)
        }

        return row to { boxes.joinToString("") { it.text.toString() } }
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
            background = glass(18f)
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

        val btnTeacher = MaterialButton(this).apply { text = "Teacher" }
        val btnStudent = MaterialButton(this).apply { text = "Student" }

        val roleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(btnTeacher, LinearLayout.LayoutParams(0, -2, 1f))
            addView(btnStudent, LinearLayout.LayoutParams(0, -2, 1f))
        }

        fun styleRole() {
            val on  = btnBg
            val off = if (dark) Color.parseColor("#22FFFFFF") else Color.parseColor("#E2E8F0")

            btnTeacher.setBackgroundColor(if (isTeacher) on else off)
            btnTeacher.setTextColor(if (isTeacher) Color.WHITE else textSub)

            btnStudent.setBackgroundColor(if (!isTeacher) on else off)
            btnStudent.setTextColor(if (!isTeacher) Color.WHITE else textSub)
        }
        styleRole()

        val tidLayout = TextInputLayout(this).apply {
            hint = "Teacher ID"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setBoxStrokeColorStateList(ColorStateList.valueOf(textSub))
        }
        val tid = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(textMain)
            setHintTextColor(ColorStateList.valueOf(textSub))
        }
        tidLayout.addView(tid)

        val pinLayout = TextInputLayout(this).apply {
            hint = "PIN"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setBoxStrokeColorStateList(ColorStateList.valueOf(textSub))
        }
        val pin = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setTextColor(textMain)
            setHintTextColor(ColorStateList.valueOf(textSub))
        }
        pinLayout.addView(pin)

        val rollLayout = TextInputLayout(this).apply {
            hint = "Roll Number"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setBoxStrokeColorStateList(ColorStateList.valueOf(textSub))
        }
        val roll = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(textMain)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setText(prefs.getString("student_roll", ""))
        }
        rollLayout.addView(roll)

        val mobLayout = TextInputLayout(this).apply {
            hint = "Password"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setBoxStrokeColorStateList(ColorStateList.valueOf(textSub))
        }
        val mob = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(textMain)
            setHintTextColor(ColorStateList.valueOf(textSub))
        }
        mobLayout.addView(mob)

        val btnLogin = MaterialButton(this).apply {
            text = "Login"
            textSize = 15f
            setBackgroundColor(btnBg)
            setTextColor(Color.WHITE)
        }

        val tvForgot = TextView(this).apply {
            text = "Forgot password?"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(accent)
            setPadding(0, 14.dp(), 0, 0)
            gravity = Gravity.CENTER
            setOnClickListener { showForgotDialog() }
        }

        card.addView(roleRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18.dp() })
        card.addView(tidLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(pinLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(rollLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(mobLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(btnLogin, LinearLayout.LayoutParams(-1, 52.dp()))
        card.addView(tvForgot)

        screen.addView(card, LinearLayout.LayoutParams(-1, -2))
        root.addView(screen)
        setContentView(root)

        fun applyRole() {
            tidLayout.visibility  = if (isTeacher) View.VISIBLE else View.GONE
            pinLayout.visibility  = if (isTeacher) View.VISIBLE else View.GONE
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
                val body = FormBody.Builder()
                    .add("tid", tid.text.toString())
                    .add("pin", pin.text.toString())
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

    private fun showForgotDialog() {
        val emailIn = EditText(this).apply { hint = "Registered email" }

        MaterialAlertDialogBuilder(this)
            .setTitle("Forgot Password")
            .setView(emailIn)
            .setPositiveButton("Send OTP") { _, _ ->
                val email = emailIn.text.toString().trim()
                if (email.isEmpty()) return@setPositiveButton

                Thread {
                    try {
                        val body = FormBody.Builder().add("email", email).build()
                        val req = Request.Builder().url("$baseUrl/api/student/forgot").post(body).build()

                        OkHttpClient().newCall(req).execute().use { res ->
                            val j = JSONObject(res.body?.string() ?: "{}")
                            runOnUiThread {
                                if (j.optBoolean("ok")) {
                                    Toast.makeText(this, "OTP sent to email", Toast.LENGTH_SHORT).show()
                                    showResetDialog(email)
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
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showResetDialog(email: String) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 0)
        }
        val (otpRow, getOtp) = digitBoxes(6)
        val (passRow, getPass) = digitBoxes(4)
        box.addView(TextView(this).apply { text = "OTP"; textSize = 12f; setTextColor(textSub); setPadding(0, 0, 0, 6.dp()) })
        box.addView(otpRow)
        box.addView(TextView(this).apply { text = "New password"; textSize = 12f; setTextColor(textSub); setPadding(0, 14.dp(), 0, 6.dp()) })
        box.addView(passRow)

        MaterialAlertDialogBuilder(this)
            .setTitle("Reset Password")
            .setView(box)
            .setPositiveButton("Reset") { _, _ ->
                val otp  = getOtp()
                val pass = getPass()

                Thread {
                    try {
                        val body = FormBody.Builder()
                            .add("email", email).add("otp", otp).add("password", pass)
                            .build()
                        val req = Request.Builder().url("$baseUrl/api/student/reset-password").post(body).build()

                        OkHttpClient().newCall(req).execute().use { res ->
                            val j = JSONObject(res.body?.string() ?: "{}")
                            runOnUiThread {
                                Toast.makeText(this,
                                    if (j.optBoolean("ok")) "Password updated" else j.optString("error"),
                                    Toast.LENGTH_SHORT).show()
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                    }
                }.start()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
