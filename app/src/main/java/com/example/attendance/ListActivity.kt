package com.example.attendance

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class ListActivity : AppCompatActivity() {
    private val checks = mutableListOf<Pair<Int, CheckBox>>()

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
        val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listBox)

        val markBtn = Button(this).apply { text = "Mark Present" }

        val courseSpin = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(this@ListActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("ALL", "BCA", "BBA", "MCA", "MBA"))
        }
        val semSpin = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(this@ListActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("ALL", "1", "2", "3", "4", "5", "6", "7", "8"))
        }
        val batchSpin = android.widget.Spinner(this).apply {
            adapter = android.widget.ArrayAdapter(this@ListActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("ALL", "1.1", "1.2", "2.1", "2.2", "2.3", "SM/NR", "3.1", "3.2"))
        }
        val showBtn = Button(this).apply { text = "Show" }

        root.addView(courseSpin)
        root.addView(semSpin)
        root.addView(batchSpin)
        root.addView(showBtn)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(markBtn)

        val reqBtn = Button(this).apply { text = "Requests" }
        root.addView(reqBtn)
        reqBtn.setOnClickListener {
            startActivity(Intent(this, RequestsActivity::class.java))
        }

        setContentView(root)

        fun loadList() {
            listBox.removeAllViews()
            checks.clear()

            Thread {
                try {
                    val body = FormBody.Builder()
                        .add("tid", tid).add("pin", token)
                        .add("course", courseSpin.selectedItem.toString())
                        .add("sem", semSpin.selectedItem.toString())
                        .add("batch", batchSpin.selectedItem.toString())
                        .build()

                    val req = Request.Builder().url("$url/api/list").post(body).build()

                    OkHttpClient().newCall(req).execute().use { res ->
                        val json = JSONObject(res.body!!.string())
                        val arr  = json.optJSONArray("students")

                        runOnUiThread {
                            if (arr == null) return@runOnUiThread

                            for (i in 0 until arr.length()) {
                                val s = arr.getJSONObject(i)
                                val roll = s.getInt("roll")

                                val cb = CheckBox(this)
                                cb.text = "${s.getInt("batchRoll")}  ${s.getString("name")}\n$roll  ${s.getInt("cnt")}/5"
                                cb.isEnabled = !s.getBoolean("done")

                                listBox.addView(cb)
                                checks.add(roll to cb)
                            }
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                }
            }.start()
        }

        loadList()
        showBtn.setOnClickListener { loadList() }

        markBtn.setOnClickListener {
            val picked = checks.filter { it.second.isChecked }.map { it.first }
            if (picked.isEmpty()) {
                Toast.makeText(this, "Select students", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            Thread {
                try {
                    val b = FormBody.Builder().add("tid", tid).add("pin", token)
                    picked.forEach { b.add("r", it.toString()) }

                    val req = Request.Builder().url("$url/api/mark").post(b.build()).build()

                    OkHttpClient().newCall(req).execute().use { res ->
                        val json = JSONObject(res.body!!.string())
                        runOnUiThread {
                            Toast.makeText(this, "Marked ${json.optInt("marked")}, blocked ${json.optInt("blocked")}", Toast.LENGTH_LONG).show()
                            recreate()
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
                }
            }.start()
        }
    }
}
