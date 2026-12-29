package com.example.attendance

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class RequestsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        val url   = prefs.getString("url", "")!!
        val tid   = prefs.getString("tid", "")!!
        val token = prefs.getString("token", "")!!

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 60, 30, 30)
        }
        val scroll = ScrollView(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(box)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        Thread {
            try {
                val req = Request.Builder().url("$url/api/requests?tid=$tid&pin=$token").build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val json = JSONObject(res.body!!.string())
                    val arr  = json.optJSONArray("requests")

                    runOnUiThread {
                        if (arr == null || arr.length() == 0) {
                            box.addView(TextView(this).apply { text = "No pending requests" })
                            return@runOnUiThread
                        }

                        for (i in 0 until arr.length()) {
                            val r = arr.getJSONObject(i)
                            val roll = r.getInt("roll")

                            val tv = TextView(this).apply {
                                text = "${r.getString("name")} ($roll)\n${r.getString("time")}"
                            }
                            val acc = Button(this).apply { text = "Accept" }
                            val rej = Button(this).apply { text = "Reject" }

                            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                            row.addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
                            row.addView(acc); row.addView(rej)
                            box.addView(row)

                            acc.setOnClickListener { act(roll, "accept", url, tid, token) }
                            rej.setOnClickListener { act(roll, "reject", url, tid, token) }
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun act(roll: Int, action: String, url: String, tid: String, token: String) {
        Thread {
            try {
                val b = FormBody.Builder()
                    .add("roll", roll.toString())
                    .add("tid", tid)
                    .add("pin", token)
                    .build()

                val req = Request.Builder().url("$url/$action").post(b).build()
                OkHttpClient().newCall(req).execute().close()

                runOnUiThread { recreate() }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }
}
