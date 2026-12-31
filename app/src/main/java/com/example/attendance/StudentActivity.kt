package com.example.attendance

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class StudentActivity : AppCompatActivity() {

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private val baseUrl = "https://desktop-9mp00ru.tail9646dc.ts.net"

    private lateinit var prefs: SharedPreferences

    private lateinit var loginScreen: LinearLayout
    private lateinit var dashboardScreen: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var headerName: TextView
    private lateinit var headerSub: TextView
    private lateinit var tabHome: TextView
    private lateinit var tabFees: TextView
    private lateinit var tabMe: TextView
    private lateinit var rollInput: TextInputEditText
    private lateinit var mobInput: TextInputEditText
    private lateinit var btnLogin: MaterialButton

    private var studentJson: JSONObject? = null
    private var activeTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("app", Context.MODE_PRIVATE)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#F1F5F9")) }

        // ---------------- LOGIN ----------------
        loginScreen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24.dp(), 24.dp(), 24.dp(), 24.dp())
        }

        val loginCard = card().apply { setPadding(22.dp(), 26.dp(), 22.dp(), 26.dp()) }

        loginCard.addView(TextView(this).apply {
            text = "Student Portal"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        })

        loginCard.addView(TextView(this).apply {
            text = "Enter roll number and last 4 mobile digits"
            textSize = 13f
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, 4.dp(), 0, 18.dp())
        })

        val rollLayout = TextInputLayout(this).apply {
            hint = "Roll Number"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
        }
        rollInput = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(prefs.getString("student_roll", ""))
        }
        rollLayout.addView(rollInput)

        val mobLayout = TextInputLayout(this).apply {
            hint = "Mobile last 4"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
        }
        mobInput = TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(prefs.getString("student_mob", ""))
        }
        mobLayout.addView(mobInput)

        btnLogin = MaterialButton(this).apply {
            text = "Login"
            textSize = 15f
            setBackgroundColor(Color.parseColor("#1E293B"))
            setTextColor(Color.WHITE)
        }

        loginCard.addView(rollLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })
        loginCard.addView(mobLayout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18.dp() })
        loginCard.addView(btnLogin, LinearLayout.LayoutParams(-1, 52.dp()))
        loginScreen.addView(loginCard, LinearLayout.LayoutParams(-1, -2))

        // ---------------- DASHBOARD ----------------
        dashboardScreen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(16.dp(), 12.dp(), 16.dp(), 12.dp())
        }

        val textBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        headerName = TextView(this).apply {
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        }
        headerSub = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#64748B"))
        }
        textBlock.addView(headerName)
        textBlock.addView(headerSub)

        val btnRefresh = TextView(this).apply {
            text = "Refresh"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1D4ED8"))
            setPadding(12.dp(), 8.dp(), 12.dp(), 8.dp())
        }
        val btnLogout = TextView(this).apply {
            text = "Logout"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#DC2626"))
            setPadding(12.dp(), 8.dp(), 12.dp(), 8.dp())
        }

        topBar.addView(textBlock)
        topBar.addView(btnRefresh)
        topBar.addView(btnLogout)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp(), 10.dp(), 16.dp(), 20.dp())
        }
        val scroll = ScrollView(this).apply { addView(content) }

        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(10.dp(), 8.dp(), 10.dp(), 10.dp())
        }
        tabHome = navTab("Home")
        tabFees = navTab("Fees")
        tabMe = navTab("Me")
        bottomNav.addView(tabHome, LinearLayout.LayoutParams(0, -2, 1f))
        bottomNav.addView(tabFees, LinearLayout.LayoutParams(0, -2, 1f))
        bottomNav.addView(tabMe, LinearLayout.LayoutParams(0, -2, 1f))

        dashboardScreen.addView(topBar, LinearLayout.LayoutParams(-1, -2))
        dashboardScreen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        dashboardScreen.addView(bottomNav, LinearLayout.LayoutParams(-1, -2))

        root.addView(loginScreen)
        root.addView(dashboardScreen)
        setContentView(root)

        // ---------------- ACTIONS ----------------
        btnLogin.setOnClickListener {
            val roll = rollInput.text.toString().trim()
            val mob  = mobInput.text.toString().trim()

            if (roll.isEmpty() || mob.isEmpty()) {
                Toast.makeText(this, "Enter roll number and mobile digits", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnLogin.isEnabled = false
            btnLogin.text = "Signing in..."

            fetch(roll, mob) { j ->
                btnLogin.isEnabled = true
                btnLogin.text = "Login"

                if (j != null && j.optBoolean("ok")) {
                    prefs.edit()
                        .putString("student_roll", roll)
                        .putString("student_mob", mob)
						.putString ("student_$roll", j.toString())
                        .apply()

                    studentJson = j
                    showDashboard()
                } else {
                    val cached = prefs.getString("student_$roll", null)

                    if (cached != null) {
                        studentJson = JSONObject(cached)
                        showDashboard()
                        Toast.makeText(this, "Offline - saved data", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, j?.optString("error") ?: "Server se connect nahi hua", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        btnRefresh.setOnClickListener { refreshNow() }

        btnLogout.setOnClickListener {
            dashboardScreen.visibility = View.GONE
            loginScreen.visibility = View.VISIBLE
            mobInput.setText("")
        }

        tabHome.setOnClickListener { activeTab = 0; render() }
        tabFees.setOnClickListener { activeTab = 1; render() }
        tabMe.setOnClickListener   { activeTab = 2; render() }

        // app khulte hi cached data se dashboard
        val lastRoll = prefs.getString("student_roll", "") ?: ""
        val cached = if (lastRoll.isEmpty()) null else prefs.getString("student_$lastRoll", null)

        if (cached != null) {
            studentJson = JSONObject(cached)
            showDashboard()
            refreshNow()
        }
    }

    // ---------------- HELPERS ----------------
	
	private fun maskRow(label: String, value: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 6.dp(), 0, 6.dp())
        }

        row.addView(TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(Color.parseColor("#475569"))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        val clean = value.trim()
        val masked = if (clean.length <= 4) clean else "X".repeat(clean.length - 4) + clean.takeLast(4)

        val valTv = TextView(this).apply {
            text = masked
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        }

        var visible = false

        val eye = TextView(this).apply {
            text = "\uD83D\uDC41"
            textSize = 16f
            setPadding(10.dp(), 0, 0, 0)
            setOnClickListener {
                visible = !visible
                valTv.text = if (visible) clean else masked
            }
        }

        row.addView(valTv)
        row.addView(eye)
        return row
    }

    private fun navTab(label: String): TextView = TextView(this).apply {
        text = label
        textSize = 13.5f
        gravity = Gravity.CENTER
        setPadding(0, 10.dp(), 0, 10.dp())
        setTextColor(Color.parseColor("#94A3B8"))
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(18.dp(), 16.dp(), 18.dp(), 16.dp())
        background = GradientDrawable().apply {
            cornerRadius = 16.dp().toFloat()
            setColor(Color.WHITE)
            setStroke(1.dp(), Color.parseColor("#E2E8F0"))
        }
    }

    private fun title(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 16f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor("#0F172A"))
        setPadding(0, 0, 0, 8.dp())
    }

    private fun row(label: String, value: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, 7.dp(), 0, 7.dp())

        addView(TextView(this@StudentActivity).apply {
            text = label
            textSize = 14f
            setTextColor(Color.parseColor("#475569"))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        addView(TextView(this@StudentActivity).apply {
            text = value
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        })
    }

    private fun fetch(roll: String, mob: String, done: (JSONObject?) -> Unit) {
        Thread {
            var result: JSONObject? = null

            try {
                val body = FormBody.Builder().add("roll", roll).add("mob", mob).build()
                val req = Request.Builder().url("$baseUrl/api/student").post(body).build()

                val client = OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()

                client.newCall(req).execute().use { res ->
                    val s = res.body?.string()
                    if (s != null) result = JSONObject(s)
                }
            } catch (e: Exception) {
                result = null
            }

            runOnUiThread { done(result) }
        }.start()
    }

    private fun refreshNow() {
        val roll = prefs.getString("student_roll", "") ?: ""
        val mob  = prefs.getString("student_mob", "") ?: ""
        if (roll.isEmpty() || mob.isEmpty()) return

        fetch(roll, mob) { j ->
            if (j != null && j.optBoolean("ok")) {
                prefs.edit().putString("student_$roll", j.toString()).apply()
                studentJson = j
                render()
            }
        }
    }

    private fun sendRequest() {
        val roll = prefs.getString("student_roll", "") ?: ""
        val mob  = prefs.getString("student_mob", "") ?: ""
        if (roll.isEmpty() || mob.isEmpty()) return

        Thread {
            try {
                val body = FormBody.Builder()
                    .add("roll", roll)
                    .add("mob", mob)
                    .add("lat", "")
                    .add("lon", "")
                    .build()

                val req = Request.Builder().url("$baseUrl/api/student/request").post(body).build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val r = JSONObject(res.body?.string() ?: "{}")

                    runOnUiThread {
                        if (r.optBoolean("ok")) {
                            Toast.makeText(this,
                                if (r.optBoolean("already")) "Already requested" else "Request sent",
                                Toast.LENGTH_SHORT).show()
                            refreshNow()
                        } else {
                            Toast.makeText(this, r.optString("error"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }

    private fun showDashboard() {
        loginScreen.visibility = View.GONE
        dashboardScreen.visibility = View.VISIBLE
        render()
    }

    private fun render() {
        val j = studentJson ?: return

        headerName.text = j.optString("name", "Student")
        headerSub.text = "${j.optString("course", "")} • Sem ${j.optString("semester", "")}"

        val tabs = listOf(tabHome, tabFees, tabMe)
        tabs.forEachIndexed { i, t ->
            val on = i == activeTab
            t.setTextColor(if (on) Color.parseColor("#1E293B") else Color.parseColor("#94A3B8"))
            t.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
        }

        content.removeAllViews()

        when (activeTab) {
            0 -> renderHome(j)
            1 -> renderFees(j)
            2 -> renderMe(j)
        }
    }

    private fun renderHome(j: JSONObject) {
        val pct = j.optDouble("percentage", 0.0)
        val status = j.optString("status", "NONE")

        val c1 = card()
        c1.addView(title("Attendance"))
        c1.addView(row("Today", "${j.optInt("today")} / 5"))
        c1.addView(row("Overall", "${j.optInt("attendance")} / ${j.optInt("totalClasses")}"))
        c1.addView(row("Percentage", "%.1f%%".format(pct)))
        c1.addView(row("Request", status))

        val pending = status == "PENDING"
        val btnReq = MaterialButton(this).apply {
            text = if (pending) "Request Sent - wait" else "Request Attendance"
            isEnabled = !pending
            setBackgroundColor(Color.parseColor(if (pending) "#94A3B8" else "#1E293B"))
            setTextColor(Color.WHITE)
            setOnClickListener { sendRequest() }
        }
        c1.addView(btnReq, LinearLayout.LayoutParams(-1, 48.dp()).apply { topMargin = 10.dp() })

        content.addView(c1, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })

        val c2 = card()
        c2.addView(title("Student"))
        c2.addView(row("Roll", j.optString("roll", "-")))
        c2.addView(row("Batch", "${j.optString("batch", "")} / ${j.optString("batchRoll", "")}"))
        content.addView(c2, LinearLayout.LayoutParams(-1, -2))
    }

    private fun renderFees(j: JSONObject) {
        val c = card()
        c.addView(title("Fees"))
        c.addView(row("Total", "₹${"%.0f".format(j.optDouble("fees"))}"))
        c.addView(row("Paid", "₹${"%.0f".format(j.optDouble("paid"))}"))
        c.addView(row("Due", "₹${"%.0f".format(j.optDouble("due"))}"))
        c.addView(row("Backlog Due", "₹${"%.0f".format(j.optDouble("backlogDue"))}"))
        c.addView(row("Backlog Paid", "₹${"%.0f".format(j.optDouble("backlogPaid"))}"))
        content.addView(c, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12.dp() })

        val tx = j.optJSONArray("transactions")
        val c2 = card()
        c2.addView(title("Transactions (${tx?.length() ?: 0})"))

        if (tx == null || tx.length() == 0) {
            c2.addView(TextView(this).apply {
                text = "No Payment yet"
                textSize = 13f
                setTextColor(Color.parseColor("#94A3B8"))
            })
        } else {
            for (i in 0 until tx.length()) {
                val t = tx.getJSONObject(i)
                c2.addView(row(
                    "${t.optString("date")} ${t.optString("time")}",
                    "₹${"%.0f".format(t.optDouble("amount"))}  ${t.optString("status")}"
                ))
            }
        }
        content.addView(c2, LinearLayout.LayoutParams(-1, -2))
    }
	
	private fun showEditDialog() {
        val fields = listOf("mobile", "email", "address", "father", "mother", "gender")
        val labels = listOf("Mobile", "Email", "Address", "Father", "Mother", "Gender")

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 0)
        }

        val spin = Spinner(this).apply {
            adapter = ArrayAdapter(this@StudentActivity,
                android.R.layout.simple_spinner_dropdown_item, labels)
        }
        val input = EditText(this).apply { hint = "New value" }

        box.addView(spin)
        box.addView(input)

        MaterialAlertDialogBuilder(this)
            .setTitle("Edit Profile")
            .setView(box)
            .setPositiveButton("Send Request") { _, _ ->
                sendEditRequest(fields[spin.selectedItemPosition], input.text.toString().trim())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun sendEditRequest(field: String, value: String) {
        if (value.isEmpty()) {
            Toast.makeText(this, "Enter new value", Toast.LENGTH_SHORT).show()
            return
        }

        val roll = prefs.getString("student_roll", "") ?: ""
        val mob  = prefs.getString("student_mob", "") ?: ""

        Thread {
            try {
                val body = FormBody.Builder()
                    .add("roll", roll).add("mob", mob)
                    .add("field", field).add("value", value)
                    .build()

                val req = Request.Builder().url("$baseUrl/api/student/edit-request").post(body).build()

                OkHttpClient().newCall(req).execute().use { res ->
                    val s = res.body?.string() ?: ""
                    if (s.isEmpty()) return@use

                    val j = JSONObject(s)
                    runOnUiThread {
                        if (j.optBoolean("ok")) {
                            Toast.makeText(this, "Request sent", Toast.LENGTH_SHORT).show()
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

    private fun renderMe(j: JSONObject) {
        val c = card()
        c.addView(title("Profile"))
        c.addView(maskRow("Mobile", j.optString("mob", "-")))
        c.addView(row("Email", j.optString("email", "-")))
        c.addView(row("Gender", j.optString("gender", "-")))
        c.addView(row("Father", j.optString("father", "-")))
        c.addView(row("Mother", j.optString("mother", "-")))
        c.addView(row("Address", j.optString("address", "-")))
        c.addView(maskRow("Aadhaar", j.optString("aadhaar", "-")))
        content.addView(c, LinearLayout.LayoutParams(-1, -2))
		
		val btnEdit = MaterialButton(this).apply {
            text = "Edit Profile"
            setBackgroundColor(Color.parseColor("#1E293B"))
            setTextColor(Color.WHITE)
            setOnClickListener { showEditDialog() }
        }
        content.addView(btnEdit, LinearLayout.LayoutParams(-1, 50.dp()))

    }

    override fun onBackPressed() {
        if (dashboardScreen.visibility == View.VISIBLE) {
            dashboardScreen.visibility = View.GONE
            loginScreen.visibility = View.VISIBLE
        } else {
            super.onBackPressed()
        }
    }
}
