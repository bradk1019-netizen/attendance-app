package com.example.attendance

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class RequestsActivity : AppCompatActivity() {

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
    private fun hex(c: String) = Color.parseColor(c)

    private val baseUrl = "https://desktop-9mp00ru.tail9646dc.ts.net"
    private val client = OkHttpClient()

    private val ink = "#0F172A"
    private val muted = "#64748B"
    private val brand = "#3730A3"

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var list: LinearLayout
    private lateinit var countText: TextView
    private lateinit var refreshBtn: TextView
    private lateinit var acceptAllBtn: MaterialButton

    private var selCourse = "ALL"
    private var selSem = "ALL"
    private var selBatch = "ALL"

    private var requestsJson: JSONObject? = null
    private var loading = false
    private val busy = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("app", Context.MODE_PRIVATE)

        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(hex("#EEF2FF"))
        }

        // Header: title, live count, refresh, filters
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 14.dp(), 16.dp(), 16.dp())
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(hex(brand), hex("#6D28D9"))
            ).apply {
                val r = 24.dp().toFloat()
                cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
            }
        }

        val titleRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label("Requests", 24f, "#FFFFFF", true))
        countText = label("", 13f, "#DDD6FE")
        titles.addView(countText)
        titleRow.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))

        refreshBtn = label("Refresh", 13f, brand, true).apply {
            setPadding(16.dp(), 10.dp(), 16.dp(), 10.dp())
            background = rounded("#FFFFFF", 20)
            setOnClickListener { loadRequests() }
        }
        titleRow.addView(refreshBtn)
        header.addView(titleRow)

        val filters = LinearLayout(this)
        addFilter(filters, "All courses", listOf("BCA", "BBA", "MCA", "MBA")) { selCourse = it }
        addFilter(filters, "All sems", (1..8).map { it.toString() }) { selSem = it }
        addFilter(filters, "All batches",
            listOf("1.1", "1.2", "2.1", "2.2", "2.3", "SM/NR", "3.1", "3.2")) { selBatch = it }
        header.addView(filters, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14.dp() })

        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 14.dp(), 16.dp(), 16.dp())
        }
        val scroll = ScrollView(this).apply { addView(list) }

        acceptAllBtn = button("Accept all", "#08704A", "#FFFFFF") { confirmAcceptAll() }

        screen.addView(header, LinearLayout.LayoutParams(-1, -2))
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        screen.addView(acceptAllBtn, LinearLayout.LayoutParams(-1, 56.dp()).apply {
            setMargins(16.dp(), 4.dp(), 16.dp(), 10.dp())
        })
        setContentView(screen)

        // Keeps content clear of system bars on edge-to-edge devices
        ViewCompat.setOnApplyWindowInsetsListener(screen) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            header.setPadding(16.dp(), 14.dp() + bars.top, 16.dp(), 16.dp())
            v.setPadding(bars.left, 0, bars.right, bars.bottom)
            insets
        }

        loadRequests()
    }

    private fun label(t: String, size: Float, color: String, bold: Boolean = false) =
        TextView(this).apply {
            text = t
            textSize = size
            setTextColor(hex(color))
            if (bold) setTypeface(null, Typeface.BOLD)
        }

    private fun rounded(color: String, radius: Int) = GradientDrawable().apply {
        cornerRadius = radius.dp().toFloat()
        setColor(hex(color))
    }

    private fun button(t: String, bg: String, fg: String, onClick: () -> Unit) =
        MaterialButton(this).apply {
            text = t
            isAllCaps = false
            textSize = 15f
            cornerRadius = 14.dp()
            backgroundTintList = ColorStateList.valueOf(hex(bg))
            setTextColor(hex(fg))
            setOnClickListener { onClick() }
        }

    // Filters are built once, so they keep their state when the list redraws
    private fun addFilter(row: LinearLayout, allLabel: String, values: List<String>,
                          onPick: (String) -> Unit) {
        val shownItems = listOf(allLabel) + values
        val spinner = Spinner(this).apply {
            background = rounded("#FFFFFF", 12)
            adapter = object : ArrayAdapter<String>(this@RequestsActivity,
                android.R.layout.simple_spinner_item, shownItems) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.text = "${getItem(position)} ▾"
                    v.setTextColor(hex(ink))
                    v.textSize = 13f
                    v.gravity = Gravity.CENTER
                    return v
                }
            }.apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    onPick(if (pos == 0) "ALL" else shownItems[pos])
                    render()
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        row.addView(spinner, LinearLayout.LayoutParams(0, 44.dp(), 1f).apply {
            marginStart = 3.dp()
            marginEnd = 3.dp()
        })
    }

    private fun filtered(): List<JSONObject> {
        val arr = requestsJson?.optJSONArray("requests") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.filter {
            (selCourse == "ALL" || it.optString("course") == selCourse) &&
            (selSem == "ALL" || it.optString("semester") == selSem) &&
            (selBatch == "ALL" || it.optString("batch") == selBatch)
        }
    }

    private fun render() {
        list.removeAllViews()
        val items = filtered()

        countText.text = when {
            loading -> "Loading…"
            requestsJson == null -> "Not loaded"
            else -> "${items.size} pending"
        }
        refreshBtn.isEnabled = !loading
        refreshBtn.alpha = if (loading) 0.5f else 1f

        acceptAllBtn.visibility = if (items.size > 1) View.VISIBLE else View.GONE
        acceptAllBtn.text = "Accept all ${items.size}"
        acceptAllBtn.isEnabled = busy.isEmpty() && !loading

        if (items.isEmpty()) {
            val msg = when {
                loading -> "Fetching requests…"
                requestsJson == null -> "Couldn’t load requests.\nTap Refresh to try again."
                else -> "All caught up 🎉\nNo pending requests for these filters."
            }
            list.addView(label(msg, 15f, muted).apply {
                gravity = Gravity.CENTER
                setPadding(0, 64.dp(), 0, 0)
            }, LinearLayout.LayoutParams(-1, -2))
            return
        }

        items.forEach { list.addView(requestCard(it),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() }) }
    }

    private fun requestCard(r: JSONObject): View {
        val roll = r.optInt("roll")
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 14.dp(), 16.dp(), 10.dp())
            background = rounded("#FFFFFF", 18)
            elevation = 2.dp().toFloat()
        }

        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(label(r.optInt("batchRoll").toString(), 18f, brand, true).apply {
            gravity = Gravity.CENTER
            background = rounded("#E0E7FF", 24)
        }, LinearLayout.LayoutParams(48.dp(), 48.dp()).apply { marginEnd = 12.dp() })

        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        info.addView(label(r.optString("name"), 16f, ink, true))
        info.addView(label("Roll $roll, batch ${r.optString("batch")}", 13f, muted))
        info.addView(label(r.optString("time"), 12f, muted))
        top.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(top)

        val buttons = LinearLayout(this)
        val reject = button("✕  Reject", "#FEE2E2", "#B02A1C") { act(listOf(roll), "reject") }
        val accept = button("✓  Accept", "#08704A", "#FFFFFF") { act(listOf(roll), "accept") }
        if (roll in busy) {
            listOf(reject, accept).forEach { it.isEnabled = false; it.alpha = 0.4f }
        }
        buttons.addView(reject, LinearLayout.LayoutParams(0, 52.dp(), 1f).apply { marginEnd = 10.dp() })
        buttons.addView(accept, LinearLayout.LayoutParams(0, 52.dp(), 1.4f))
        card.addView(buttons, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8.dp() })

        return card
    }

    private fun confirmAcceptAll() {
        val rolls = filtered().map { it.optInt("roll") }
        MaterialAlertDialogBuilder(this)
            .setTitle("Accept ${rolls.size} requests?")
            .setMessage("This accepts every request shown with the current filters.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Accept all") { _, _ -> act(rolls, "accept") }
            .show()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun loadRequests() {
        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""
        loading = true
        render()

        Thread {
            var result: JSONObject? = null
            var error: String? = null
            try {
                val req = Request.Builder().url("$baseUrl/api/requests?tid=$tid&pin=$token").build()
                client.newCall(req).execute().use { res ->
                    val j = JSONObject(res.body?.string() ?: "")
                    if (j.optBoolean("ok")) result = j else error = j.optString("error")
                }
            } catch (e: Exception) {
                error = "Couldn’t reach the server"
            }
            runOnUiThread {
                loading = false
                result?.let { requestsJson = it }
                error?.let { toast(it) }
                render()
            }
        }.start()
    }

    private fun act(rolls: List<Int>, action: String) {
        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""
        busy.addAll(rolls)
        render()

        Thread {
            var failed = 0
            for (roll in rolls) {
                try {
                    val body = FormBody.Builder()
                        .add("roll", roll.toString())
                        .add("tid", tid)
                        .add("pin", token)
                        .build()
                    val req = Request.Builder().url("$baseUrl/$action").post(body).build()
                    client.newCall(req).execute().use { if (!it.isSuccessful) failed++ }
                } catch (e: Exception) {
                    failed++
                }
            }
            runOnUiThread {
                busy.removeAll(rolls.toSet())
                if (failed > 0) toast("$failed of ${rolls.size} failed. Try again.")
                else toast(if (action == "accept") "Accepted" else "Rejected")
                loadRequests()
            }
        }.start()
    }
}