package com.example.attendance

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.net.Uri
import android.os.Build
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
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class RequestsActivity : AppCompatActivity() {

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private val baseUrl = "https://desktop-9mp00ru.tail9646dc.ts.net"

    private lateinit var prefs: SharedPreferences
    private lateinit var content: LinearLayout
    private var dark = false

    // ---------------- Liquid Glass Theme Tokens ----------------

    private val bgTop    get() = Color.parseColor(if (dark) "#09080E" else "#F6F2FF")
    private val bgMid    get() = Color.parseColor(if (dark) "#0F0C1B" else "#EEE8FD")
    private val bgBot    get() = Color.parseColor(if (dark) "#141024" else "#E6DDFC")

    private val stroke   get() = Color.parseColor(if (dark) "#40C4A7FF" else "#E6FFFFFF")
    private val divider  get() = Color.parseColor(if (dark) "#1FC4A7FF" else "#1A5B3CC4")

    private val textMain get() = Color.parseColor(if (dark) "#F4F1FF" else "#161129")
    private val textSub  get() = Color.parseColor(if (dark) "#A89EC9" else "#585075")
    private val accent   get() = Color.parseColor(if (dark) "#C4A7FF" else "#5B3CC4")

    private var selCourse = "ALL"
    private var selSem = "ALL"
    private var selBatch = "ALL"

    private var requestsJson: JSONObject? = null

    private val geoCache = ConcurrentHashMap<String, String>()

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

        val screen = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Floating 24dp Top Header
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16.dp(), 12.dp(), 14.dp(), 12.dp())
            background = glass(24f)
        }

        topBar.addView(TextView(this).apply {
            text = "Requests"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textMain)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        val btnTheme = TextView(this).apply {
            text = if (dark) "\u2600" else "\uD83C\uDF19"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = glassHighlight(18f)
            setOnClickListener {
                prefs.edit().putString("dark", if (dark) "0" else "1").apply()
                recreate()
            }
        }
        topBar.addView(btnTheme, LinearLayout.LayoutParams(36.dp(), 36.dp()).apply { marginEnd = 6.dp() })

        topBar.addView(TextView(this).apply {
            text = "Refresh"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(accent)
            setPadding(10.dp(), 8.dp(), 8.dp(), 8.dp())
            setOnClickListener { loadRequests() }
        })

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 10.dp(), 16.dp(), 20.dp())
        }

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(content)
        }

        screen.addView(topBar, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = 16.dp(); marginEnd = 16.dp(); topMargin = 10.dp()
        })
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(screen)
        setContentView(root)

        render()
        loadRequests()
    }

    // ---------------- Liquid Glass Helpers ----------------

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

    private fun actionPill(isAccept: Boolean): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(
            Color.parseColor(
                if (isAccept) (if (dark) "#3322C55E" else "#2616A34A")
                else (if (dark) "#33EF4444" else "#26DC2626")
            ),
            Color.parseColor(
                if (isAccept) (if (dark) "#1A22C55E" else "#1416A34A")
                else (if (dark) "#1AEF4444" else "#14DC2626")
            )
        )
    ).apply {
        cornerRadius = 50.dp().toFloat()
        setStroke(
            1.dp(),
            Color.parseColor(
                if (isAccept) (if (dark) "#664ADE80" else "#6616A34A")
                else (if (dark) "#66F87171" else "#66DC2626")
            )
        )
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            layer.setRenderEffect(
                android.graphics.RenderEffect.createBlurEffect(
                    65f, 65f, android.graphics.Shader.TileMode.CLAMP
                )
            )
        }

        root.addView(layer, FrameLayout.LayoutParams(-1, -1))
    }

    private fun spinner(items: List<String>, selected: String, onChange: (String) -> Unit): Spinner =
        Spinner(this).apply {
            adapter = object : ArrayAdapter<String>(
                this@RequestsActivity,
                android.R.layout.simple_spinner_item,
                items
            ) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.setTextColor(textMain)
                    v.textSize = 13.5f
                    v.setTypeface(null, Typeface.BOLD)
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
        setPadding(18.dp(), 16.dp(), 18.dp(), 16.dp())
        background = glass(24f)
        elevation = 0f
    }

    // ---------------- Geocoder Reverse Lookup ----------------

    private fun resolveAddress(latStr: String, lonStr: String, targetTv: TextView) {
        val key = "$latStr,$lonStr"

        geoCache[key]?.let { cached ->
            targetTv.text = "\uD83D\uDCCD $cached"
            return
        }

        val lat = latStr.toDoubleOrNull() ?: return
        val lon = lonStr.toDoubleOrNull() ?: return

        Thread {
            try {
                val geocoder = Geocoder(this, Locale.getDefault())

                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocation(lat, lon, 1)

                if (!list.isNullOrEmpty()) {
                    val addr = list[0]

                    val parts = listOfNotNull(
                        addr.featureName?.takeIf { it != addr.subThoroughfare && it.length > 2 },
                        addr.thoroughfare,
                        addr.subLocality,
                        addr.locality
                    ).distinct()

                    val readable = if (parts.isNotEmpty()) {
                        parts.take(2).joinToString(", ")
                    } else {
                        addr.getAddressLine(0) ?: key
                    }

                    geoCache[key] = readable

                    runOnUiThread {
                        targetTv.text = "\uD83D\uDCCD $readable"
                    }
                }
            } catch (_: Exception) {
                // Keep raw lat, lon fallback silently if offline or Geocoder unavailable
            }
        }.start()
    }

    // ---------------- Render ----------------

    private fun render() {
        content.removeAllViews()

        // 3-Way Filter Pill Card (Course, Sem, Batch)
        val filterCard = card().apply { setPadding(14.dp(), 10.dp(), 14.dp(), 10.dp()) }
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

        filterCard.addView(filterRow)
        content.addView(filterCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })

        val arr = requestsJson?.optJSONArray("requests")
        val filtered = mutableListOf<JSONObject>()

        if (arr != null) {
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                val course = r.optString("course", "")
                val semStr = r.optInt("semester", 0).toString()
                val batch = r.optString("batch", "")

                if (selCourse != "ALL" && course != selCourse) continue
                if (selSem != "ALL" && semStr != selSem) continue
                if (selBatch != "ALL" && batch != selBatch) continue

                filtered.add(r)
            }
        }

        // Accept All Pill Button (shown when 2 or more filtered requests are present)
        if (filtered.size >= 2) {
            val btnAcceptAll = TextView(this).apply {
                text = "\u2713 Accept All (${filtered.size})"
                textSize = 14.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (dark) Color.parseColor("#161129") else Color.WHITE)
                gravity = Gravity.CENTER
                background = primaryPill(50f)
                setOnClickListener {
                    isEnabled = false
                    text = "Accepting ${filtered.size}..."
                    acceptAll(filtered.map { it.optInt("roll") })
                }
            }
            content.addView(btnAcceptAll, LinearLayout.LayoutParams(-1, 48.dp()).apply {
                bottomMargin = 12.dp()
            })
        }

        for (r in filtered) {
            val roll = r.optInt("roll")
            val batchRoll = r.optInt("batchRoll")
            val name = r.optString("name", "Student")
            val reqTime = r.optString("time", "")
            val course = r.optString("course", "")
            val semStr = r.optInt("semester", 0).toString()
            val batch = r.optString("batch", "")
            val lat = r.optString("lat", "").trim()
            val lon = r.optString("lon", "").trim()

            val c = card()

            // Row 1: Student Name + Request Time
            val topInfo = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            topInfo.addView(TextView(this).apply {
                text = name
                textSize = 15.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textMain)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
            topInfo.addView(TextView(this).apply {
                text = reqTime
                textSize = 12f
                setTextColor(textSub)
            })
            c.addView(topInfo)

            // Row 2: Batch & Batch Roll (+ Course/Sem & College Roll)
            c.addView(TextView(this).apply {
                text = "Batch $batch • Roll $batchRoll ($course Sem $semStr • ID $roll)"
                textSize = 13f
                setTextColor(textSub)
                setPadding(0, 4.dp(), 0, 4.dp())
            })

            // Row 3: Location (Geocoded Address with lat, lon fallback)
            val hasLoc = lat.isNotEmpty() && lon.isNotEmpty()
            val locTv = TextView(this).apply {
                text = if (hasLoc) "\uD83D\uDCCD ${geoCache["$lat,$lon"] ?: "$lat, $lon"}" else "\uD83D\uDCCD No location"
                textSize = 12.5f
                setTypeface(null, if (hasLoc) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (hasLoc) accent else textSub)
                setPadding(0, 2.dp(), 0, 12.dp())
                if (hasLoc) {
                    setOnClickListener {
                        val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($name)")
                        startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                }
            }
            c.addView(locTv)

            if (hasLoc) {
                resolveAddress(lat, lon, locTv)
            }

            // Subtle 1dp Divider
            c.addView(View(this).apply { setBackgroundColor(divider) },
                LinearLayout.LayoutParams(-1, 1.dp()).apply { bottomMargin = 12.dp() })

            // Row 4: Dual 50dp Capsule Action Pills
            val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

            val btnAccept = TextView(this).apply {
                text = "\u2713 Accept"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(if (dark) "#4ADE80" else "#15803D"))
                gravity = Gravity.CENTER
                background = actionPill(isAccept = true)
                setOnClickListener { act(roll, "accept") }
            }

            val btnReject = TextView(this).apply {
                text = "\u2715 Reject"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(if (dark) "#F87171" else "#B91C1C"))
                gravity = Gravity.CENTER
                background = actionPill(isAccept = false)
                setOnClickListener { act(roll, "reject") }
            }

            btnRow.addView(btnAccept, LinearLayout.LayoutParams(0, 44.dp(), 1f).apply { marginEnd = 10.dp() })
            btnRow.addView(btnReject, LinearLayout.LayoutParams(0, 44.dp(), 1f))

            c.addView(btnRow)
            content.addView(c, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        }

        if (filtered.isEmpty()) {
            val emptyCard = card().apply {
                gravity = Gravity.CENTER
                setPadding(20.dp(), 28.dp(), 20.dp(), 28.dp())
            }
            emptyCard.addView(TextView(this).apply {
                text = "No pending requests"
                textSize = 14.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textSub)
                gravity = Gravity.CENTER
            })
            content.addView(emptyCard, LinearLayout.LayoutParams(-1, -2))
        }
    }

    // ---------------- Network ----------------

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

    private fun acceptAll(rolls: List<Int>) {
        val tid = prefs.getString("tid", "") ?: ""
        val token = prefs.getString("token", "") ?: ""
        val client = OkHttpClient()

        Thread {
            var done = 0
            try {
                for (roll in rolls) {
                    val b = FormBody.Builder()
                        .add("roll", roll.toString())
                        .add("tid", tid)
                        .add("pin", token)
                        .build()

                    val req = Request.Builder().url("$baseUrl/accept").post(b).build()
                    client.newCall(req).execute().use { res ->
                        if (res.isSuccessful) done++
                    }
                }
                runOnUiThread {
                    Toast.makeText(this, "Accepted $done of ${rolls.size}", Toast.LENGTH_SHORT).show()
                    loadRequests()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    loadRequests()
                }
            }
        }.start()
    }

    // ---------------- Notification Pull / Minimize Blur ----------------

    private var currentBlurRadius = 0f
    private var blurAnimator: android.animation.ValueAnimator? = null

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
