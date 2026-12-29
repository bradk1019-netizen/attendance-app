package com.example.attendance

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)

        val url = EditText(this).apply {
            hint = "Server URL"
            setText(prefs.getString("url", "https://desktop-9mp00ru.tail9646dc.ts.net"))
        }
        val tid = EditText(this).apply { hint = "Teacher ID" }
        val pin = EditText(this).apply { hint = "PIN" }
        val btn = Button(this).apply { text = "Login" }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 80, 40, 40)
            addView(url); addView(tid); addView(pin); addView(btn)
        }
        setContentView(layout)

        btn.setOnClickListener {
            val body = FormBody.Builder()
                .add("tid", tid.text.toString())
                .add("pin", pin.text.toString())
                .build()

            Thread {
                try {
                    val req = Request.Builder()
                        .url(url.text.toString() + "/api/login")
                        .post(body).build()

                    OkHttpClient().newCall(req).execute().use { res ->
                        val json = JSONObject(res.body!!.string())

                        if (json.optBoolean("ok")) {
                            prefs.edit()
                                .putString("url", url.text.toString())
                                .putString("tid", tid.text.toString())
                                .putString("token", json.getString("token"))
                                .apply()

                            runOnUiThread {
                                startActivity(Intent(this, ListActivity::class.java))
                                finish()
                            }
                        } else {
                            runOnUiThread {
                                Toast.makeText(this, json.optString("error"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        }
    }
}
