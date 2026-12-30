package com.example.attendance

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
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

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dp(), 24.dp(), 24.dp(), 24.dp())
        }

        val title = TextView(this).apply {
            text = "Attendance App"
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        val btnTeacher = MaterialButton(this).apply { text = "Teacher" }
        val btnStudent = MaterialButton(this).apply { text = "Student" }
        val roleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(btnTeacher, LinearLayout.LayoutParams(0, -2, 1f))
            addView(btnStudent, LinearLayout.LayoutParams(0, -2, 1f))
        }

        val tidLayout = TextInputLayout(this).apply { hint = "Teacher ID" }
        val tid = TextInputEditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER }
        tidLayout.addView(tid)

        val pinLayout = TextInputLayout(this).apply { hint = "PIN" }
        val pin = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        pinLayout.addView(pin)

        val rollLayout = TextInputLayout(this).apply { hint = "Roll Number" }
        val roll = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(prefs.getString("student_roll", ""))
        }
        rollLayout.addView(roll)

        val mobLayout = TextInputLayout(this).apply { hint = "Mobile last 4" }
        val mob = TextInputEditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER }
        mobLayout.addView(mob)

        val btnLogin = MaterialButton(this).apply { text = "Login" }

        root.addView(title)
        root.addView(roleRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16.dp() })
        root.addView(tidLayout, LinearLayout.LayoutParams(-1, -2))
        root.addView(pinLayout, LinearLayout.LayoutParams(-1, -2))
        root.addView(rollLayout, LinearLayout.LayoutParams(-1, -2))
        root.addView(mobLayout, LinearLayout.LayoutParams(-1, -2))
        root.addView(btnLogin, LinearLayout.LayoutParams(-1, 52.dp()))

        setContentView(root)

        fun applyRole() {
            tidLayout.visibility  = if (isTeacher) View.VISIBLE else View.GONE
            pinLayout.visibility  = if (isTeacher) View.VISIBLE else View.GONE
            rollLayout.visibility = if (isTeacher) View.GONE    else View.VISIBLE
            mobLayout.visibility  = if (isTeacher) View.GONE    else View.VISIBLE
            btnTeacher.isSelected = isTeacher
            btnStudent.isSelected = !isTeacher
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
