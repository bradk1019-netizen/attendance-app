package com.example.attendance

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class RequestsActivity : AppCompatActivity() {

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private val baseUrl = "https://desktop-9mp00ru.tail9646dc.ts.net"

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var content: LinearLayout

    private var selCourse = "ALL"
    private var selSem = "ALL"
    private var selBatch = "ALL"

    private var requestsJson: JSONObject? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("app", Context.MODE_PRIVATE)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#F1F5F9")) }
        val screen = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(16.dp(), 12.dp(), 16.dp(), 12.dp())
        }

        topBar.addView(TextView(this).apply {
            text = "Requests"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        topBar.addView(TextView(this).apply {
            text = "Refresh"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1D4ED8"))
            setPadding(12.dp(), 8.dp(), 12.dp(), 8.dp())
            setOnClickListener { loadRequests() }
        })

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 10.dp(), 16.dp(), 20.dp())
        }
        val scroll = ScrollView(this).apply { addView(content) }

        screen.addView(topBar, LinearLayout.LayoutParams(-1, -2))
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(screen)
        setContentView(root)

        render()
        loadRequests()
    }

    private fun spinner(items: List<String>, selected: String, onChange: (String) -> Unit): Spinner =
        Spinner(this).apply {
            adapter = object : ArrayAdapter<String>(this@RequestsActivity,
                android.R.layout.simple_spinner_item, items) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.setTextColor(Color.parseColor("#0F172A"))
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

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(16.dp(), 14.dp(), 16.dp(), 14.dp())
        background = GradientDrawable().apply {
            cornerRadius = 16.dp().toFloat()
            setColor(Color.parseColor("#CCFFFFFF"))
            setStroke(1.dp(), Color.parseColor("#E2E8F0"))
        }
    }

    private fun render() {
        content.removeAllViews()

        val filterRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        filterRow.addView(spinner(listOf("ALL", "BCA", "BBA", "MCA", "MBA"), selCourse) {
            if (it != selCourse) { selCourse = it; render() }
        }, LinearLayout.LayoutParams(0, -2, 1f))

        filterRow.addView(spinner(listOf("ALL", "1", "2", "3", "4", "5", "6", "7", "8"), selSem) {
            if (it != selSem) { selSem = it; render() }
        }, LinearLayout.LayoutParams(0, -2, 1f))

        filterRow.addView(spinner(listOf("ALL", "1.1", "1.2", "2.1", "2.2", "2.3", "SM/NR", "3.1", "3.2"), selBatch) {
            if (it != selBatch) { selBatch = it; render() }
        }, LinearLayout.LayoutParams(0, -2, 1f))

        content.addView(filterRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10.dp() })

        val arr = requestsJson?.optJSONArray("requests")
        var shown = 0

        if (arr != null) {
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)

                if (selCourse != "ALL" && r.optString("course") != selCourse) continue
                if (selSem != "ALL" && r.optString("semester") != selSem) continue
                if (selBatch != "ALL" && r.optString("batch") != selBatch) continue

                shown++

                val c = card()

                c.addView(TextView(this).apply {
                    text = "${r.optString("batch")}/${r.optInt("batchRoll")}  •  ${r.optString("name")} (${r.optInt("roll")})"
                    textSize = 14.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#0F172A"))
                })

                c.addView(TextView(this).apply {
                    text = r.optString("time")
                    textSize = 12.5f
                    setTextColor(Color.parseColor("#64748B"))
                    setPadding(0, 4.dp(), 0, 10.dp())
                })

                val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

                btnRow.addView(MaterialButton(this).apply {
                    text = "Accept"
                    setBackgroundColor(Color.parseColor("#08704A"))
                    setTextColor(Color.WHITE)
                    setOnClickListener { act(r.optInt("roll"), "accept") }
                }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 8.dp() })

                btnRow.addView(MaterialButton(this).apply {
                    text = "Reject"
                    setBackgroundColor(Color.parseColor("#B02A1C"))
                    setTextColor(Color.WHITE)
                    setOnClickListener { act(r.optInt("roll"), "reject") }
                }, LinearLayout.LayoutParams(0, -2, 1f))

                c.addView(btnRow)
                content.addView(c, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10.dp() })
            }
        }

        if (shown == 0) {
            content.addView(TextView(this).apply {
                text = "No pending requests"
                textSize = 14f
                setTextColor(Color.parseColor("#94A3B8"))
                setPadding(0, 20.dp(), 0, 0)
            })
        }
    }

    private fun loadRequests() {
        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""

        Thread {
            try {
                val req = Request.Builder().url("$baseUrl/api/requests?tid=$tid&pin=$token").build()
                OkHttpClient().newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""
                    if (s.isEmpty()) return@use

                    val j = JSONObject(s)
                    runOnUiThread {
                        if (j.optBoolean("ok")) {
                            requestsJson = j
                            render()
                        } else {
                            Toast.makeText(this, j.optString("error"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Offline", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun act(roll: Int, action: String) {
        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""

        Thread {
            try {
                val b = FormBody.Builder()
                    .add("roll", roll.toString())
                    .add("tid", tid)
                    .add("pin", token)
                    .build()

                val req = Request.Builder().url("$baseUrl/$action").post(b).build()
                OkHttpClient().newCall(req).execute().close()

                runOnUiThread { loadRequests() }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }
}
