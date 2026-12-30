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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#F1F5F9")) }

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dp(), 24.dp(), 24.dp(), 24.dp())
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22.dp(), 26.dp(), 22.dp(), 26.dp())
            background = GradientDrawable().apply {
                cornerRadius = 18.dp().toFloat()
                setColor(Color.WHITE)
                setStroke(1.dp(), Color.parseColor("#E2E8F0"))
            }
        }

        card.addView(TextView(this).apply {
            text = "Arcade"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        })

        card.addView(TextView(this).apply {
            text = "Teacher | Student"
            textSize = 13f
            setTextColor(Color.parseColor("#64748B"))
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
            val dark = Color.parseColor("#1E293B")
            val light = Color.parseColor("#E2E8F0")

            btnTeacher.setBackgroundColor(if (isTeacher) dark else light)
            btnTeacher.setTextColor(if (isTeacher) Color.WHITE else Color.parseColor("#334155"))

            btnStudent.setBackgroundColor(if (!isTeacher) dark else light)
            btnStudent.setTextColor(if (!isTeacher) Color.WHITE else Color.parseColor("#334155"))
        }
        styleRole()

        val tidLayout = TextInputLayout(this).apply {
            hint = "Teacher ID"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
        }
        val tid = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#475569"))
        }
        tidLayout.addView(tid)

        val pinLayout = TextInputLayout(this).apply {
            hint = "PIN"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
        }
        val pin = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
			setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#475569"))
        }
        pinLayout.addView(pin)

        val rollLayout = TextInputLayout(this).apply {
            hint = "Roll Number"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
        }
        val roll = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
		    setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#475569"))
            setText(prefs.getString("student_roll", ""))
        }
        rollLayout.addView(roll)

        val mobLayout = TextInputLayout(this).apply {
            hint = "Mobile last 4"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(12f, 12f, 12f, 12f)
        }
        val mob = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(Color.parseColor("#0F172A"))
            setHintTextColor(Color.parseColor("#475569"))
        }
		mobLayout.addView(mob)  
		
        val btnLogin = MaterialButton(this).apply {
            text = "Login"
            textSize = 15f
            setBackgroundColor(Color.parseColor("#1E293B"))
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
                            val j = JSONObject(res.body!!.string())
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
                            val j = JSONObject(res.body!!.string())
                            runOnUiThread {
                                if (j.optBoolean("ok")) {
                                    prefs.edit()
                                        .putString("student_roll", rollStr)
                                        .putString("student_mob", mobStr)
                                        .putString("student_json", j.toString())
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
