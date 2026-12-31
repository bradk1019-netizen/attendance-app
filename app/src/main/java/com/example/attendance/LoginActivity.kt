package com.example.attendance

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.content.res.ColorStateList
import com.google.android.material.button.MaterialButton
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

    // ---------------- theme colours (charcoal-purple + lavender glass) ----------------

    private val bgTop    get() = Color.parseColor(if (dark) "#0A090F" else "#5E4795")
    private val bgMid    get() = Color.parseColor(if (dark) "#16102B" else "#B9AEDC")
    private val bgBot    get() = Color.parseColor(if (dark) "#2B1F53" else "#DDD5F3")

    private val cardBg   get() = Color.parseColor(if (dark) "#CC2B1F53" else "#CCDDD5F3")
    private val stroke   get() = Color.parseColor(if (dark) "#669F8CFF" else "#999F9DBE")

    private val textMain get() = Color.parseColor(if (dark) "#F3EEFF" else "#2A2140")
    private val textSub  get() = Color.parseColor(if (dark) "#B8AEDB" else "#4A4468")
    private val accent   get() = Color.parseColor(if (dark) "#C4A7FF" else "#5E4795")
    private val btnBg    get() = Color.parseColor(if (dark) "#7C5CE0" else "#5E4795")


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        dark = prefs.getString("dark", "0") == "1"

        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(bgTop, bgMid, bgBot)
            )
        }

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dp(), 24.dp(), 24.dp(), 24.dp())
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22.dp(), 26.dp(), 22.dp(), 26.dp())
            background = GradientDrawable().apply {
                cornerRadius = 22.dp().toFloat()
                setColor(cardBg)
                setStroke(1.dp(), stroke)
            }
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
            textSize = 18f
            setPadding(10.dp(), 4.dp(), 4.dp(), 4.dp())
            setTextColor(accent)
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
            hint = "Mobile last 4"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
            setHintTextColor(ColorStateList.valueOf(textSub))
            setBoxStrokeColorStateList(ColorStateList.valueOf(textSub))
        }
        val mob = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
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

        card.addView(roleRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18.dp() })
        card.addView(tidLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(pinLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(rollLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(mobLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        card.addView(btnLogin, LinearLayout.LayoutParams(-1, 52.dp()))

        screen.addView(card, LinearLayout.LayoutParams(-1, -2))
        root.addView(screen)
        setContentView(root)

        fun applyRole() {
            tidLayout.visibility  = if (isTeacher) View.VISIBLE else View.GONE
            pinLayout.visibility  = if (isTeacher) View.VISIBLE else View.GONE
            rollLayout.visibility = if (isTeacher) View.GONE    else View.VISIBLE
            mobLayout.visibility  = if (isTeacher) View.GONE    else View.VISIBLE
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
                val mobStr  = mob.text.toString().trim()

                val body = FormBody.Builder().add("roll", rollStr).add("mob", mobStr).build()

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
                                        .putString("student_mob", mobStr)
                                        .putString("student_$rollStr", j.toString())
                                        .apply()
                                    startActivity(Intent(this, StudentActivity::class.java))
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
        }
    }
}
